# 第四十一天：组件化/模块化架构、ARouter 路由源码、模块间通信与编译隔离

## 学习目标

1. 深入理解模块化（Modularization）与组件化（Componentization）的本质差异，能够根据团队规模与业务复杂度选择合适架构。
2. 逐行剖析 ARouter 核心源码，掌握两级路由索引（Root Map / Group Map）、拦截器链、依赖注入的底层实现原理。
3. 设计无编译依赖的模块间通信方案，能够在大型项目中落地接口契约层、服务发现与事件总线的混合策略。
4. 通过源码阅读解释 ARouter 冷启动优化、APT 代码生成、运行时服务发现的完整链路。

## 核心概念

### 一、模块化与组件化的边界与演进

模块化是将单体代码按职责拆分为多个 Gradle Module，核心目标是提升编译并行度、降低代码耦合、支持多团队并行开发。典型特征包括：按层拆分（`data`、`domain`、`presentation`）或按业务拆分（`feature-news`、`feature-user`）。但模块化并不保证编译隔离，模块之间仍可能通过 `implementation project(':xxx')` 形成强耦合。

组件化是模块化的进一步演进，它要求每个业务模块在物理和逻辑上都是“可独立运行的应用”。具体表现为：
- 每个业务模块拥有独立的 `AndroidManifest.xml`，在 `debug` 源集下可作为独立 APK 安装运行。
- 模块之间不存在编译期依赖，仅通过统一的 `api/contract` 模块暴露接口契约。
- 壳工程（`app`）在集成阶段通过运行时机制加载各业务模块，自身不承载任何业务逻辑。

组件化的收益包括：编译提速（改动一个模块无需全量编译）、团队边界清晰、支持独立发版与 A/B 实验。代价则是架构设计成本高、路由与通信框架引入、CI 集成复杂度上升。

### 二、ARouter 路由框架源码深度解析

ARouter 是阿里巴巴开源的 Android 路由框架，它通过 APT（Annotation Processing Tool）在编译期扫描注解、生成路由索引类，在运行期通过反射加载索引、完成页面跳转与服务发现。以下从三个维度展开源码分析。

#### 2.1 两级路由索引：Root Map 与 Group Map

ARouter 在编译期为每个模块生成两个索引类：
- `ARouter$$Root$$模块名`：实现 `IRouteRoot`，将 group 名映射到对应的 `IRouteGroup` 实现类。
- `ARouter$$Group$$组名`：实现 `IRouteGroup`，将具体路径映射到 `RouteMeta`（包含目标 Class、类型、优先级、额外参数等）。

运行期，`LogisticsCenter` 在 `ARouter.init()` 时通过 `ServiceLoader` 或 `ClassUtils.getFileNameByPackageName()` 扫描 `com.alibaba.android.arouter.routes` 包下的所有 `ARouter$$Root$$*` 类，实例化后调用 `loadInto(Warehouse.groupsIndex)`。此时仅加载 Root Map，Group Map 采用懒加载策略：当首次导航到某个 group 内的路径时，才实例化对应的 `IRouteGroup` 并填充 `Warehouse.routes`。

这种设计的精妙之处在于：如果应用有 20 个业务模块、100 个页面，启动时只需加载 20 个 Root 索引类，而非 100 个 Group 索引类，显著降低冷启动时的类加载数量和内存占用。

#### 2.2 拦截器链与异步执行模型

拦截器通过 `@Interceptor(priority = x)` 注解注册，编译期生成 `ARouter$$Interceptors$$模块名` 索引类。`ARouter.init()` 时将所有拦截器实例化并按优先级排序，存入 `Warehouse.interceptors`（`List<InterceptorService>`）。

当调用 `navigation()` 时，`LogisticsCenter` 完成路由解析后，将 `Postcard` 提交给 `InterceptorServiceImpl.doInterceptions()`。核心代码逻辑如下：
- 创建一个 `CancelableCountDownLatch`，计数器大小等于拦截器总数。
- 在后台线程池（`ThreadPoolExecutor`）中递归执行 `_execute(index, counter, postcard)`。
- 每个拦截器的 `process()` 在主线程或后台线程执行完毕后，调用 `counter.countDown()`。
- 主线程等待 `counter.await(timeout, SECONDS)`，超时则触发 `onInterrupt()`。

该模型保证了：拦截器中的 I/O 操作（如网络校验、本地权限检查）不会阻塞 UI 主线程；同时通过 CountDownLatch 实现了链式顺序控制。

#### 2.3 Autowired 依赖注入的生成与运行时注入

`@Autowired` 注解作用于 Activity/Fragment 的字段。APT 在编译期生成 `目标类$$ARouter$$Autowired` 类，实现 `ISyringe` 接口。其 `inject(Object target)` 方法内部：
- 将 `target` 强转为具体类型。
- 从 `target` 的 `Intent` 或 `Arguments` 中按字段名提取 Bundle 值。
- 进行类型转换并赋值给字段。
- 若字段标记了 `required = true` 且 Bundle 中不存在该 key，则抛出 `NullPointerException`。

运行期调用 `ARouter.getInstance().inject(this)` 时，ARouter 根据目标类的类名查找生成的 `ISyringe` 实现类并调用 `inject()`，完成字段注入。这避免了手写 `getIntent().getStringExtra("xxx")` 的样板代码，同时通过编译期生成保证了运行时性能。

### 三、模块间通信模式：接口契约 vs 事件总线

组件化架构下，模块间不允许直接引用对方的实现类。通信通常采用以下两种模式：

#### 3.1 接口 + 服务发现（强契约型）

每个业务模块定义一个 `api` 子模块（纯 Java/Kotlin Library），暴露接口继承 `IProvider`。实现模块依赖 `api` 并注册服务；消费模块仅依赖 `api`，通过 `ARouter.getInstance().navigation(接口.class)` 获取服务实例。

优点：编译期类型安全、接口即文档、易于单元测试（可 mock 接口）、调用链路可追踪。
缺点：需要维护额外的 `api` 模块，新增接口方法需要同步升级契约版本。

#### 3.2 事件总线（松散广播型）

通过 `LiveEventBus`、`RxBus` 或 ARouter 的 `IProvider` 广播机制，模块以事件对象的形式发布状态变更，其他模块订阅感兴趣的事件。

优点：极低的耦合度，适合一对多广播场景（如主题切换、登录登出全局通知）。
缺点：事件定义分散、调用链路隐式、难以静态分析、调试困难，过度使用会导致“面条代码”。

最佳实践：核心业务调用（如获取用户信息、提交订单）必须使用接口契约；全局状态广播（如语言切换、夜间模式、网络状态恢复）可使用事件总线作为补充。

## 源码分析

### ARouter Warehouse 与懒加载机制

```java
public class Warehouse {
    // Root Map：group 名称 -> IRouteGroup 实现类
    static Map<String, Class<? extends IRouteGroup>> groupsIndex = new HashMap<>();
    // Group Map：完整路径 -> RouteMeta
    static Map<String, RouteMeta> routes = new HashMap<>();
    // 服务实例缓存
    static Map<String, RouteMeta> providersIndex = new HashMap<>();
    static Map<Class, IProvider> providers = new HashMap<>();
}
```

逐行解读：
- `groupsIndex` 在 `init()` 阶段被填充，键是路径的第一级（如 `/news/detail` 的 group 为 `news`），值是生成类 `ARouter$$Group$$news` 的 Class 对象。仅存储 Class 而非实例，是为了延迟类加载。
- `routes` 在首次访问某个 group 时才被填充。`LogisticsCenter` 通过 `groupsIndex.get(groupName)` 获取 Class，反射 `newInstance()` 得到 `IRouteGroup`，再调用 `loadInto(routes)` 将 group 内所有路径注入。
- `providersIndex` 缓存服务路径到 `RouteMeta` 的映射；`providers` 缓存已实例化的 `IProvider` 单例，避免重复反射创建。

### 拦截器链的 CountDownLatch 实现

```java
public static void doInterceptions(final Postcard postcard, final InterceptorCallback callback) {
    executor.execute(new Runnable() {
        @Override
        public void run() {
            CancelableCountDownLatch interceptorCounter =
                new CancelableCountDownLatch(Warehouse.interceptors.size());
            try {
                _execute(0, interceptorCounter, postcard);
                interceptorCounter.await(postcard.getTimeout(), TimeUnit.SECONDS);
                if (interceptorCounter.getCount() <= 0) {
                    callback.onContinue(postcard);
                } else {
                    callback.onInterrupt(new HandlerException("Interceptors timeout"));
                }
            } catch (Exception e) {
                callback.onInterrupt(e);
            }
        }
    });
}
```

逐行解读：
- `executor.execute(...)` 将拦截器执行整体投递到后台线程，防止同步阻塞主线程。
- `CancelableCountDownLatch` 是 ARouter 对 `CountDownLatch` 的扩展，支持中断等待。
- `_execute(0, ...)` 递归调用第 0 个拦截器；每个拦截器在 `process()` 结束后必须调用 `callback.onContinue()` 或 `onInterrupt()`，内部会触发 `countDown()`。
- `await(timeout)` 设置超时保护，防止某个拦截器忘记回调导致导航永远挂起。
- 最终根据计数器是否归零决定走 `onContinue`（导航继续）还是 `onInterrupt`（导航中断）。

## 最佳实践

1. **建立薄而稳定的 base 模块**：base 模块只存放最基础的 BaseActivity/BaseFragment、通用工具类、ARouter 依赖。严禁将业务逻辑、业务模型下沉到 base，防止 base 膨胀成为新的“大泥球”。
2. **统一路径命名规范**：采用 `/模块名/页面名` 格式（如 `/news/detail`、`/user/login`），路径常量定义在 `api` 模块的公共类中，禁止硬编码字符串分散在各处。
3. **接口契约下沉到 api 模块**：所有 `IProvider` 接口、数据模型、路径常量、事件定义都应放在 `xxx-api` 模块中。实现模块与消费模块均只依赖 `api`，彻底切断编译期耦合。
4. **每个业务模块支持 standalone 调试**：配置 `debug/` 源集，包含独立的 `AndroidManifest.xml` 和 Launcher Activity。开发期可直接运行模块，无需集成到壳工程，极大提升编译和调试效率。
5. **拦截器职责单一、优先级分层**：将拦截器按优先级分层，例如 `priority=1` 做权限校验，`priority=5` 做登录校验，`priority=9` 做 AB 实验分流。避免在一个拦截器中堆砌过多逻辑。
6. **ARouter 初始化按需加载**：在 `Application.onCreate()` 中仅在主进程初始化 ARouter，避免在推送进程、WebView 进程中重复初始化导致资源浪费。
7. **使用 `ARouter.inject()` 替代手写 Bundle 解析**：对 Activity/Fragment 的参数注入统一使用 `@Autowired`，减少样板代码并降低 key 拼写错误风险。
8. **定期清理无用路由和接口**：随着业务迭代，废弃页面和接口会累积。建议每季度扫描 `Warehouse.routes` 的命中情况（通过 ARouter 的调试模式），清理零命中路由。

## 常见坑点

1. **ARouter ProGuard 规则遗漏**：如果未保留 `com.alibaba.android.arouter.routes.**` 包下的类，R8 会在 release 构建中删除生成的索引类，导致运行时所有路由返回 `NoRouteFoundException`。务必添加 `-keep class com.alibaba.android.arouter.routes.** { *; }`。
2. **路径拼写错误**：ARouter 路径是纯字符串，编译期无法检查。一个字母之差就会导航失败。建议所有路径抽取为 `public static final String` 常量，并配合 Lint 自定义规则做静态检查。
3. **事件总线滥用导致架构腐化**：当模块 A 需要调用模块 B 的某个功能时，如果通过事件总线“发事件让 B 自己处理”，调用链路将完全隐藏在运行时，代码可读性和可测试性急剧下降。核心调用应坚持接口契约。
4. **Base 模块依赖膨胀**：base 模块为了“方便”不断引入第三方库（如图片加载、网络库、埋点 SDK），最终导致所有业务模块被迫继承这些依赖，APK 体积和编译时间双双飙升。base 模块应严格限制依赖数量。
5. **拦截器中执行同步网络请求**：虽然 ARouter 将拦截器投递到后台线程，但如果在 `process()` 中做同步 HTTP 请求且未设置合理超时，会导致导航延迟数秒。应将网络校验提前到应用启动或后台任务中，拦截器只读取本地缓存结果。
6. **Service 未实现单例缓存**：`IProvider` 的实现类如果每次 `navigation()` 都重新 `newInstance()`，会造成不必要的对象创建。ARouter 的 `Warehouse.providers` 会缓存首次实例化的服务，开发者应确保 `init(Context)` 方法幂等。
7. **Debug/Release Manifest 合并冲突**：业务模块的 `debug/AndroidManifest.xml` 中如果声明了 `application` 的 `name` 或 `theme`，在集成到壳工程时可能与 `app` 模块冲突。应使用 `tools:replace` 或在 release 源集中提供精简版 Manifest。

## 知识延伸

1. **字节码插桩替代 APT 的方案**：ARouter 使用 APT 生成索引类，需要每个模块引入 `annotationProcessor`。更现代的方案（如字节码插桩）可以在编译后扫描 dex/class，自动收集路由信息并注入到主 dex 中，无需模块显式配置 processor，代表框架有 WMRouter、TheRouter。
2. **动态组件化与插件化**：组件化解决的是编译隔离问题，而插件化（如 RePlugin、Small）更进一步，支持在运行期通过网络下载并加载新的 APK/DEX 模块。插件化适用于需要动态发版、热修复的大型应用，但兼容性维护成本极高。
3. **跨平台混合架构下的路由统一**：在 Flutter、React Native 与原生混合项目中，原生页面、Flutter 页面、H5 页面需要统一的路由寻址。可以在 ARouter 之上封装一层“统一路由层”，将 `/flutter/xxx` 映射到 FlutterContainerActivity，将 `/web/xxx` 映射到 WebViewActivity，实现全端路由一致性。
4. **服务发现的替代方案**：除了 ARouter 的 `IProvider`，也可以考虑 ServiceLoader（Java SPI）或 Dagger/Hilt 的多模块组件注入。ServiceLoader 更轻量，但缺乏 ARouter 的懒加载和拦截器能力；Dagger 更适合同进程内的依赖注入，不适合跨模块的服务发现。
5. **模块化编译加速的 Gradle 技巧**：结合 Gradle Build Cache、Configuration Cache、非传递性 R 类（`android.nonTransitiveRClass=true`）、增量注解处理（`kapt.incremental.apt=true`），可以将大型组件化项目的全量编译时间从 10 分钟级压缩到 2 分钟级。

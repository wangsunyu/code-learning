# 第四十一日习题逐题讲解与评分标准

## 评分标准（总分 100 + 附加 10 分）

| 评分维度 | 权重 | 说明 |
|---------|------|------|
| ARouter 源码分析深度 | 20% | 是否准确解释 groupsIndex/routes 的分工、懒加载的收益、两级索引的定量优势 |
| 服务提供者实现正确性 | 25% | 接口契约下沉、模块依赖隔离、ARouter 注解使用无误 |
| 拦截器设计合理性 | 25% | 注解定义正确、拦截器线程理解准确、登录跳转逻辑闭环 |
| IMC 方案选型论证 | 20% | 三个场景均有清晰理由、覆盖可追踪性/耦合度/可测试性 |
| 代码规范与文档 | 10% | 命名规范、注释完整、build.gradle 配置清晰 |

## 习题一参考答案

### 核心思路
`Warehouse` 是 ARouter 运行时的元数据中心。`groupsIndex` 存储 group 名到 `IRouteGroup` 实现类的映射，相当于“目录索引”；`routes` 存储完整路径到 `RouteMeta` 的映射，相当于“详细内容页”。

### 详细解答
1. **数据结构选择原因**：`groupsIndex` 的值类型是 `Class<? extends IRouteGroup>` 而非实例，是因为 ARouter 刻意延迟类加载——启动时只加载 Root 索引类，Group 索引类在首次访问时才反射实例化。`routes` 的值类型是 `RouteMeta`，它封装了目标 Class、路由类型（Activity/Provider/Fragment）、优先级、额外参数等导航所需的全部信息。

2. **懒加载的收益**：
   - **冷启动性能**：避免在 `Application.onCreate()` 中一次性反射实例化所有 Group 索引类，减少启动时的 I/O 和 CPU 开销。
   - **类加载开销**：Android 的类加载器（BaseDexClassLoader）在加载类时需要解析 dex 中的类结构，类数量越多开销越大。懒加载将启动期类加载量从“全部页面”降到“模块数量级”。
   - **内存占用**：未访问的 Group 索引类不会被加载到堆中，减少应用启动后的常驻内存。

3. **定量估算**：假设 50 个页面分布在 1 个 group 中。一级索引需要在启动时加载 50 个 `RouteMeta` 对象及其对应的目标 Class；两级索引只需启动时加载 1 个 `IRouteGroup` 的 Class，首次访问时再加载 50 个。如果用户只访问 3 个页面，两级索引实际加载量约为 1（Root）+ 1（Group 实例化）+ 3（具体目标 Class）= 5 个类，而一级索引仍需加载 50+ 个类，减少约 90% 的无效类加载。

### 常见错误提醒
- 混淆 `groupsIndex` 与 `routes` 的键：前者键是 group 名（如 `news`），后者键是完整路径（如 `/news/detail`）。
- 忽略 `Class` 延迟加载的意义：若回答“启动时就实例化所有 Group”，说明未理解懒加载设计。

## 习题二参考答案

### 模块依赖配置

```groovy
// user-api/build.gradle
apply plugin: 'java-library'

dependencies {
    implementation 'com.alibaba:arouter-api:1.5.2'
}
```

```groovy
// user-module/build.gradle
apply plugin: 'com.android.library'

dependencies {
    implementation project(':base')
    implementation project(':user-api')
    implementation 'com.alibaba:arouter-api:1.5.2'
    annotationProcessor 'com.alibaba:arouter-compiler:1.5.2'
}
```

```groovy
// order-module/build.gradle
apply plugin: 'com.android.library'

dependencies {
    implementation project(':base')
    implementation project(':user-api')
    implementation 'com.alibaba:arouter-api:1.5.2'
    annotationProcessor 'com.alibaba:arouter-compiler:1.5.2'
    // 严禁：implementation project(':user-module')
}
```

### 服务接口与实现

```java
// user-api/src/main/java/.../IUserService.java
public interface IUserService extends IProvider {
    String getDefaultAddress();
}
```

```java
// user-module/src/main/java/.../UserServiceImpl.java
@Route(path = "/user/service")
public class UserServiceImpl implements IUserService {
    @Override
    public String getDefaultAddress() {
        return "北京市海淀区xxx路";
    }
    @Override
    public void init(Context context) { }
}
```

### 消费端调用

```java
// order-module/OrderConfirmActivity.java
IUserService userService = ARouter.getInstance().navigation(IUserService.class);
String address = userService != null ? userService.getDefaultAddress() : "";
```

### 为何只能依赖 user-api
若 `order-module` 直接依赖 `user-module`，则两个模块形成编译期强耦合：
- 任何一方修改都会导致另一方重新编译，破坏组件化的编译隔离优势。
- 无法独立运行 `order-module`（缺少 `user-module` 的代码）。
- 循环依赖风险增加。通过 `api` 模块下沉接口契约，实现模块间“面向接口编程”。

### 常见错误提醒
- `order-module` 错误引入 `user-module` 依赖。
- 忘记在 `user-module` 中添加 `annotationProcessor 'com.alibaba:arouter-compiler'`。
- `IUserService` 未继承 `IProvider`，导致 ARouter 无法识别为服务接口。

## 习题三参考答案

### 注解定义

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireLogin {
}
```

### 拦截器实现

```java
@Interceptor(priority = 8, name = "login")
public class LoginInterceptor implements IInterceptor {

    @Override
    public void process(Postcard postcard, InterceptorCallback callback) {
        RouteMeta meta = Warehouse.routes.get(postcard.getPath());
        if (meta != null && meta.getDestination() != null) {
            Class<?> dest = meta.getDestination();
            if (dest.isAnnotationPresent(RequireLogin.class)) {
                IUserService userService = ARouter.getInstance().navigation(IUserService.class);
                if (userService == null || !userService.isLoggedIn()) {
                    ARouter.getInstance().build("/user/login").navigation();
                    callback.onInterrupt(new RuntimeException("需要登录"));
                    return;
                }
            }
        }
        callback.onContinue(postcard);
    }

    @Override
    public void init(Context context) { }
}
```

### 线程与安全性分析
- **执行线程**：ARouter 的 `doInterceptions()` 将拦截器整体投递到后台线程池执行，因此 `process()` 默认不在主线程。但在拦截器内部若需要更新 UI（如弹出 Toast），必须手动切回主线程。
- **读取 SP 的安全性**：SharedPreferences 的 `getBoolean()`/`getString()` 是线程安全的（内部有 `synchronized` 锁），因此在拦截器后台线程中读取本地 SP 判断登录状态是安全的。但如果涉及跨进程 SP（`Context.MODE_MULTI_PROCESS`）或文件读写，则存在一致性问题，不建议使用。

### 常见错误提醒
- 使用编译期保留（`RetentionPolicy.CLASS`）的注解，导致运行期 `isAnnotationPresent()` 返回 false。
- 拦截器中未调用 `callback.onContinue()` 或 `onInterrupt()`，导致 CountDownLatch 永远等不到计数归零，导航超时失败。
- 在主线程执行网络请求校验登录 token，造成 ANR。

## 习题四参考答案

### 场景 A：购物车获取用户登录状态
**推荐：接口契约（`IUserService`）**
- **可追踪性**：调用链路明确，通过 IDE 的“查找实现”即可定位到 `UserServiceImpl.getLoginState()`，调试时可直接打断点。
- **耦合度**：购物车模块仅依赖 `user-api`，不感知 `user-module` 的内部实现，耦合度低且边界清晰。
- **可测试性**：单元测试中可直接 mock `IUserService`，返回不同登录状态以验证折扣计算逻辑，无需启动用户模块。

### 场景 B：深色模式全局切换
**推荐：事件总线（LiveEventBus / RxBus）**
- **可追踪性**：虽然调用链路隐式，但“主题切换”本身就是一对多的广播语义，使用事件总线更符合语义。
- **耦合度**：设置模块无需知道有哪些页面需要刷新，各页面自行订阅事件，耦合度最低。
- **可测试性**：可通过发送事件对象验证各订阅者的响应，虽然不如接口直观，但广播场景下足够有效。

### 场景 C：支付完成通知订单更新
**推荐：接口契约（`IOrderService.onPaymentSuccess(orderId)`）**
- **可追踪性**：支付成功是核心业务状态流转，必须保证可靠性。接口调用可明确知道订单模块是否收到通知，而事件总线存在“订阅者未注册导致消息丢失”的风险。
- **耦合度**：支付模块依赖 `order-api` 是合理且必要的业务耦合，通过接口契约可将耦合限制在 api 层。
- **可测试性**：可编写集成测试验证 `onPaymentSuccess()` 被调用后，订单数据库状态是否正确更新。

### 常见错误提醒
- 场景 C 使用事件总线：虽然可行，但支付结果通知属于“必须送达”的关键业务事件，事件总线的不可靠性（如订阅者生命周期问题）可能导致订单状态不一致。
- 场景 B 使用接口契约：要求设置模块逐个调用所有页面的刷新接口，既不现实也不优雅。

## 习题五参考答案（附加题）

### 1. Bundle 中不存在 key 时的行为
若字段标记了 `@Autowired(name = "article_id")` 且 `required = true`（默认值），生成的注入类会在赋值前检查 Bundle 中是否包含该 key。如果不存在，会抛出类似以下的异常：

```java
throw new NullPointerException("The field '" + key + "' is null, but it's required.");
```

如果 `required = false`，则不会抛异常，字段保持其默认值（对象类型为 `null`，基本类型为 `0`/`false`）。

### 2. 基本类型与对象类型的默认值处理
在生成的 `$$ARouter$$Autowired` 类中，ARouter 通过 `bundle.containsKey(key)` 判断 key 是否存在：
- 对于对象类型（`String`、`Parcelable` 等），直接调用 `bundle.getString(key)` 或 `bundle.getParcelable(key)`，若不存在则返回 `null`。
- 对于基本类型（`int`、`boolean` 等），ARouter 生成的代码通常为：

```java
if (substitute.articleId == 0 && bundle.containsKey("article_id")) {
    substitute.articleId = bundle.getInt("article_id");
}
```

这里用 `== 0` 判断是为了区分“用户未传入值（保持默认 0）”和“Bundle 中确实传了 0”。但这也意味着：如果业务上 `0` 是合法值，且字段初始值也是 `0`，ARouter 可能误判为未传入。开发中应尽量避免将 `0` 作为有业务含义的默认值，或对关键字段使用对象包装类型（`Integer`）。

### 常见错误提醒
- 认为 `@Autowired` 会自动为基本类型提供非零默认值（如 `-1`），实际上不会。
- 对 `required = true` 的 `Parcelable` 字段，若 Bundle 中 key 存在但 value 为 null，ARouter 不会抛异常，而是将 null 直接注入，可能在后续代码中触发 NPE。

# 第四十七天：Flutter 混合开发 — Flutter Engine 嵌入、MethodChannel 通信、集成决策

## 学习目标

1. 深入理解 Flutter Engine 的嵌入原理，掌握 `FlutterEngine`、`DartExecutor`、`FlutterRenderer` 的生命周期与线程模型。
2. 精通 MethodChannel 的双向异步通信机制，能够处理平台线程约束、数据编解码与错误传播。
3. 能够设计并落地原生 Android + Flutter 的混合导航方案，解决返回键、路由同步、内存管理等工程难题。
4. 具备评估原生项目引入 Flutter 的决策能力，能够从团队成本、性能、包体积、维护复杂度等维度给出量化分析。
5. 通过源码分析解释 `FlutterEngine` 构造过程、`StandardMethodCodec` 编解码逻辑以及 `FlutterActivityAndFragmentDelegate` 的生命周期转发。

## 核心概念

### 一、Flutter Engine 架构与嵌入原理

Flutter 应用并非运行在原生 Android 的 UI 线程上，而是运行在一个独立的 Dart VM 中。Flutter Engine 是连接 Dart 世界与 Android 世界的桥梁，核心组件包括：

- **FlutterEngine**：管理 Dart VM、Dart Isolate、渲染线程（UI Thread）、平台线程（Platform Thread）以及所有系统 Channel 的生命周期。
- **DartExecutor**：负责启动和执行 Dart 入口点（如 `main()`）。一个 `FlutterEngine` 拥有一个 `DartExecutor`。
- **FlutterRenderer**：将 Skia 渲染的帧通过 OpenGL/Vulkan 提交到 Android 的 `Surface` 或 `SurfaceTexture`。
- **Platform Task Runner**：处理所有平台插件调用（如 MethodChannel），确保平台代码在主线程执行。
- **UI Task Runner**：执行 Dart 代码和 Flutter 框架逻辑。
- **Raster Task Runner**：将 Dart 层生成的渲染指令栅格化为 GPU 纹理。

#### 1.1 单 Engine 与多 Engine 的权衡

- **单 Engine + 多容器**：一个 `FlutterEngine` 可以被多个 `FlutterActivity` / `FlutterFragment` 共享，通过切换 `Surface` 实现页面跳转。优点是内存占用低；缺点是 Dart 层需要自行管理多页面路由（如使用 `Navigator 2.0`）。
- **多 Engine**：每个页面拥有独立的 `FlutterEngine`。优点是页面隔离彻底，路由简单；缺点是内存开销大，启动慢。
- **FlutterEngineGroup**：Flutter 2.5+ 引入的优化方案。Engine Group 中的 Engine 共享 Dart VM 和字体缓存等公共资源，但各自拥有独立的 Isolate。相比完全独立的 Engine，启动速度和内存占用都有显著改善。

#### 1.2 Engine 的线程模型

Flutter Engine 内部维护了多个 Task Runner：
- **Platform Runner**：对应 Android 主线程，所有 MethodChannel 回调、生命周期事件、平台视图操作都在此线程执行。
- **UI Runner**：执行 Dart 代码和 Flutter 框架逻辑，生成渲染指令。
- **GPU Runner**：将渲染指令提交给 GPU，通常与 Raster Runner 合并。
- **IO Runner**：负责图片解码、字体加载、Shader 编译等异步 IO 操作。

理解这些 Runner 的边界是排查混合开发中卡顿、ANR、渲染异常的关键。

### 二、MethodChannel 通信机制深度解析

MethodChannel 是 Dart 与平台代码（Java/Kotlin/Objective-C）之间进行方法调用的异步消息通道。

#### 2.1 基本用法与双向通信

```java
new MethodChannel(
    flutterEngine.getDartExecutor().getBinaryMessenger(),
    "com.example.news/app"
).setMethodCallHandler((call, result) -> {
    switch (call.method) {
        case "getAppVersion":
            result.success(BuildConfig.VERSION_NAME);
            break;
        case "openBrowser":
            String url = call.argument("url");
            openBrowser(url);
            result.success(null);
            break;
        default:
            result.notImplemented();
    }
});
```

Dart 侧可以通过 `invokeMethod` 主动调用原生方法，原生侧也可以通过 `MethodChannel` 的 `invokeMethod` 主动调用 Dart 方法。这种双向通信能力使得混合项目中的状态同步、事件通知成为可能。

#### 2.2 线程模型约束与异步处理

MethodChannel 的回调默认在 **Platform Thread**（即 Android 主线程）上执行。这意味着：
- 平台侧不能直接在回调中执行耗时操作（如网络请求、数据库查询），否则会阻塞 UI。
- 耗时操作必须手动切换到后台线程（如 `CoroutineDispatcher.IO` 或 `Executors`）。
- **结果回传必须在同一线程调用 `result.success()` / `result.error()`**。如果在子线程直接调用 `result.success()`，会导致 Flutter 层崩溃（因为 Flutter Engine 要求结果回调必须在 Platform Thread 上执行）。

#### 2.3 StandardMethodCodec 编解码与数据类型限制

`StandardMethodCodec` 使用一种自定义的二进制格式对方法名、参数和结果进行序列化。支持的数据类型包括：
- `null`、`bool`、`int`、`double`、`String`、`Uint8List`、`Int32List`、`Int64List`、`Float64List`
- `List<Object?>` 和 `Map<String, Object?>`

自定义对象必须先手动转换为 `Map<String, Object>`，再通过 MethodChannel 传递。Flutter 侧收到后再反序列化为 Dart 对象。对于复杂的数据结构，建议使用 JSON 字符串作为中间格式，或引入 Pigeon 生成类型安全代码。

### 三、混合导航与生命周期管理

#### 3.1 原生页面与 Flutter 页面的跳转方式

原生跳转到 Flutter 页面通常有两种方式：
- **使用 `FlutterActivity`**：最简单的方式，适合全屏 Flutter 页面。
- **使用 `FlutterFragment`**：适合在原生页面中嵌入部分 Flutter UI（如 Flutter 实现的详情页）。

#### 3.2 返回键与路由同步

当用户点击 Android 返回键时，事件首先被原生 `Activity` 的 `onBackPressed()` 捕获。如果当前展示的是 `FlutterFragment`，需要将返回事件转发给 Flutter 的 `SystemNavigator.pop()` 或 `WillPopScope`/`PopScope`：

```java
@Override
public void onBackPressed() {
    if (flutterFragment != null && flutterFragment.onBackPressed()) {
        return; // Flutter 消费了返回事件
    }
    super.onBackPressed();
}
```

#### 3.3 Engine 缓存与预加载策略

为了降低 Flutter 页面的首次启动白屏时间，可以在 `Application.onCreate()` 中预加载（warm up）一个 `FlutterEngine`：

```java
FlutterEngine engine = new FlutterEngine(context);
engine.getNavigationChannel().setInitialRoute("/");
engine.getDartExecutor().executeDartEntrypoint(
    DartExecutor.DartEntrypoint.createDefault()
);
FlutterEngineCache.getInstance().put("main_engine", engine);
```

使用时从缓存中取出：

```java
FlutterEngine engine = FlutterEngineCache.getInstance().get("main_engine");
```

### 四、Flutter 集成的决策框架

在决定是否将 Flutter 引入现有原生 Android 项目时，应从以下维度评估：

| 维度 | 适合 Flutter | 不适合 Flutter |
|------|-------------|---------------|
| **团队规模** | 有专门的跨平台团队或 iOS/Android 人员愿意学习 Dart | 团队极小，没有学习新技术的余量 |
| **页面类型** | 内容展示型、表单型、动画丰富的页面 | 重度依赖系统 API（如蓝牙、NFC、Camera2）的页面 |
| **性能要求** | 普通列表、图文详情、设置页 | 60fps 游戏、视频编辑、AR |
| **包体积敏感度** | 可接受增加 4-8MB（Engine + assets） | 对 APK 体积有极致要求（如 < 10MB） |
| **长期维护** | 需要同时维护 iOS 和 Android，希望代码复用 | 仅维护 Android 单端，引入 Flutter 反而增加复杂度 |

## 源码分析

### FlutterEngine 构造与系统 Channel 创建

在 `io.flutter.embedding.engine.FlutterEngine` 的构造函数中：

```java
public FlutterEngine(@NonNull Context context, @NonNull FlutterLoader flutterLoader,
                     @NonNull FlutterJNI flutterJNI, @NonNull PlatformViewsController platformViewsController,
                     @Nullable String[] dartVmArgs, boolean automaticallyRegisterPlugins,
                     boolean waitForRestorationData) {
    this.dartExecutor = new DartExecutor(flutterJNI, assetManager);
    this.platformChannel = new PlatformChannel(dartExecutor);
    this.navigationChannel = new NavigationChannel(dartExecutor);
    this.textInputChannel = new TextInputChannel(dartExecutor);
    // ... 更多系统 Channel
}
```

逐行解读：
- `DartExecutor` 是 Dart 代码的执行器，它通过 `FlutterJNI` 与底层的 C++ Engine 通信。
- `PlatformChannel` 处理平台相关调用（如剪贴板、HapticFeedback）。
- `NavigationChannel` 处理路由跳转（如 `SystemNavigator.pop()`）。
- `TextInputChannel` 处理软键盘输入。
- 这些 Channel 在 `FlutterEngine` 构造时即被创建，因此 Dart 代码一旦运行即可使用它们。

### MethodChannel 的编解码链路

在 `io.flutter.plugin.common.MethodChannel` 中：

```java
public void invokeMethod(String method, @Nullable Object arguments, Result callback) {
    messenger.send(
        name,
        codec.encodeMethodCall(new MethodCall(method, arguments)),
        callback != null ? new IncomingResultHandler(callback) : null
    );
}
```

`StandardMethodCodec.encodeMethodCall()` 将 `MethodCall` 序列化为 `ByteBuffer`：
1. 写入方法名的长度和内容。
2. 写入参数的类型标记和值（递归处理 List 和 Map）。
3. 通过 `BinaryMessenger`（底层是 `FlutterJNI`）将字节数据传递到 Dart Isolate。

Dart 侧的 `MethodChannel` 使用对应的 `StandardMethodCodec` 解码，调用注册的方法处理器，然后将结果反向编码回平台侧。

### FlutterActivityAndFragmentDelegate 生命周期转发

`FlutterActivity` 和 `FlutterFragment` 本身并不直接管理 Engine，而是通过 `FlutterActivityAndFragmentDelegate` 进行代理。该 Delegate 负责：
- `onCreate()` / `onCreateView()`：创建或从缓存中获取 `FlutterEngine`，设置 `Surface`。
- `onResume()` / `onPause()`：通知 Engine 应用进入前台/后台。
- `onDestroy()` / `onDestroyView()`：决定是否销毁 Engine（如果 Engine 是从缓存中获取的，通常不销毁；如果是临时创建的，则销毁）。

## 最佳实践

1. **多页面场景优先使用 FlutterEngineGroup**：相比独立创建多个 Engine，EngineGroup 可以显著降低内存占用和启动延迟。
2. **MethodChannel 命名使用唯一域名前缀**：如 `com.example.news/app`、`com.example.news/payment`，避免与第三方插件的 Channel 名称冲突。
3. **平台侧耗时操作必须切到后台线程**：在 MethodChannel 回调中启动 `Coroutine` 或 `AsyncTask`（已废弃则使用 `Executor`），完成后切回主线程调用 `result.success()`。
4. **对 Flutter 页面做按需加载**：首屏仍使用原生以提升启动速度，非首屏或低频页面使用 Flutter，平衡性能与开发效率。
5. **Engine 缓存策略要匹配业务场景**：对于高频访问的 Flutter 页面（如首页），可以长期缓存 Engine；对于低频页面，使用完即销毁以释放内存。
6. **统一处理返回键和配置变更**：在宿主 `Activity` 中正确转发 `onBackPressed()` 和 `onConfigurationChanged()`，避免 Flutter 页面因未收到事件而行为异常。
7. **混合项目中资源文件要正确合并**：Flutter 模块的 `assets` 和原生项目的 `assets` 需要在 `build.gradle` 中正确配置合并规则，防止运行时资源缺失。
8. **版本锁定与升级策略**：Flutter Engine 与 Android Gradle Plugin、Kotlin 版本可能存在兼容性问题。应在团队文档中记录当前使用的 Flutter 版本和升级流程。

## 常见坑点

1. **Engine 未在 Activity 销毁时释放**：如果 `FlutterEngine` 是临时创建的，但 `onDestroy()` 中忘记调用 `engine.destroy()`，会导致 Dart VM、渲染线程和 GPU 资源泄漏。
2. **在子线程调用 `result.success()`**：MethodChannel 的结果回调必须在 Platform Thread（主线程）执行。子线程直接调用会导致 Flutter 层断言失败并崩溃。
3. **混合项目中原生与 Flutter 的 Gradle 版本冲突**：Flutter 模块通常有特定的 Gradle 和 Kotlin 插件版本要求。如果原生项目的版本与 Flutter 模块不一致，可能导致构建失败。
4. **未处理 `FlutterActivity` 的配置变更**：屏幕旋转等配置变更会导致 `FlutterActivity` 重建，如果未正确缓存 Engine，Dart 代码会重新执行，导致用户状态丢失。
5. **MethodChannel 传递了不支持的数据类型**：如传递自定义 Java 对象或 `Date`，`StandardMethodCodec` 会抛出 `IllegalArgumentException`。必须先手动序列化为 `Map` 或 `String`。
6. **Flutter 页面白屏时间过长**：如果未做 Engine 预加载，用户点击跳转到 Flutter 页面时需要等待 Dart VM 启动、资源加载、首帧渲染，体验极差。
7. **路由状态不同步**：原生页面栈和 Flutter Navigator 页面栈是独立的。如果用户通过原生返回键直接关闭了宿主 Activity，Flutter 的 Navigator 历史记录不会自动清理，下次进入时可能看到错误页面。

## 知识延伸

1. **Pigeon 类型安全通道**：对于复杂的 MethodChannel 通信，可以使用 Flutter 团队推出的 Pigeon 工具。Pigeon 通过定义接口描述文件自动生成 Dart、Java、Objective-C 的类型安全通道代码，消除了手写编解码的繁琐和类型错误风险。
2. **Flutter 的 Add-to-App 与 Module 模式**：Flutter 支持以 AAR 形式集成到现有原生项目中（Android），或以 Framework 形式集成到 iOS 项目中。Add-to-App 模式适合渐进式引入 Flutter，而不需要重写整个应用。
3. **Texture 与 PlatformView**：如果需要在 Flutter 中嵌入原生相机预览或地图，可以使用 `Texture`（性能更好，但集成复杂）或 `PlatformView`（集成简单，但性能开销较大）。Android 的 `PlatformView` 通过 `VirtualDisplay` 渲染原生 View，存在额外的内存拷贝。
4. **Impeller 渲染引擎**：Flutter 正在逐步用自研的 Impeller 引擎替代 Skia，以解决早期的 shader compilation jank 问题。Impeller 在 iOS 上已默认启用，Android 版本也在快速迭代中。混合开发团队应关注 Impeller 对 `Surface` 和 `Texture` 接口的兼容性变化。
5. **Flutter 与原生状态管理的一致性**：在混合项目中，原生层和 Flutter 层可能各自维护一份用户状态（如登录态）。建议通过 MethodChannel 或共享数据库（如 MMKV/Room）建立单一事实来源（Single Source of Truth），避免状态不一致。

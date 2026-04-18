# 第九天：Activity 生命周期源码（AMS + ActivityThread）、启动模式与任务栈、Intent Flag 全解

## 学习目标

- 深入阅读 Android 框架源码，理解 Activity 从创建、暂停到销毁的完整链路。
- 将每一个生命周期回调精准映射到 AMS（ActivityManagerService）与 ActivityThread 中的具体方法。
- 彻底掌握四种启动模式以及 Intent Flag 对任务栈图结构的改变方式。
- 能够在配置变更、进程死亡、返回导航等场景下准确预测生命周期转换顺序。
- 建立从应用层 API 到系统服务层的完整认知框架，为后续分析 Window、Surface 打下基础。

## 核心概念

### 一、ActivityManagerService（AMS）与任务栈管理

AMS 是 Android 系统服务中最重要的组件之一，运行在 system_server 进程中，负责维护全局的 Activity 状态、任务记录（TaskRecord / Task）以及进程绑定关系。每一个 Activity 在 AMS 中都有对应的 `ActivityRecord`，每一个任务栈对应 `Task`（Android 12 之后 Task 取代了旧版的 TaskRecord）。AMS 通过 `ActivityTaskManagerService`（ATMS，Android 10 之后从 AMS 拆分出来）向客户端暴露 `IActivityTaskManager` 接口。

当应用进程调用 `startActivity()` 时，实际是通过 Binder IPC 将请求发送到 ATMS。ATMS 中的 `ActivityStarter` 负责解析 Intent、权限、启动模式、Flag，并最终决定是复用已有实例还是创建新的 Activity 实例。`ActivityStack` 和 `ActivityStackSupervisor` 则负责维护任务栈的层级关系，处理前台/后台切换。

### 二、ActivityThread 与 H Handler

ActivityThread 是应用进程的主线程入口，它不是一个 Thread 的子类，而是一个管理应用主线程消息循环的类。ActivityThread 内部有一个名为 `H` 的 Handler，专门处理来自 AMS 的生命周期消息，例如 `LAUNCH_ACTIVITY`、`PAUSE_ACTIVITY`、`STOP_ACTIVITY`、`DESTROY_ACTIVITY` 等。

关键方法包括：
- `handleLaunchActivity()`：接收 `ActivityClientRecord`，调用 `performLaunchActivity()` 完成 Activity 的创建和 `onCreate()` 回调。
- `handleResumeActivity()`：调用 `performResumeActivity()` 触发 `onResume()`，然后将 DecorView 添加到 WindowManager。
- `handlePauseActivity()` 和 `handleStopActivity()`：分别触发 `onPause()` 和 `onStop()`，并向 AMS 报告完成状态。

Instrumentation 类穿插在这些调用中，用于拦截生命周期事件，这也是自动化测试框架（如 Espresso）能够实现的基础。

### 三、启动模式与任务栈行为

Android 提供了四种启动模式，每种模式都会改变 `ActivityStarter` 对目标任务的解析逻辑：

- **standard（默认）**：每次启动都会创建新的 Activity 实例，放入启动它的任务栈中。
- **singleTop**：如果目标 Activity 已经位于任务栈的顶部，则复用该实例并调用 `onNewIntent()`；否则创建新实例。
- **singleTask**：系统会寻找具有相同 taskAffinity 的任务栈。如果找到，将该任务栈切到前台，并清除栈中位于目标 Activity 之上的所有 Activity；如果目标 Activity 不存在，则创建新实例。如果没有匹配的任务栈，则新建一个任务栈。
- **singleInstance**：与 singleTask 类似，但更加严格——该 Activity 独占一个任务栈，且该任务栈中不允许存在其他 Activity。

taskAffinity 属性决定了 Activity 倾向于归属于哪个任务栈。默认情况下，所有 Activity 的 taskAffinity 等于应用包名。当结合 `FLAG_ACTIVITY_NEW_TASK` 或 `allowTaskReparenting` 使用时，taskAffinity 会影响任务栈的分配和重新归属。

### 四、Intent Flag 全解

Intent Flag 是在运行时动态控制 Activity 启动行为的强大工具，它们可以覆盖 Manifest 中声明的启动模式。常见 Flag 包括：

- **FLAG_ACTIVITY_NEW_TASK**：等同于 singleTask 的找栈行为，通常用于从非 Activity Context 启动 Activity。
- **FLAG_ACTIVITY_CLEAR_TOP**：如果目标 Activity 存在于目标任务栈中，则清除其上方的所有 Activity。如果与 SINGLE_TOP 配合使用，则复用目标实例并通过 `onNewIntent()` 传递新 Intent；否则目标 Activity 会被 finish 后重新创建。
- **FLAG_ACTIVITY_SINGLE_TOP**：等同于 singleTop 的顶部复用行为。
- **FLAG_ACTIVITY_NO_HISTORY**：被启动的 Activity 不会保留在任务栈中，用户离开后即被 finish。
- **FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS**：该 Activity 所属的任务不会出现在最近任务列表中。
- **FLAG_ACTIVITY_REORDER_TO_FRONT**：如果目标 Activity 已存在于任务栈中，则将其移到栈顶，而不清除其他 Activity。
- **FLAG_ACTIVITY_CLEAR_TASK**：与 NEW_TASK 配合使用，启动新任务时会先清空该任务中的所有现有 Activity。

这些 Flag 在 `ActivityStarter.startActivityUnchecked()` 中被逐条解析，并与 launchMode、taskAffinity 共同决定最终的启动路径。

## 源码分析

### 一、ATMS 中的启动链路（AOSP）

从应用层调用 `startActivity()` 开始，整个调用链如下：

1. `ContextImpl.startActivity()` → `Instrumentation.execStartActivity()`
2. `ActivityTaskManager.getService().startActivity()`（Binder 调用进入 system_server）
3. `ActivityTaskManagerService.startActivity()` → `startActivityAsUser()`
4. `ActivityStarter.executeRequest()`：解析 Intent、权限、调用者身份
5. `ActivityStarter.startActivityUnchecked()`：核心决策点，评估 launchMode、taskAffinity、Flag，决定复用或创建
6. `RootWindowContainer.resolveActivity()` → `ActivityStack.startActivityLocked()`
7. 如果需要创建新进程：`ActivityManagerService.startProcessLocked()` → Zygote fork 新进程
8. 新进程启动后，`ActivityThread.main()` 被调用，建立 Looper 并向 ATMS 注册

在 `startActivityUnchecked()` 中，关键逻辑包括：
- 检查 `FLAG_ACTIVITY_NEW_TASK`，决定是否创建新任务。
- 检查 `FLAG_ACTIVITY_CLEAR_TOP`，调用 `ActivityStack.finishActivityLocked()` 清除目标 Activity 上方的所有 Activity。
- 根据 launchMode 和已有实例的位置，决定调用 `deliverNewIntent()` 还是 `startActivity()`。

### 二、ActivityThread 中的生命周期处理

当 AMS 决定启动 Activity 后，通过 Binder 向应用进程发送消息。ActivityThread 的 `H` Handler 接收并处理：

**handleLaunchActivity() 逐行解读：**

```java
private Activity performLaunchActivity(ActivityClientRecord r, Intent customIntent) {
    // 1. 通过 ClassLoader 加载 Activity 类
    java.lang.ClassLoader cl = appContext.getClassLoader();
    // 2. Instrumentation 创建 Activity 实例（通常通过反射 newInstance）
    Activity activity = mInstrumentation.newActivity(cl, component.getClassName(), r.intent);
    // 3. 创建 Application（如果尚未创建）
    Application app = r.packageInfo.makeApplication(false, mInstrumentation);
    // 4. 调用 activity.attach()，建立 Window、WindowManager、UI Context 的关联
    activity.attach(appContext, this, getInstrumentation(), r.token,
            r.ident, app, r.intent, r.activityInfo, title, r.parent,
            r.embeddedID, r.lastNonConfigurationInstances, config,
            r.referrer, r.voiceInteractor, window, r.configCallback,
            r.assistToken, r.shareableActivityToken);
    // 5. 触发 onCreate()
    mInstrumentation.callActivityOnCreate(activity, r.state);
    return activity;
}
```

`activity.attach()` 是连接 Activity 与窗口系统的关键步骤。它创建了 PhoneWindow，并设置了 WindowManager，这使得后续 `setContentView()` 能够将视图挂载到窗口上。

**handlePauseActivity() 逐行解读：**

```java
public void handlePauseActivity(IBinder token, boolean finished, ...) {
    ActivityClientRecord r = mActivities.get(token);
    if (r != null) {
        // 1. 触发 onPause()
        performPauseActivity(r, finished, reason, pendingActions);
        // 2. 通知 AMS 暂停完成
        if (r.isPreHoneycomb()) {
            QueuedWork.waitToFinish(); // 等待 SharedPreferences apply 完成
        }
        // 3. 通过 ActivityManager.getService().activityPaused(token) 报告状态
    }
}
```

`performPauseActivity()` 内部调用 `activity.performPause()`，该方法又会调用 `onPause()`。注意 `mCalled` 标志位：如果子类覆写了 `onPause()` 但没有调用 `super.onPause()`，框架会抛出 `SuperNotCalledException`。

### 三、Activity.java 中的 perform 方法

在 `Activity.java` 中，`performCreate()`、`performResume()`、`performDestroy()` 等方法是框架内部调用生命周期回调的统一入口：

```java
final void performCreate(Bundle icicle, PersistableBundle persistentState) {
    mCanEnterPictureInPicture = true;
    restoreManagedDialogs(icicle);
    mFragments.noteStateNotSaved();
    mCalled = false;
    onCreate(icicle, persistentState); // 调用子类的 onCreate
    if (!mCalled) {
        throw new SuperNotCalledException(...);
    }
    mFragments.dispatchActivityCreated();
}
```

`mCalled` 机制确保了所有生命周期回调都必须调用父类实现，这是 Android 框架保证状态一致性的重要手段。

## 最佳实践

1. **避免在 onCreate 和 onResume 中执行耗时操作**：这两个回调阻塞了 Activity 的启动和显示，应将初始化工作延迟到 `onStart()` 或后台线程中执行。
2. **ViewModel 与 onSaveInstanceState 配合使用**：`ViewModel` 适合存储与 UI 相关的临时数据（如列表滚动位置、用户输入），在配置变更时自动保留；`onSaveInstanceState` 则用于应对进程死亡后的数据恢复，两者互补。
3. **优先使用显式 Intent Flag 而非 Manifest launchMode**：当启动行为依赖于调用方时（例如从通知、小部件、Deep Link 启动），使用 Flag 更加灵活，避免了在 Manifest 中硬编码全局行为。
4. **谨慎使用 singleTask 和 taskAffinity**：singleTask 会清除目标 Activity 上方的所有 Activity，容易导致用户困惑；taskAffinity 的误用可能导致 Activity 出现在意想不到的任务栈中。
5. **始终调用 super.onXxx()**：在所有生命周期回调的覆写中，必须调用父类方法，否则会在运行时抛出 `SuperNotCalledException`。
6. **正确处理配置变更**：如果使用了 `android:configChanges`，需要手动在 `onConfigurationChanged()` 中处理布局、资源、方向的变更，框架不会再自动重建 Activity。
7. **从非 Activity Context 启动 Activity 必须加 NEW_TASK**：例如从 Service 或 BroadcastReceiver 中启动 Activity，必须设置 `FLAG_ACTIVITY_NEW_TASK`，否则会抛出 `AndroidRuntimeException`。
8. **理解 onDestroy 的不可靠性**：当系统因内存不足杀死进程时，`onDestroy()` 不会被调用。因此不要在该方法中执行关键的数据持久化操作。

## 常见坑点

1. **误以为 onDestroy() 一定会被调用**：进程被系统杀死时，所有生命周期回调都会被跳过，关键数据应在 `onPause()` 或 `onStop()` 中保存。
2. **singleTask 与 taskAffinity 的副作用**：将 singleTask Activity 的 taskAffinity 设为与包名不同，可能导致用户通过最近任务切换时看到多个任务卡片，行为难以预测。
3. **CLEAR_TOP + singleTop 的 Intent 传递**：`FLAG_ACTIVITY_CLEAR_TOP` 与 `FLAG_ACTIVITY_SINGLE_TOP` 组合使用时，目标实例会被复用，但新 Intent 通过 `onNewIntent()` 传递。如果开发者只在 `onCreate()` 中读取 Intent 数据，会错过更新。
4. **configChanges 的误解**：设置 `android:configChanges="orientation|screenSize"` 并不会阻止 Activity 被销毁重建，它只是让框架跳过默认的销毁/重建流程，改为调用 `onConfigurationChanged()`。开发者仍需手动处理所有变更。
5. **startActivityForResult 与 singleTask / singleInstance 的兼容性问题**：从 Android 11 开始，如果启动方和目标 Activity 位于不同任务栈，或者目标使用了 singleInstance，可能无法收到 `onActivityResult()` 回调。
6. **Activity 启动时的黑白屏问题**：如果 `onCreate()` 到 `onResume()` 之间耗时过长，用户会看到窗口背景色（通常是白色或黑色）。可以通过设置窗口背景图或采用 SplashScreen API 来缓解。
7. **多窗口模式下的生命周期变化**：在分屏或自由窗口模式下，Activity 的 `onMultiWindowModeChanged()` 和 `onPictureInPictureModeChanged()` 会被调用，生命周期行为与全屏模式有所不同。

## 知识延伸

- **Window 与 DecorView 的关系**：Activity 的 `attach()` 方法创建了 PhoneWindow，而 `setContentView()` 实际上是将布局添加到 PhoneWindow 内部的 DecorView 中。理解这一点有助于分析 Dialog、PopupWindow 的显示原理。
- **Activity 启动优化（App Startup）**：Android 10 引入了 `App Startup` 库，用于标准化初始化逻辑；而 `SplashScreen API`（Android 12+）则规范了启动画面的实现方式。
- **进程启动与 Zygote**：当 AMS 决定创建新进程时，会通过 Zygote 进程 fork 出应用进程。Zygote 预先加载了常用的类和资源，因此 fork 后的进程启动速度远快于从零创建。
- **Activity 的窗口动画**：Activity 的进入/退出动画由 `ActivityTransitionManager` 和 `WindowManager` 协同完成。Android 5.0 引入的共享元素过渡（Shared Element Transition）底层依赖于 `TransitionManager` 和 `ViewOverlay`。
- **后台启动限制（Android 10+）**：从 Android 10 开始，后台应用启动 Activity 受到严格限制，通常需要显示通知或使用 `fullScreenIntent` 才能从后台唤起界面。

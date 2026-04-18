# 第九天作业批改与参考答案

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 源码时序图 | 20% | 包含 10 个以上关键方法，正确标出 Binder 边界；`executeRequest` 与 `startActivityUnchecked` 的作用描述准确。 |
| 启动模式矩阵 | 15% | 表格完整，实验设计覆盖四种启动模式与四种 Flag 组合；实例复用/新建的判断逻辑正确。 |
| 配置变更分析 | 15% | 能区分 `onConfigurationChanged` 与重建流程；对 `handleRelaunchActivity` 的引用和解释到位。 |
| Intent Flag 源码 | 15% | 对 `CLEAR_TOP` 的 `finishActivity` 调用链描述清晰；`SINGLE_TOP` 的差异分析正确。 |
| 进程死亡实验 | 15% | 实验步骤完整，现象描述准确；对 AMS 保留 `icicle` 并在重建时传递的机制解释正确。 |
| 设计与场景题 | 20% | Deep Link 任务栈方案兼顾独立性与历史状态；多窗口生命周期判断合理；SplashActivity 代码逻辑正确。 |

---

## 逐题讲解

### 第 1 题：源码走读与时序图

**参考答案核心链路：**

1. `ContextImpl.startActivity(Intent)`
2. `Instrumentation.execStartActivity(...)`
3. `ActivityTaskManager.getService().startActivity(...)` —— **Binder IPC 进入 system_server**
4. `ActivityTaskManagerService.startActivity(...)`
5. `ActivityTaskManagerService.startActivityAsUser(...)`
6. `ActivityStarter.executeRequest(...)` —— 解析调用者、权限、Intent
7. `ActivityStarter.startActivityUnchecked(...)` —— 核心决策：launchMode、taskAffinity、Flag
8. `RootWindowContainer.resolveActivity(...)`
9. `ActivityStackSupervisor.resumeFocusedStacksTopActivities(...)`
10. `ActivityThread.scheduleLaunchActivity(...)` —— **Binder IPC 返回应用进程**
11. `H.handleMessage()` 处理 `LAUNCH_ACTIVITY`
12. `ActivityThread.handleLaunchActivity(...)`
13. `ActivityThread.performLaunchActivity(...)`
14. `mInstrumentation.callActivityOnCreate(activity, r.state)`
15. `Activity.onCreate(Bundle)`

**核心思路分析：**
- `executeRequest` 主要负责请求参数的校验和初步解析，包括调用者身份、Intent 的解析、权限检查等。
- `startActivityUnchecked` 是任务栈和启动模式的核心决策点，它根据 launchMode、taskAffinity、Intent Flag 决定目标 Activity 应该放入哪个任务栈，是复用已有实例还是创建新实例。

**常见错误：**
- 时序图中遗漏了 AMS/ATMS 侧（system_server 进程），直接从 `Instrumentation` 跳到了 `ActivityThread`。
- 混淆 `startActivityUnchecked` 与 `startActivityLocked` 的职责，前者做决策，后者做入栈。

---

### 第 2 题：启动模式矩阵实验

**参考答案表格（简化版）：**

| 启动模式 | 普通启动 | + NEW_TASK | + CLEAR_TOP | + CLEAR_TOP \| SINGLE_TOP |
|----------|----------|------------|-------------|---------------------------|
| standard | 新建实例，同任务 | 新建实例，新任务 | 新建实例，清除上方 | 同左 |
| singleTop | 顶部复用/新建 | 顶部复用/新建，可能新任务 | 清除上方，顶部复用/新建 | 复用并 `onNewIntent` |
| singleTask | 复用或新建，可能新任务 | 同左 | 清除上方，复用/新建 | 复用并 `onNewIntent` |
| singleInstance | 复用或新建，独占任务 | 同左 | 清除上方（无其他 Activity），复用/新建 | 复用并 `onNewIntent` |

**核心思路分析：**
- `standard` 不受 `CLEAR_TOP` 和 `SINGLE_TOP` 影响（除非配合其他 Flag），始终创建新实例。
- `singleTop` 的核心是"顶部复用"，只有在目标 Activity 位于栈顶时才复用。
- `singleTask` 的核心是"任务内唯一"，如果任务中已存在该 Activity，则清除其上方的所有 Activity。
- `singleInstance` 的核心是"任务内独占"，其行为与 `singleTask` 类似，但任务中不允许有其他 Activity。

**常见错误：**
- 混淆 `singleTask` 与 `singleInstance`，认为两者都会清除上方 Activity，但忽略了 `singleInstance` 的任务中本来就没有其他 Activity。
- 没有打印 `getTaskId()`，导致无法区分是否创建了新任务。

---

### 第 3 题：配置变更下的生命周期

**参考答案：**

当 Activity 声明了 `android:configChanges="orientation|screenSize"` 时，系统在检测到配置变更（如屏幕旋转）后，不会执行默认的销毁重建流程。相反，它会调用 `ActivityThread.handleConfigurationChanged()`，最终触发 Activity 的 `onConfigurationChanged()`。这是因为框架认为开发者已经声明会自行处理这些配置变更，因此跳过了 `ActivityThread.handleRelaunchActivity()` 路径。

对于未声明 `configChanges` 的 Activity，屏幕旋转会触发 `handleRelaunchActivity()`。该方法的核心逻辑是：
1. 先调用 `performPauseActivity()`、`performStopActivity()`、`performDestroyActivity()` 销毁旧 Activity；
2. 同时保存 `lastNonConfigurationInstances`（用于 `onRetainNonConfigurationInstance`）和 `state` Bundle；
3. 然后调用 `performLaunchActivity()` 和 `handleResumeActivity()` 重新创建并恢复 Activity。

**核心思路分析：**
- `handleRelaunchActivity` 是框架内部处理配置变更重建的统一入口，它本质上是"先销毁再创建"的自动化流程。
- `configChanges` 的作用是让系统跳过这个自动化流程，将控制权交给开发者。

**常见错误：**
- 认为 `configChanges` 会阻止配置变更本身的发生，实际上配置变更仍然发生，只是 Activity 不会被重建。
- 混淆 `handleRelaunchActivity` 与 `handleLaunchActivity` 的调用时机，前者只在配置变更等需要重建的场景下调用。

---

### 第 4 题：FLAG_ACTIVITY_CLEAR_TOP 源码分析

**参考答案：**

在 `ActivityStarter.startActivityUnchecked()` 中，当检测到 `FLAG_ACTIVITY_CLEAR_TOP` 时，框架会调用 `ActivityStack.finishActivityLocked()` 来 finish 目标 Activity 上方任务栈中的所有 Activity。假设任务栈为 A → B → C → D，启动 B 并设置 `CLEAR_TOP`，则 C 和 D 会被依次 finish，任务栈变为 A → B。

如果同时设置了 `FLAG_ACTIVITY_SINGLE_TOP`，框架会进一步检查 B 是否位于栈顶。由于 C 和 D 被清除后 B 确实位于栈顶，因此 B 会被复用，新 Intent 通过 `onNewIntent()` 传递给 B。如果没有设置 `SINGLE_TOP`，则 B 也会被 finish，然后重新创建一个新的 B 实例放入栈中。

**核心思路分析：**
- `CLEAR_TOP` 的作用是"清理上方"，它不保证目标实例被复用。
- `SINGLE_TOP` 的作用是"顶部复用"，两者结合才能实现"清理并复用"的效果。

**常见错误：**
- 认为 `CLEAR_TOP` 本身就一定会复用目标 Activity，忽略了没有 `SINGLE_TOP` 时目标也会被重建的情况。
- 混淆 `finishActivityLocked` 与 `removeActivityFromHistoryLocked` 的区别，前者会触发生命周期回调，后者直接从历史中移除。

---

### 第 5 题：进程死亡模拟与状态恢复

**参考答案：**

当系统因内存不足杀死应用进程时，AMS 会保留每个 Activity 的 `ActivityRecord`，其中包括 `icicle`（即 `onSaveInstanceState()` 保存的 Bundle）。当用户通过最近任务列表或其他方式返回应用时，AMS 会请求 Zygote 重新 fork 应用进程，并通过 `ActivityThread.handleLaunchActivity()` 重新启动 Activity。在 `performLaunchActivity()` 中，之前保存的 `icicle` Bundle 会被传递给 `mInstrumentation.callActivityOnCreate(activity, r.state)`，因此 `onCreate(Bundle)` 能够恢复数据。

普通 `ViewModel` 的数据存储在 `ViewModelStore` 中，而 `ViewModelStore` 是依附于 Activity 实例的。进程死亡后，Activity 实例和 `ViewModelStore` 都被销毁，因此普通 ViewModel 数据会丢失。只有使用 `SavedStateHandle` 的 ViewModel，才能将数据持久化到 `icicle` Bundle 中，从而在进程重建后恢复。

**核心思路分析：**
- AMS 是跨进程存活的，它保存了足够的信息来重建 Activity；而应用进程内的对象（如 ViewModel）在进程死亡后全部丢失。
- `SavedStateHandle` 的本质是将数据序列化到 Bundle 中，由 AMS 代为保存。

**常见错误：**
- 认为 `onSaveInstanceState()` 在每次 `onPause()` 时都会被调用，实际上它只在 Activity 可能被系统杀死时调用（如按 Home 键、旋转屏幕、进程回收）。
- 混淆 `onSaveInstanceState` 与 `onRestoreInstanceState` 的调用时机，后者在 `onStart()` 之后调用。

---

### 第 6 题：Deep Link 与任务栈清理

**参考答案：**

如果 Deep Link 使用 `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK`，用户按返回键退出商品详情页时，会直接退出应用（因为任务栈中只有这一个 Activity）。如果用户原本已经在应用内浏览了其他页面，Deep Link 会清除他之前的所有浏览状态，因为 `CLEAR_TASK` 会清空整个任务栈。

更优雅的方案是：
- 不使用 `CLEAR_TASK`，而是使用 `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP` 启动一个"路由 Activity"（如 `MainActivity`）。
- 在 `MainActivity` 中解析 Deep Link，然后根据商品 ID 导航到商品详情页。
- 这样，`MainActivity` 会被复用（如果已在栈中），其上方的 Activity 会被清除，但用户之前的其他任务栈历史（如购物车、订单页）可以通过 `MainActivity` 的导航恢复。
- 或者，使用 Android 的 `TaskStackBuilder` 来构建完整的返回栈，让 Deep Link 启动的商品详情页具有合理的返回路径（如 商品详情 → 商品列表 → 首页）。

**核心思路分析：**
- `CLEAR_TASK` 是一把双刃剑，它能确保 Deep Link 的干净入口，但会彻底破坏用户的历史状态。
- `TaskStackBuilder` 是 Android 官方推荐的 Deep Link 任务栈管理方案，能够兼顾独立性和一致性。

**常见错误：**
- 只关注 Deep Link 的直达效果，忽略了用户按返回键时的预期行为。
- 错误地认为 `NEW_TASK` 一定会创建新任务，实际上如果 taskAffinity 相同，可能会复用现有任务。

---

### 第 7 题：多窗口模式下的生命周期

**参考答案：**

在分屏模式下，当用户点击应用 B 的窗口时，应用 A 的 Activity 会调用 `onPause()`，但不会调用 `onStop()`（因为应用 A 的窗口仍然部分可见）。如果用户将应用 A 完全遮挡或切换到其他全屏应用，才会调用 `onStop()`。

对于正在播放视频的应用 A：
- 应该在 `onPause()` 中暂停视频播放，因为此时应用 A 已经失去了用户焦点，继续播放会分散用户注意力。
- 在 `onResume()` 中恢复播放，因为此时用户重新将焦点切换回了应用 A。
- `onMultiWindowModeChanged()` 用于通知 Activity 进入了或退出了多窗口模式，适合在此处调整 UI 布局（如改变视频控件的大小或位置），但不适合直接控制播放/暂停逻辑。

**核心思路分析：**
- 多窗口模式下，`onPause()` 的语义从"不可见"变成了"失去焦点"，这是 Android 7.0 引入多窗口时最重要的生命周期语义变化。
- `onStop()` 仍然表示"完全不可见"，在多窗口下调用时机比 `onPause()` 更晚。

**常见错误：**
- 在 `onStop()` 中才暂停视频，导致用户点击另一个窗口后视频仍在播放。
- 在 `onMultiWindowModeChanged()` 中直接控制播放/暂停，混淆了模式变更与焦点变更的语义。

---

### 第 8 题：防重复启动的 SplashActivity

**参考答案代码骨架：**

```java
public class SplashActivity extends AppCompatActivity {
    private static final String EXTRA_FROM_RECENTS = "from_recents";
    private boolean hasNavigated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        if ((getIntent().getFlags() & Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT) != 0) {
            // 从最近任务列表切回，直接 finish 并恢复之前页面
            finish();
            return;
        }

        // 正常从桌面启动
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!hasNavigated) {
                hasNavigated = true;
                startActivity(new Intent(SplashActivity.this, MainActivity.class));
                finish();
            }
        }, 2000);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // 如果 SplashActivity 已经存在但被重新启动
        if ((intent.getFlags() & Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT) != 0) {
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        hasNavigated = true; // 防止延迟任务在 Activity 销毁后继续执行
    }
}
```

**核心思路分析：**
- `FLAG_ACTIVITY_BROUGHT_TO_FRONT` 是判断 Activity 是否由最近任务列表切回的关键标志。
- `singleTask` 模式下，如果 SplashActivity 已经存在于任务栈中，再次启动它会触发 `onNewIntent()` 而不是 `onCreate()`。
- 使用 `hasNavigated` 标志位防止延迟任务在 Activity 被意外销毁后仍然执行导航操作。

**常见错误：**
- 在 `onNewIntent()` 中没有处理 `BROUGHT_TO_FRONT` 的情况，导致从最近任务切回时仍然显示闪屏。
- 使用 `singleInstance` 而不是 `singleTask`，导致 SplashActivity 与后续页面不在同一任务栈中，返回行为异常。
- 没有移除延迟任务的 Handler 回调，造成内存泄漏或重复导航。

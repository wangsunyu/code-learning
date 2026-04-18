# 第三十天 作业批改标准

## 评分标准

| 维度 | 权重 | 说明 |
|------|------|------|
| Handler 泄漏修复 | 20% | 成功复现泄漏、准确指出泄漏原点、重构为 static + WeakReference 后泄漏消失。 |
| Fragment View 泄漏修复 | 20% | 成功复现、在 leak trace 中定位字段、修复后通过验证。 |
| CI 集成 | 15% | LeakCanary Instrumentation 配置正确、测试能捕获故意引入的泄漏。 |
| 源码理解 | 20% | 准确描述 ObjectWatcher/HeapAnalyzer 机制、AOSP mActivities 与泄漏关系。 |
| 架构设计 | 15% | 四个功能的防泄漏方案具体可行、CI 检查方案可落地。 |
| 误报排查 | 10% | 正确区分系统泄漏与应用泄漏、了解 LeakCanary 排除机制。 |

## 逐题讲解

### 练习 1：Handler 内部类泄漏复现与修复

#### 参考答案
**原始泄漏代码**：
```kotlin
class LeakyActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_leaky)
        handler.postDelayed(object : Runnable {
            override fun run() {
                // 访问 Activity 的资源
                toast("Hello")
            }
        }, 30000)
    }
}
```

**LeakCanary leak trace 关键节点**：
```
├─ com.example.LeakyActivity$1 instance
│    Leaking: YES (Anonymous class implementing java.lang.Runnable)
│    ↓ LeakyActivity$1.this$0
├─ com.example.LeakyActivity instance
│    Leaking: YES (Activity.onDestroy was called)
```
- 泄漏原点是 `LeakyActivity$1`（匿名 Runnable），`this$0` 是编译器生成的指向外部 Activity 的合成字段。
- 由于 `Handler` 持有 `Runnable`，`Runnable` 持有 `Activity`，而 `Handler` 的消息队列在主线程 Looper 中存活，导致 Activity 在 `onDestroy()` 后无法被回收。

**修复后代码**：
```kotlin
class SafeActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_safe)
        handler.postDelayed(SafeRunnable(this), 30000)
    }

    private fun showToast() {
        Toast.makeText(this, "Hello", Toast.LENGTH_SHORT).show()
    }

    private class SafeRunnable(activity: SafeActivity) : Runnable {
        private val activityRef = WeakReference(activity)

        override fun run() {
            activityRef.get()?.showToast()
        }
    }
}
```

#### 常见错误
- 只将 `Runnable` 改为 `static`，但仍在 `run()` 中直接引用外部 Activity 的静态方法，没有使用 `WeakReference`。
- 在 `onDestroy()` 中调用 `handler.removeCallbacksAndMessages(null)` 作为修复方案。虽然这也能防止泄漏，但题目明确要求练习 `static + WeakReference` 模式，这是更通用的防御性编程习惯。

---

### 练习 2：Fragment View 泄漏复现

#### 参考答案
**原始泄漏代码**：
```kotlin
class LeakyFragment : Fragment() {
    private var rootView: View? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        rootView = inflater.inflate(R.layout.fragment_leaky, container, false)
        return rootView
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // 故意不清理 rootView
        thread {
            Thread.sleep(5000)
            val width = rootView?.width
            Log.d("Leak", "width=$width")
        }
    }
}
```

**LeakCanary leak trace 关键字段**：
```
├─ com.example.LeakyFragment instance
│    Leaking: NO (Fragment is still in the back stack)
│    ↓ LeakyFragment.rootView
├─ android.widget.LinearLayout instance
│    Leaking: YES (View detached from window)
```
- 保留 View 层次结构的具体字段是 `LeakyFragment.rootView`。
- Fragment 本身没有泄漏（它可能被返回栈保留），但 View 在 `onDestroyView()` 后应该被释放。后台线程通过 `rootView` 引用持有了已分离的 View，导致整个 View 树和 Context 泄漏。

**修复后代码**：
```kotlin
class SafeFragment : Fragment() {
    private var rootView: View? = null

    override fun onCreateView(...): View? {
        rootView = inflater.inflate(R.layout.fragment_safe, container, false)
        return rootView
    }

    override fun onDestroyView() {
        super.onDestroyView()
        val capturedView = rootView
        rootView = null
        thread {
            Thread.sleep(5000)
            val width = capturedView?.width
            Log.d("Safe", "width=$width")
        }
    }
}
```
- 在 `onDestroyView()` 中将 `rootView` 置空。即使后台线程中仍有一个临时引用 `capturedView`，当线程执行完毕后，该引用自然释放。如果 Fragment 在 5 秒内被销毁，线程中的 `capturedView` 也不会阻止 GC，因为它只是一个局部变量，线程结束后即失效。

#### 常见错误
- 只在 `onDestroy()` 中清理 View，而不是 `onDestroyView()`。Fragment 的 `onDestroy()` 在 Fragment 真正销毁时才调用，此时 View 已经泄漏了很久。
- 将 `rootView` 改为 `WeakReference`，但 Kotlin 的 `by lazy` 或 `lateinit` 使用不当，导致引用在 `onDestroyView()` 后仍然被其他地方持有。

---

### 练习 3：LeakCanary Instrumentation 集成

#### 参考答案
**build.gradle 配置**：
```groovy
androidTestImplementation "com.squareup.leakcanary:leakcanary-android-instrumentation:2.12"
```

**测试代码**：
```kotlin
@RunWith(AndroidJUnit4::class)
class LeakTest {

    @get:Rule
    val activityRule = ActivityTestRule(LeakyActivity::class.java)

    @Test
    fun activityShouldNotLeak() {
        val activity = activityRule.activity
        activityRule.runOnUiThread { activity.finish() }
        LeakAssertions.assertNoLeaks()
    }
}
```

**故意引入泄漏并验证失败**：
```kotlin
class LeakyActivity : AppCompatActivity() {
    companion object {
        var leakyListener: View.OnClickListener? = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_leaky)
        leakyListener = View.OnClickListener { /* do something */ }
    }
}
```
- `leakyListener` 是静态字段，持有匿名内部类 `OnClickListener`，该内部类又通过 `this$0` 持有 `LeakyActivity`。
- 测试会失败，失败消息中包含 `LeakyActivity` 类名和 leak trace 摘要。

#### 常见错误
- 忘记在 `AndroidManifest.xml` 中声明测试用的 `Instrumentation` runner。
- 在 `assertNoLeaks()` 调用前没有等待 Activity 完全销毁（`ActivityTestRule` 的 `finish()` 是同步的，但销毁可能有延迟）。应确保在调用断言前给予足够时间，或使用 LeakCanary 的自动等待机制。

---

### 练习 4：LeakCanary 源码分析

#### 参考答案
1. **ObjectWatcher 的 retained 判断**：
   - `watch()` 创建一个 `KeyedWeakReference` 指向被观察对象，并将其注册到 `ReferenceQueue`。
   - 同时，该引用被存入 `watchedObjects` 映射中（key 为 UUID）。
   - 延迟一段时间后，检查 `ReferenceQueue`：如果该引用已入队，说明对象已被 GC，没有泄漏；如果未入队，但 `watchedObjects` 中仍有记录，说明存在强引用链，对象被 retained。

2. **HeapAnalyzer 的最短路径查找**：
   - 使用 **BFS（广度优先搜索）** 从所有 GC Roots 出发，遍历对象引用图。
   - 对于每个保留对象，BFS 找到的第一条到达路径就是最短的（因为 BFS 按层扩展）。
   - Shark 使用 dominator tree 优化遍历效率，避免重复访问已被支配的节点。

3. **泄漏状态标记与泄漏原点**：
   - `NOT_LEAKING`：已知该对象可以被 GC 回收（如已调用 `onDestroy()` 的 Activity）。
   - `LEAKING`：已知该对象持有对后续节点的强引用，且自身不应在此时存活（如匿名 Runnable 的合成字段 `this$0`）。
   - `UNKNOWN`：无法确定该对象是否泄漏（如第三方库中的对象）。
   - **泄漏原点**：最后一个 `NOT_LEAKING` 节点之后的第一个 `LEAKING` 节点。这是开发者最应该关注的修复点。

#### 常见错误
- 认为 `ObjectWatcher` 直接调用 `System.gc()` 来检测泄漏。实际上 LeakCanary 不强制 GC，它观察的是对象"是否可被回收"，而不是"是否已被回收"。
- 将 Shark 的遍历算法说成 DFS。虽然 DFS 也能找到路径，但 BFS 才能保证找到最短路径。

---

### 练习 5：AOSP 框架源码分析

#### 参考答案
1. **`mActivities` 的数据结构**：`final ArrayMap<IBinder, ActivityClientRecord> mActivities = new ArrayMap<>();`
   - Activity 创建时：`ActivityThread.handleLaunchActivity()` 将 `ActivityClientRecord` 放入 `mActivities`。
   - Activity 销毁时：`ActivityThread.handleDestroyActivity()` 从 `mActivities` 中移除对应的记录。

2. **已移除仍可能泄漏**：
   - 即使 Activity 已从 `mActivities` 中移除，如果外部服务（如 `LocationManager`）持有 Activity 内部定义的 `LocationListener`，该 Listener 通过 `this$0` 或 `LOCAL_VARIABLE` 引用 Activity。
   - 强引用链：`LocationManager`（系统服务，GC Root）→ `ArrayList<LocationListener>` → `MyActivity$1`（匿名 Listener）→ `this$0` → `MyActivity`。

3. **Shark 边类型**：
   - 如果 Listener 是 Activity 的匿名内部类，体现为 `INSTANCE_FIELD` 边（`this$0` 是 `LeakyActivity$1` 的实例字段）。
   - 如果 Listener 是方法内的局部变量且仍在某个线程的栈帧中，体现为 `LOCAL_VARIABLE` 边。

#### 常见错误
- 认为 `mActivities` 移除后 Activity 就一定不会泄漏。忽略了系统服务和第三方库可能持有 Activity 内部对象的强引用。
- 将 `INSTANCE_FIELD` 和 `STATIC_FIELD` 混淆。`this$0` 是实例字段，不是静态字段。

---

### 练习 6：防泄漏架构设计

#### 参考答案
1. **四个功能的防泄漏方案**：
   - **实时定位（LocationManager）**：使用 `LifecycleObserver`，在 `ON_PAUSE` 或 `ON_DESTROY` 时自动调用 `locationManager.removeUpdates(listener)`。Listener 定义为 static 内部类 + WeakReference。
   - **长连接消息接收（MessageService）**：Service 不直接持有 Activity 引用。Activity 通过 `ViewModel` + `LiveData` 观察消息，Service 将消息写入 Room 或发送 Broadcast，Activity 按需订阅。
   - **图片缓存（LruCache）**：缓存的 key 使用 URL 字符串，value 使用 `Bitmap`。绝不将 Activity Context 或 View 作为 key/value 放入缓存。缓存使用 `Application` Context 创建。
   - **全局事件总线（EventBus）**：Activity/Fragment 在 `onStart()` 中注册，在 `onStop()` 中注销。使用 `LifecycleObserver` 自动管理。事件订阅方法定义为 static 或确保不隐式持有外部类引用。

2. **匿名内部类（lambda）的安全条件**：
   - **安全**：lambda 不捕获外部类的引用（如只访问局部变量或静态成员），或捕获的是 `WeakReference`。
   - **泄漏**：lambda 隐式捕获 `this`（如调用外部类的实例方法、访问实例字段），且该 lambda 被长生命周期对象持有（如 Handler、线程池、RxJava Observable）。

3. **CI 检查方案**：
   - 在 `androidTest` 中集成 `leakcanary-android-instrumentation`。
   - 为每个关键 Activity/Fragment 编写 Espresso 测试：启动 → 执行典型操作 → finish/返回 → 调用 `LeakAssertions.assertNoLeaks()`。
   - 在 CI 流水线（如 GitHub Actions、Jenkins）中运行 `connectedAndroidTest`，如果泄漏测试失败则阻止 PR 合并。
   - 定期（如每周）在真机上运行 Monkey 测试，并收集 LeakCanary 的 HPROF 文件进行离线分析。

#### 常见错误
- 建议对 LocationManager 使用 `WeakReference` 包装 Listener 本身。如果框架层使用 WeakReference 持有 Listener，系统可能在回调触发前 GC 掉它，导致定位更新静默丢失。
- CI 方案过于理想化，没有考虑到真机测试的成本和稳定性。应建议先在模拟器上运行，再在关键机型上验证。

---

### 练习 7：LeakCanary 误报排查

#### 参考答案
1. **判断泄漏类型**：`InputMethodManager.mLastSrvView` 是一个已知的 AOSP 框架级泄漏。leak trace 的第一个节点是系统类字段，后续指向 `EditText`，说明这是系统 bug，不是应用代码可以直接修复的。

2. **LeakCanary 的排除机制**：
   - LeakCanary 内置了 `AndroidReferenceMatchers`，其中包含大量已知系统泄漏的排除规则。
   - 排除规则基于 **类名 + 字段名**（如 `android.view.inputmethod.InputMethodManager` 的 `mLastSrvView`），有些规则还会限定 **Android 版本范围**（因为某些系统泄漏在后续版本中已被修复）。
   - 如果匹配到排除规则，LeakCanary 会将该泄漏标记为 "Library Leak" 或完全抑制，不在通知中展示。

3. **开发者应采取的行动**：
   - **检查 LeakCanary 版本**：较新版本的 LeakCanary 通常包含更完整的排除列表。升级 LeakCanary 可能自动消除该误报。
   - **确认 Android 版本**：如果当前设备的 Android 版本较新，而 LeakCanary 仍然报告该系统泄漏，可能是排除规则的版本范围未覆盖到。可以向 LeakCanary 社区提交 PR 更新 `AndroidReferenceMatchers`。
   - **Workaround（可选）**：如果该泄漏在特定设备上频繁出现且影响严重，可以尝试在 `onDestroy()` 中通过反射清空 `InputMethodManager` 的 `mLastSrvView` 字段。但这是不推荐的 hack，应作为最后手段。
   - **不要简单忽略**：虽然这是系统泄漏，但应确认 leak trace 中没有同时存在的应用层泄漏。LeakCanary 的 "Library Leak" 标签会保留报告，开发者应定期审查。

#### 常见错误
- 看到系统类在 leak trace 顶部就立即认为是系统泄漏，没有进一步检查泄漏原点是否在自己的代码中。有时候系统类只是引用链的中间节点，真正的泄漏原点仍然是应用代码。
- 建议直接通过反射 hack 系统字段作为首选方案。反射绕过不仅脆弱，还可能在 Android 版本升级后失效或引发崩溃。

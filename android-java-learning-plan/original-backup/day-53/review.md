# 第五十三天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 源码理解 | 15% | 准确描述 GC Root 遍历、Dominator tree 的支配关系，以及 "Known library leak" 的判定逻辑。 |
| 泄漏修复 | 20% | 泄漏场景设计合理，修复方案彻底（非掩耳盗铃），代码对比清晰。 |
| 异常处理 | 20% | GlobalExceptionHandler 注册时机正确，本地落盘逻辑完整，保留系统 fallback。 |
| ANR 监控 | 15% | 检测机制可行，线程安全，堆栈记录完整；对 `Looper.setMessageLogging()` 的局限性分析到位。 |
| 优化报告 | 20% | 数据真实（截图/日志），问题定位准确，优先级排序合理，收益与成本可量化。 |
| 设计分析 | 10% | 网络错误分类清晰，层级职责明确，优雅降级方案具体可落地。 |

---

## 逐题讲解

### 练习 1：源码阅读题 — LeakCanary 的引用链分析

#### 参考答案
1. **GC Roots 定位与引用类型区分**：
   - LeakCanary 使用 `shark.HprofReader` 解析 hprof 文件，构建完整的对象引用图。
   - 在遍历引用链时，Shark 会检查引用类型：强引用（strong reference）是必须追踪的；软引用（SoftReference）、弱引用（WeakReference）、虚引用（PhantomReference）在 GC 时可能被回收，因此 LeakCanary 在分析时会跳过这些引用类型，避免误报。
   - GC Roots 包括：静态变量、线程栈中的局部变量、JNI 全局引用、系统类加载器等。

2. **Dominator Tree 的作用**：
   - Dominator Tree 是一种用于分析对象支配关系的树形结构。若节点 A 是到达节点 B 的必经路径（即删除 A 后 B 不可达），则称 A 支配 B。
   - 在泄漏分析中，Dominator Tree 帮助 LeakCanary 快速排除大量无关对象，聚焦从泄漏对象到 GC Root 的最短强引用路径。

3. **Known library leak 的处理**：
   - LeakCanary 内置了 `AndroidKnownReference.kt`，其中包含大量 SDK 和第三方库的已知泄漏路径（如 Android Framework 的 `TextLine`、某些版本的 `InputMethodManager`）。
   - 当泄漏路径匹配已知规则时，LeakCanary 将其标记为 "Known library leak"，不计入应用泄漏统计。
   - 开发者应确认该泄漏是否已被官方修复（如升级 SDK 版本），若无法升级，可在 LeakCanary 配置中忽略该规则，但应记录到技术债务中。

#### 常见错误提醒
- 认为 LeakCanary 会追踪弱引用链，实际上弱引用在分析时会被忽略。
- 忽略 "Known library leak"，误以为是应用代码问题而浪费时间排查。

---

### 练习 2：性能实战题 — 修复一个真实泄漏

#### 参考答案

**泄漏原因**：
- `FeedAdapter` 的构造参数中传入了一个匿名内部类 `OnItemClickListener`，该匿名内部类隐式持有外部 `Activity` 的强引用。
- `RecyclerView` 会缓存 `Adapter` 和 `ViewHolder`，如果 `Adapter` 未被释放，`Activity` 也无法被 GC 回收。
- 完整引用链：`GC Root -> RecyclerView -> Adapter -> 匿名内部类 -> Activity`。

**修复方案**：

```java
// 修复前（泄漏）
FeedAdapter adapter = new FeedAdapter(new FeedAdapter.OnItemClickListener() {
    @Override
    public void onItemClick(String itemId) {
        DetailActivity.start(MainActivity.this, itemId);
    }
});

// 修复后（安全）
public class MainActivity extends AppCompatActivity implements FeedAdapter.OnItemClickListener {
    @Override
    public void onItemClick(String itemId) {
        DetailActivity.start(this, itemId);
    }
}

FeedAdapter adapter = new FeedAdapter(this);
```

- 修复后，`Adapter` 持有的是 `OnItemClickListener` 接口引用。`Activity` 实现该接口，当 `Activity` 销毁时，只要 `RecyclerView` 不再被引用，`Adapter` 和 `Activity` 都能正常回收。

**完整泄漏链（含 Fragment）**：
`GC Root -> FragmentManager -> Fragment -> RecyclerView -> Adapter -> 匿名内部类 -> Activity`

#### 常见错误提醒
- 仅将匿名内部类改为 `static`，但仍通过方法参数持有 `View` 或 `Activity` 引用。
- 在 `Adapter` 中直接使用 `holder.itemView.getContext()` 并强转为 `Activity`，同样会泄漏。

---

### 练习 3：编码题 — 全局异常处理与崩溃上报

#### 参考答案骨架

```java
public class GlobalExceptionHandler implements Thread.UncaughtExceptionHandler {
    private final Thread.UncaughtExceptionHandler defaultHandler;
    private final Context appContext;

    public GlobalExceptionHandler(Context context) {
        this.appContext = context.getApplicationContext();
        this.defaultHandler = Thread.getDefaultUncaughtExceptionHandler();
    }

    @Override
    public void uncaughtException(@NonNull Thread t, @NonNull Throwable e) {
        try {
            File dir = new File(appContext.getFilesDir(), "crash");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, System.currentTimeMillis() + ".txt");
            try (PrintWriter pw = new PrintWriter(file)) {
                e.printStackTrace(pw);
                // 可在此追加最近 10 条日志
            }

            Intent intent = new Intent(appContext, ErrorBoundaryActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            appContext.startActivity(intent);
        } catch (Throwable ignored) {
        } finally {
            defaultHandler.uncaughtException(t, e);
        }
    }
}
```

**必须保留系统默认 Handler 的原因**：
- 系统默认 Handler 负责生成 tombstone 文件、弹出崩溃对话框、记录到系统日志（logcat）。
- 如果不调用默认 Handler，应用会静默退出，系统无法感知崩溃，用户也看不到任何提示，不利于问题排查。

#### 常见错误提醒
- `GlobalExceptionHandler` 中未调用系统默认 Handler，导致系统无法生成 tombstone。
- 在 `uncaughtException` 中执行耗时操作（如网络上传），可能因 ANR 被系统强制终止。

---

### 练习 4：编码题 — ANR 监控与主线程卡顿检测

#### 参考答案骨架

```java
public class AnrWatchDog extends Thread {
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile long lastTick = 0;
    private final long thresholdMs;

    public AnrWatchDog(long thresholdMs) {
        this.thresholdMs = thresholdMs;
    }

    @Override
    public void run() {
        while (!isInterrupted()) {
            lastTick = 0;
            mainHandler.post(() -> lastTick = System.currentTimeMillis());
            try {
                Thread.sleep(thresholdMs);
            } catch (InterruptedException e) {
                return;
            }
            long now = System.currentTimeMillis();
            if (lastTick == 0 || now - lastTick > thresholdMs) {
                dumpAllThreads();
            }
        }
    }

    private void dumpAllThreads() {
        Map<Thread, StackTraceElement[]> stacks = Thread.getAllStackTraces();
        File dir = new File("/data/data/" + packageName + "/files/anr/");
        // 将 stacks 写入文件...
    }
}
```

**`Looper.setMessageLogging()` 的局限性**：
1. 只能检测通过 `Handler`/`Looper` 分发的消息阻塞，无法检测同步阻塞（如 `Binder` 同步调用、native 方法死锁）。
2. 无法区分消息本身的执行时间和消息队列的等待时间，误报率较高。
3. 需要持续开启日志记录，对性能有一定影响。

#### 常见错误提醒
- ANR WatchDog 的检测阈值设置过短（如 500ms），导致大量误报。
- 未将 WatchDog 限制在 debug/beta 构建中，线上用户因频繁 dump 堆栈而影响性能。

---

### 练习 5：综合优化报告

#### 参考答案骨架

**1. 内存曲线分析**：
- 使用 Android Profiler 的 Memory 视图，滑动 Feed 列表时观察到锯齿状内存曲线，每次 GC 后内存下降约 15-20MB。
- 结论：存在明显的内存抖动（Memory Churn），主要原因可能是 Glide 加载的图片尺寸过大，或 `onBindViewHolder` 中频繁创建临时对象。

**2. Systrace 冷启动分析**：
- `Application.onCreate()` 耗时 1.2s（主线程阻塞点）。
- `MainActivity.onCreate()` 耗时 0.8s（主线程阻塞点）。
- 首帧 `draw()` 延迟 0.3s（布局 inflate 和首次网络请求回调阻塞）。

**3. Layout Inspector 详情页分析**：
- 详情页根布局为 `RelativeLayout`，内部嵌套 3 层 `LinearLayout`，总层级深度为 5。
- 建议：替换为 `ConstraintLayout`，可将层级压缩到 2 层，预计 measure 时间减少 30%。

**4. 优先级优化项**：

| 优先级 | 优化项 | 预计收益 | 实施成本 |
|--------|--------|----------|----------|
| P0 | 将 Application.onCreate() 中非关键初始化移到后台线程 | 启动时间 -0.8s | 低 |
| P0 | Glide 图片加载限制尺寸为显示尺寸的 1.5 倍 | 内存抖动 -50% | 低 |
| P1 | 详情页布局扁平化为 ConstraintLayout | 渲染时间 -30% | 中 |

#### 常见错误提醒
- 优化报告只有定性描述，没有 Profiler/Systrace 截图或具体耗时数字。
- 优先级排序不合理，将高收益高成本的项排在前面，导致落地困难。

---

### 练习 6：场景思考题 — 启动优化中的 Splash 策略

#### 参考答案
1. **根本误区**：
   - Splash 页只是用户感知的启动阶段，将初始化逻辑移到 SplashActivity 中并没有减少总启动时间，只是将阻塞点从 Application 转移到了 SplashActivity。
   - 如果这些初始化仍在主线程执行，首帧渲染时间（TotalTime）不会改善，反而因为 Splash 页展示时间变长，用户体验更差。

2. **正确的启动优化原则**：
   - **非关键初始化全部延迟或异步**：只有影响首屏渲染的初始化才需要在主线程同步完成。
   - **利用 IdleHandler 填充空闲时间**：在主线程消息队列空闲时执行低优先级任务。
   - **预加载与懒加载结合**：对于 Feed 数据，可以在 Splash 页展示期间后台发起请求；对于埋点 SDK，可以延迟到首个页面可见后再初始化。

3. **同步登录态的处理**：
   - 如果读取用户登录态确实很快（如从 MMKV/DataStore 读取，耗时 < 10ms），可以保留在主线程同步读取。
   - 如果读取较慢（如从加密 SharedPreferences 或数据库读取），应在后台线程异步读取，首屏以"未登录"状态渲染，读取完成后再刷新 UI（如显示头像）。

#### 常见错误提醒
- 认为将初始化逻辑移到 Splash 页就是启动优化，忽略了总耗时的本质。
- 在 Splash 页中执行网络请求或大量数据库操作，导致 Splash 页长时间白屏。

---

### 练习 7：设计分析题 — 网络错误分类与统一处理

#### 参考答案

**错误类型定义**：
1. `NetworkError`：无网络连接（`UnknownHostException`、`ConnectException`）
2. `TimeoutError`：请求超时（`SocketTimeoutException`）
3. `ServerError`：服务器 5xx 错误
4. `ClientError`：客户端 4xx 错误
5. `ParseError`：JSON/XML 解析失败
6. `BusinessError`：HTTP 200 但业务码非 0

**层级职责**：
- **RemoteDataSource（Retrofit/CallAdapter）**：捕获原始异常（IOException、HttpException、JsonSyntaxException），转换为上述 6 种错误类型。
- **Repository**：合并远程和本地错误，将数据库异常转换为 `DatabaseError`；决定错误时的降级策略（如返回本地缓存）。
- **UseCase**：处理业务规则错误（如参数校验），转换为 `BusinessError`。
- **ViewModel**：将错误映射为 `UiState.Error`，通过 LiveData 通知 UI。
- **UI**：根据错误类型展示不同提示：
  - `NetworkError`：展示离线 banner + 本地缓存数据。
  - `TimeoutError`：Toast "网络不稳定，请稍后重试"。
  - `ServerError`：展示错误页，提供重试按钮。
- **全局上报**：Fatal 错误上报 Crashlytics，非 Fatal 错误上报到自定义日志平台。

**弱网环境下 Feed 列表的优雅降级**：
- UI 层不展示全屏错误页，而是继续展示本地缓存的 Feed 列表。
- 在列表顶部展示一个轻量的离线提示 banner（如 "网络连接失败，已展示缓存内容"）。
- 提供下拉刷新功能，用户手动刷新时再尝试网络请求。
- 若本地也没有缓存，则展示空状态页，附带 "点击重试" 按钮。

#### 常见错误提醒
- 所有错误都在 UI 层统一弹 Toast，没有根据错误类型做差异化处理。
- 弱网环境下直接展示全屏错误页，浪费了本地缓存的价值。

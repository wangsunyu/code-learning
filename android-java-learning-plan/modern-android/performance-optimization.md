# 性能优化专题

> Android 应用性能决定用户体验。本专题涵盖内存、布局、启动、电量四个核心维度。

---

## 前置知识

- 完成 Week 4（自定义 View）和 Week 5（Bitmap 内存管理）。
- 理解 Activity 生命周期、Handler、线程基础。

---

## 1. 内存优化

### 1.1 内存泄漏检测

内存泄漏 = 不再使用的对象仍然被引用，导致 GC 无法回收。

**常见泄漏场景**：

| 场景 | 原因 | 解决 |
|------|------|------|
| 静态变量持有 Activity | 静态生命周期 > Activity | 使用 WeakReference |
| Handler 未移除回调 | Message 持有 Handler，Handler 持有 Activity | `removeCallbacksAndMessages(null)` |
| 匿名内部类持有外部类 | 内部类隐式持有外部类引用 | 使用静态内部类 + WeakReference |
| 未注销广播/监听器 | 系统仍持有引用 | 在 `onDestroy()` 中注销 |
| 资源未关闭 | Cursor、Stream 未 close | try-with-resources |

**检测工具**：
- **Android Studio Profiler**：实时查看内存分配
- **LeakCanary**：自动检测内存泄漏并弹出通知

```groovy
dependencies {
    debugImplementation 'com.squareup.leakcanary:leakcanary-android:2.12'
}
```

### 1.2 Bitmap 内存优化

已在 Day 33 详细讲解，核心要点：
- 用 `inSampleSize` 压缩大图
- 用 `inBitmap` 复用内存
- 列表中不要直接加载原图

### 1.3 大对象优化

- **对象池**：频繁创建/销毁的对象（如 Paint、Rect）用对象池复用
- **避免 autoboxing**：`Integer` 比 `int` 占用更多内存，集合中注意使用基本类型包装类的开销

---

## 2. 布局优化

### 2.1 减少布局层级

布局层级越深，测量和绘制时间越长。

| 优化前 | 优化后 |
|--------|--------|
| 多层 LinearLayout 嵌套 | 单层 ConstraintLayout |
| `wrap_content` 嵌套 | 固定尺寸或 `match_parent` |

**检测工具**：Android Studio → Layout Inspector 查看层级树。

### 2.2 避免过度绘制（Overdraw）

同一个像素被绘制多次就是过度绘制。

**检测**：开发者选项 → 调试 GPU 过度绘制 → 显示过度绘制区域。

**优化**：
- 去掉不必要的背景色
- 使用 `clipRect` 减少绘制区域
- 自定义 View 时用 `canvas.quickReject()` 跳过不可见区域

### 2.3 ViewStub 延迟加载

不常用的布局用 `ViewStub` 延迟 inflate：

```xml
<ViewStub
    android:id="@+id/stub_import"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout="@layout/layout_import" />
```

```java
ViewStub stub = findViewById(R.id.stub_import);
View inflated = stub.inflate();  // 需要时才加载
```

---

## 3. 启动速度优化

### 3.1 冷启动 vs 热启动

| 类型 | 定义 | 优化重点 |
|------|------|----------|
| 冷启动 | 应用进程未存在，从零启动 | 减少 Application/Activity 初始化工作 |
| 热启动 | 进程仍在，只是 Activity 被回收 | 减少 `onCreate()` 工作量 |

### 3.2 Application 初始化优化

```java
public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();

        // BAD：在主线程做太多初始化
        initDatabase();      // 耗时
        initNetworkConfig(); // 耗时
        initPushSDK();       // 非常耗时

        // GOOD：延迟到真正需要时再初始化
        // 或者放到子线程
    }
}
```

### 3.3 启动白屏优化

给 `Window` 设置背景图，替代默认白屏：

```xml
<style name="LaunchTheme" parent="Theme.AppCompat.Light.NoActionBar">
    <item name="android:windowBackground">@drawable/splash_background</item>
</style>
```

---

## 4. 电量优化

### 4.1 减少唤醒次数

每次唤醒 CPU 都有固定开销。将分散的网络请求合并：

```java
// BAD：每个操作都单独请求
fetchA();
fetchB();
fetchC();

// GOOD：合并为一次请求
fetchAll();
```

### 4.2 使用 WorkManager 替代后台 Service

WorkManager 会智能选择执行时机（如充电时、WiFi 下），比常驻 Service 更省电。

已在 Day 47 详细讲解。

### 4.3 定位优化

| 优先级 | 精度 | 电量消耗 |
|--------|------|----------|
| `PRIORITY_HIGH_ACCURACY` | GPS，最高精度 | 最高 |
| `PRIORITY_BALANCED_POWER_ACCURACY` | 网络+GPS，约 40 米 | 中等 |
| `PRIORITY_LOW_POWER` | 仅网络，约 1 公里 | 低 |
| `PRIORITY_NO_POWER` | 被动接收其他应用的定位 | 几乎不耗电 |

---

## 5. Systrace 与 Profiler

### 5.1 CPU Profiler

Android Studio → Profiler → CPU → 录制 → 分析耗时方法。

### 5.2 Memory Profiler

查看内存分配情况，找到内存抖动（频繁 GC）的原因。

### 5.3 Network Profiler

查看网络请求的时机和大小，发现冗余请求。

---

## 6. 常见坑点

1. **在 `onDraw()` 中创建对象**：会导致大量 GC，引起卡顿。
2. **主线程 IO 操作**：文件读写、数据库查询、网络请求都必须在子线程。
3. **ListView 未使用 ViewHolder**：虽然课程中都用 RecyclerView，但维护旧代码时可能遇到。
4. **WebView 内存泄漏**：WebView 持有 Activity 引用，需要在独立进程中使用或正确销毁。

---

## 练习建议

1. 在 Day 35 的笔记 App 中集成 LeakCanary，检查是否有内存泄漏。
2. 用 Android Studio Profiler 分析 Day 42 新闻 App 的启动时间，找出耗时操作。
3. 优化 Day 28 统计页面的布局层级，将嵌套 LinearLayout 改为 ConstraintLayout。

# Day 39：主线程限制与线程切换

## 学习目标

1. 理解 Android 主线程限制的原因。
2. 掌握 Handler、Looper、runOnUiThread 的基本用法。
3. 能在子线程执行耗时操作后正确更新 UI。

## 前置知识

- Day 36 ~ Day 38 的内容。

---

## 1. Android 主线程限制

Android 有一个核心规则：**不要在主线程（UI 线程）中执行耗时操作**。

### 为什么？

- 主线程负责处理用户输入、绘制界面、响应回调。
- 如果主线程被阻塞超过 5 秒，系统会弹出 ANR（Application Not Responding）对话框。
- 网络请求、文件读写、数据库查询都是耗时操作。

### 主线程能做什么

- 更新 UI（setText、setVisibility 等）
- 处理轻量级计算
- 响应用户点击事件

### 主线程不能做什么

- 网络请求
- 文件读写
- 大量数据库操作
- 复杂计算

---

## 2. runOnUiThread

最简单的方式将操作切换到主线程：

```java
// 在子线程中
new Thread(() -> {
    final String result = doNetworkRequest();

    // 切换到主线程更新 UI
    runOnUiThread(() -> {
        textView.setText(result);
    });
}).start();
```

---

## 3. Handler 和 Looper

### 3.1 基本用法

```java
// 创建 Handler，绑定到主线程的 Looper
Handler mainHandler = new Handler(Looper.getMainLooper());

// 在子线程中发送消息到主线程
new Thread(() -> {
    final String result = doNetworkRequest();
    mainHandler.post(() -> {
        textView.setText(result);
    });
}).start();
```

### 3.2 延迟执行

```java
mainHandler.postDelayed(() -> {
    textView.setText("2 秒后更新");
}, 2000);
```

### 3.3 子线程创建 Handler

```java
new Thread(() -> {
    Looper.prepare();  // 创建 Looper
    Handler handler = new Handler(Looper.myLooper());
    // ...
    Looper.loop();  // 开始消息循环
}).start();
```

---

## 4. ExecutorService + Handler（推荐方案）

`AsyncTask` 已在 API 30 废弃，现代 Android 开发推荐使用 `ExecutorService` 执行后台任务，再通过 `Handler` 或 `runOnUiThread` 切换回主线程更新 UI。

### 4.1 基本用法

```java
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ExecutorActivity extends AppCompatActivity {

    private TextView tvResult;
    // 创建单线程池（适合串行后台任务）
    private ExecutorService executor = Executors.newSingleThreadExecutor();
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_executor);

        tvResult = findViewById(R.id.tv_result);
        Button btnLoad = findViewById(R.id.btn_load);

        btnLoad.setOnClickListener(v -> loadData());
    }

    private void loadData() {
        tvResult.setText("加载中...");

        // 在后台线程执行耗时操作
        executor.execute(() -> {
            String result = fetchFromNetwork();

            // 通过 Handler 切回主线程更新 UI
            mainHandler.post(() -> {
                tvResult.setText(result);
            });
        });
    }

    private String fetchFromNetwork() {
        try {
            Thread.sleep(2000);  // 模拟网络请求
            return "数据加载完成！";
        } catch (InterruptedException e) {
            return "加载失败";
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 关闭线程池，防止内存泄漏
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }
    }
}
```

### 4.2 多线程并行任务（FixedThreadPool）

```java
// 创建包含 4 个线程的线程池
private ExecutorService executor = Executors.newFixedThreadPool(4);

// 提交多个并行下载任务
for (String url : imageUrls) {
    executor.execute(() -> downloadImage(url));
}
```

### 4.3 带返回值的任务（Callable + Future）

```java
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutionException;

private void loadDataWithResult() {
    tvResult.setText("加载中...");

    Future<String> future = executor.submit(new Callable<String>() {
        @Override
        public String call() throws Exception {
            return fetchFromNetwork();  // 后台执行
        }
    });

    // 等待结果并切回主线程（仅作示例，实际不建议在 UI 线程阻塞等待）
    executor.execute(() -> {
        try {
            final String result = future.get();  // 阻塞等待结果
            mainHandler.post(() -> tvResult.setText(result));
        } catch (ExecutionException | InterruptedException e) {
            mainHandler.post(() -> tvResult.setText("加载失败: " + e.getMessage()));
        }
    });
}
```

---

## 5. 完整示例：网络请求后更新 UI

文件路径：`examples/ThreadSwitchDemo/`（完整 Android 项目）

```java
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NetworkActivity extends AppCompatActivity {

    private TextView tvResult;
    private ExecutorService executor = Executors.newSingleThreadExecutor();
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_network);

        tvResult = findViewById(R.id.tv_result);
        Button btnLoad = findViewById(R.id.btn_load);

        btnLoad.setOnClickListener(v -> loadData());
    }

    private void loadData() {
        tvResult.setText("加载中...");

        executor.execute(() -> {
            // 子线程执行网络请求
            String result = fetchFromNetwork();

            // 方式 1：runOnUiThread
            runOnUiThread(() -> tvResult.setText(result));

            // 方式 2：Handler
            // mainHandler.post(() -> tvResult.setText(result));
        });
    }

    private String fetchFromNetwork() {
        try {
            Thread.sleep(2000);  // 模拟网络请求
            return "数据加载完成！";
        } catch (InterruptedException e) {
            return "加载失败";
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }
    }
}
```

---

## 6. 常见坑点

1. **在子线程直接更新 UI**：会抛出 `CalledFromWrongThreadException`。
2. **Handler 内存泄漏**：如果 Handler 是内部类，会持有外部 Activity 引用。应使用 static Handler + WeakReference，或在 `onDestroy()` 中移除回调。
3. **runOnUiThread 在 Activity 已销毁后执行**：可能导致空指针或内存泄漏，应判断 Activity 是否存活。
4. **ExecutorService 未正确关闭**：Activity 退出后线程池继续运行会导致内存泄漏，务必在 `onDestroy()` 中调用 `shutdownNow()`。
5. **频繁创建线程**：大量短生命周期的线程会导致性能问题，应复用线程池。

---

## 7. 今日作业

见 `exercises.md`。

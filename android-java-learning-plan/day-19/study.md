# Day 19：Service、BroadcastReceiver、ContentProvider

> 本日内容量较大，建议拆分为 **3 天**学习：
> - **第 1 天（Day 19-A）**：Service 深度掌握
> - **第 2 天（Day 19-B）**：BroadcastReceiver 全面理解
> - **第 3 天（Day 19-C）**：ContentProvider 与跨应用数据共享
>
> 每天对应不同的练习，完成当天学习后做对应练习即可。

---

## 前置知识

- Day 15 ~ Day 18 的内容（Activity、生命周期、基础布局、UI 控件）。

---

---

# Day 19-A：Service 深度掌握

## 今日学习目标

1. 理解 Service 的本质和使用场景，能区分 Service 与后台线程。
2. 掌握 `startService()` 和 `bindService()` 两种启动方式的区别与用法。
3. 了解前台 Service 和普通 Service 的差异，能写出带通知的前台 Service。

---

## 1. 什么是 Service

Service 是 Android 四大组件之一，用于在**后台执行长时间运行的操作**，不提供用户界面。

### 1.1 类比理解

| 平台 | 对应概念 | 说明 |
|------|----------|------|
| Android | Service | 后台运行，无 UI，受系统管理 |
| iOS | 后台任务 / Background Modes | 音乐播放、定位等有特定后台模式 |
| 前端 Web | Web Worker | 在后台线程执行脚本，不阻塞主线程 |

### 1.2 为什么要用 Service？

**误区**："Service 就是在后台跑的东西，所以耗时操作都放 Service"。

**正解**：Service 默认运行在**主线程**（UI 线程）。它最大的价值是**生命周期受系统管理**，即使启动它的 Activity 被销毁，Service 仍可继续运行。

Service 适合的场景：
- 音乐播放（即使退出 App，音乐继续）
- 文件下载（即使切换应用，下载继续）
- 定位追踪（后台持续获取位置）

**不适合的场景**：一次性耗时操作（如计算、图片处理）→ 用线程池或协程更合适。

---

## 2. Service 的两种形态

Android 的 Service 有两种使用方式，**不要混淆**：

| 方式 | 启动方法 | 特点 | 适用场景 |
|------|----------|------|----------|
| **启动态** | `startService()` | Service 独立运行，即使启动者销毁也继续 | 音乐播放、下载 |
| **绑定态** | `bindService()` | 启动者与 Service 建立连接，可双向通信 | 需要获取 Service 状态、调用 Service 方法 |

两种方式可以**同时使用**：先 `startService()` 启动，再 `bindService()` 绑定。

---

## 3. 启动态 Service（startService）

### 3.1 创建 Service

```java
package com.example.servicedemo;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

public class MusicService extends Service {

    private static final String TAG = "MusicService";

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "onCreate: Service 被创建");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "onStartCommand: 收到启动请求，startId=" + startId);

        String action = intent.getStringExtra("action");
        if ("play".equals(action)) {
            playMusic();
        } else if ("stop".equals(action)) {
            stopMusic();
        }

        // 返回值决定 Service 被杀死后是否重启
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy: Service 被销毁");
    }

    @Override
    public IBinder onBind(Intent intent) {
        // 启动态 Service 不需要绑定，返回 null
        return null;
    }

    private void playMusic() {
        Log.d(TAG, "开始播放音乐");
    }

    private void stopMusic() {
        Log.d(TAG, "停止播放音乐");
    }
}
```

### 3.2 启动和停止

```java
// 启动 Service
Intent intent = new Intent(this, MusicService.class);
intent.putExtra("action", "play");
startService(intent);

// 停止 Service（从外部停止）
stopService(new Intent(this, MusicService.class));

// 或在 Service 内部自行停止
stopSelf();
```

### 3.3 onStartCommand 返回值详解

| 返回值 | 含义 | 使用场景 |
|--------|------|----------|
| `START_STICKY` | 被杀死后自动重启，但 Intent 为 null | 音乐播放、需要持续运行的服务 |
| `START_NOT_STICKY` | 被杀死后不重启 | 一次性任务，不强制恢复 |
| `START_REDELIVER_INTENT` | 被杀死后自动重启，且重新传递 Intent | 下载任务，需要恢复之前的状态 |

---

## 4. 绑定态 Service（bindService）

绑定态 Service 的核心目的是**与组件（Activity/Fragment）建立双向通信**。

### 4.1 为什么要绑定？

`startService()` 启动后，Activity 和 Service 之间无法直接通信：
- Activity 无法调用 Service 的方法
- Activity 无法获取 Service 的状态

`bindService()` 解决了这个问题。

### 4.2 创建支持绑定的 Service

```java
package com.example.servicedemo;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;

public class DownloadService extends Service {

    private static final String TAG = "DownloadService";
    private int progress = 0;
    private boolean isDownloading = false;

    // Binder 是 Service 与 Activity 通信的桥梁
    private final IBinder binder = new LocalBinder();

    public class LocalBinder extends Binder {
        public DownloadService getService() {
            return DownloadService.this;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        Log.d(TAG, "onBind: 有组件绑定了 Service");
        return binder;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        Log.d(TAG, "onUnbind: 组件解绑");
        return super.onUnbind(intent);
    }

    // Activity 可以通过 Binder 调用的公开方法
    public void startDownload() {
        if (isDownloading) return;
        isDownloading = true;

        // 模拟下载：耗时操作必须在子线程执行
        new Thread(() -> {
            while (progress < 100 && isDownloading) {
                try {
                    Thread.sleep(200);
                    progress += 5;
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
            isDownloading = false;
        }).start();
    }

    public void cancelDownload() {
        isDownloading = false;
    }

    public int getProgress() {
        return progress;
    }

    public boolean isDownloading() {
        return isDownloading;
    }
}
```

### 4.3 Activity 中绑定与通信

```java
package com.example.servicedemo;

import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class DownloadActivity extends AppCompatActivity {

    private DownloadService downloadService;
    private boolean isBound = false;

    private ProgressBar progressBar;
    private TextView tvProgress;
    private Button btnStart, btnCancel;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable progressRunnable;

    // ServiceConnection 是绑定回调
    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            DownloadService.LocalBinder binder = (DownloadService.LocalBinder) service;
            downloadService = binder.getService();
            isBound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_download);

        progressBar = findViewById(R.id.progressBar);
        tvProgress = findViewById(R.id.tvProgress);
        btnStart = findViewById(R.id.btnStart);
        btnCancel = findViewById(R.id.btnCancel);

        // 绑定 Service
        Intent intent = new Intent(this, DownloadService.class);
        bindService(intent, connection, BIND_AUTO_CREATE);

        btnStart.setOnClickListener(v -> {
            if (isBound) {
                downloadService.startDownload();
                startProgressUpdate();
            }
        });

        btnCancel.setOnClickListener(v -> {
            if (isBound) {
                downloadService.cancelDownload();
            }
        });
    }

    private void startProgressUpdate() {
        progressRunnable = new Runnable() {
            @Override
            public void run() {
                if (isBound && downloadService.isDownloading()) {
                    int progress = downloadService.getProgress();
                    progressBar.setProgress(progress);
                    tvProgress.setText(progress + "%");
                    handler.postDelayed(this, 200);
                }
            }
        };
        handler.post(progressRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(progressRunnable);
        if (isBound) {
            unbindService(connection);
            isBound = false;
        }
    }
}
```

### 4.4 startService vs bindService 对比

| 特性 | startService | bindService |
|------|-------------|-------------|
| Service 生命周期 | 独立于启动者 | 与最后一个绑定者关联 |
| 启动者销毁后 | Service 继续运行 | 所有绑定者解绑后 Service 销毁 |
| 双向通信 | 不支持（只能用广播等间接方式） | 支持（通过 Binder） |
| 典型场景 | 音乐播放、后台任务 | 需要获取 Service 状态的任务 |

---

## 5. 前台 Service

前台 Service 会显示一个**持久通知**，优先级更高，系统不会轻易杀死。

Android 9+（API 28）对前台 Service 有严格限制，Android 10+ 需要 `FOREGROUND_SERVICE` 权限。

```java
@Override
public int onStartCommand(Intent intent, int flags, int startId) {
    // 创建通知渠道（Android 8+ 要求）
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        NotificationChannel channel = new NotificationChannel(
            "music_channel", "音乐播放", NotificationManager.IMPORTANCE_LOW
        );
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);
    }

    Notification notification = new NotificationCompat.Builder(this, "music_channel")
        .setContentTitle("正在播放音乐")
        .setContentText("歌曲名")
        .setSmallIcon(R.drawable.ic_music)
        .setOngoing(true)  // 用户无法滑动删除
        .build();

    // 将 Service 提升为前台服务（必须在 5 秒内调用）
    startForeground(1, notification);

    return START_STICKY;
}
```

**AndroidManifest.xml 中必须声明权限：**

```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />

<application ...>
    <service android:name=".MusicService"
        android:foregroundServiceType="mediaPlayback" />
</application>
```

---

## 6. Service 生命周期总览

```
onCreate()  →  onStartCommand()  →  onBind()  →  onUnbind()  →  onDestroy()
    ↑                ↑                ↑             ↑              ↑
  首次创建      startService()   bindService()  unbind()    stopService() /
                                                      所有绑定者解绑 + stopSelf
```

**注意**：
- `onCreate()` 只会在 Service 首次创建时调用一次
- `onStartCommand()` 每次 `startService()` 都会调用
- 如果同时启动了 startService 和 bindService，必须同时满足以下条件才会销毁：
  1. 调用了 `stopService()` 或 `stopSelf()`
  2. 所有绑定者都已解绑

---

## 7. Service 常见坑点（Day 19-A）

1. **Service 默认在主线程运行**：耗时操作必须创建子线程。
2. **忘记在 Manifest 中注册 Service**：和 Activity 一样需要 `<service>` 声明。
3. **绑定后忘记解绑**：`bindService()` 后必须在适当时机调用 `unbindService()`，否则内存泄漏。
4. **Android 8+ 后台启动限制**：后台应用不能直接 `startService()`，需要用 `startForegroundService()`。

---

---

# Day 19-B：BroadcastReceiver 全面理解

## 今日学习目标

1. 理解广播机制的设计思想，能区分系统广播和自定义广播。
2. 掌握动态注册和静态注册的区别，了解 Android 8+ 的广播限制。
3. 能发送和接收自定义广播，处理有序广播。

---

## 1. 什么是 BroadcastReceiver

BroadcastReceiver 用于**接收系统或应用发出的广播消息**。

### 1.1 类比理解

| 平台 | 对应概念 | 说明 |
|------|----------|------|
| Android | BroadcastReceiver | 订阅系统/应用事件，被动接收通知 |
| iOS | NotificationCenter | `addObserver` 监听全局通知 |
| 前端 Web | EventEmitter / 自定义事件 | `document.addEventListener` 监听事件 |

### 1.2 典型使用场景

- 监听设备启动完成（`BOOT_COMPLETED`）
- 监听网络状态变化（`CONNECTIVITY_CHANGE`）
- 监听电量变化（`BATTERY_CHANGED`）
- 应用内部组件间通信（自定义广播）

---

## 2. 注册广播接收器的两种方式

### 2.1 动态注册（代码中注册，推荐）

**特点**：生命周期与注册者绑定，Activity/Fragment 销毁时自动失效。

```java
public class NetworkActivity extends AppCompatActivity {

    private NetworkReceiver networkReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_network);

        networkReceiver = new NetworkReceiver();

        // 动态注册：指定感兴趣的 Action
        IntentFilter filter = new IntentFilter();
        filter.addAction(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(networkReceiver, filter);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 必须取消注册，否则内存泄漏
        unregisterReceiver(networkReceiver);
    }
}
```

### 2.2 静态注册（Manifest 中注册）

**特点**：应用未运行也能接收广播（但 Android 8+ 已限制大部分隐式广播）。

```xml
<receiver android:name=".BootReceiver"
    android:enabled="true"
    android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.BOOT_COMPLETED" />
    </intent-filter>
</receiver>
```

```java
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            // 设备启动完成，可以初始化一些操作
        }
    }
}
```

### 2.3 两种注册方式对比

| 特性 | 动态注册 | 静态注册 |
|------|----------|----------|
| 注册位置 | Java 代码中 | AndroidManifest.xml |
| 生命周期 | 与 Activity/Service 绑定 | 与应用生命周期绑定 |
| 内存泄漏风险 | 忘记 unregister | 无（但应用未运行也持有引用） |
| Android 8+ 限制 | 不受限 | 大部分隐式广播受限 |
| 适用场景 | UI 相关广播（网络、电量显示） | 系统级事件（开机、时区变化） |

---

## 3. Android 8+ 的广播限制

Android 8.0（API 26）开始，系统对**隐式广播**做了严格限制：

- **隐式广播**：不针对特定应用的广播（如 `CONNECTIVITY_CHANGE`、`ACTION_POWER_CONNECTED`）
- **限制**：静态注册（Manifest）的接收器无法接收大部分隐式广播
- **例外**：系统级广播仍可静态注册，如 `BOOT_COMPLETED`、`PACKAGE_REPLACED`

**对开发者的影响**：
- 监听网络变化、电量变化 → 必须**动态注册**
- 应用内部通信 → 用**显式广播**（指定包名）或 **LocalBroadcastManager**

---

## 4. 发送自定义广播

### 4.1 普通广播（异步，所有接收者同时收到）

```java
// 发送普通广播
Intent intent = new Intent("com.example.ACTION_CUSTOM_EVENT");
intent.putExtra("data", "这是广播携带的数据");
sendBroadcast(intent);
```

### 4.2 有序广播（同步，按优先级依次传递）

有序广播允许接收者**拦截**或**修改**广播内容：

```java
// 发送有序广播
Intent intent = new Intent("com.example.ACTION_ORDERED_EVENT");
sendOrderedBroadcast(intent, null);  // 第二个参数是权限字符串
```

接收者设置优先级（数值越大越优先）：

```xml
<receiver android:name=".HighPriorityReceiver">
    <intent-filter android:priority="100">
        <action android:name="com.example.ACTION_ORDERED_EVENT" />
    </intent-filter>
</receiver>
```

```java
public class HighPriorityReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // 获取结果
        int resultCode = getResultCode();
        String resultData = getResultData();

        // 修改广播数据，传递给下一个接收者
        setResultData("修改后的数据");

        // 拦截广播，不再传递给低优先级接收者
        abortBroadcast();
    }
}
```

### 4.3 本地广播（应用内通信，更安全）

本地广播只在应用内部传播，效率更高且更安全：

```java
// 发送本地广播
LocalBroadcastManager.getInstance(this).sendBroadcast(
    new Intent("com.example.LOCAL_EVENT")
);

// 接收本地广播
LocalBroadcastManager.getInstance(this).registerReceiver(
    receiver, new IntentFilter("com.example.LOCAL_EVENT")
);
```

---

## 5. 完整示例：网络状态监听

```java
package com.example.broadcastdemo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.widget.Toast;

public class NetworkReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ConnectivityManager.CONNECTIVITY_ACTION.equals(intent.getAction())) {
            boolean isConnected = isNetworkConnected(context);

            if (isConnected) {
                Toast.makeText(context, "网络已连接", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(context, "网络已断开", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private boolean isNetworkConnected(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // API 23+ 的新 API
            if (cm.getActiveNetwork() != null) {
                NetworkCapabilities capabilities = cm.getNetworkCapabilities(cm.getActiveNetwork());
                return capabilities != null &&
                    (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                     capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
            }
            return false;
        } else {
            // 兼容旧版本
            NetworkInfo info = cm.getActiveNetworkInfo();
            return info != null && info.isConnected();
        }
    }
}
```

---

## 6. BroadcastReceiver 常见坑点（Day 19-B）

1. **onReceive 中做耗时操作**：必须在 10 秒内完成，否则 ANR。耗时操作应交给 Service 处理。
2. **动态注册后忘记 unregister**：Activity 销毁前必须取消注册，否则内存泄漏。
3. **Android 8+ 隐式广播限制**：不要在 Manifest 中注册 `CONNECTIVITY_CHANGE` 等隐式广播。
4. **广播效率问题**：不需要全局传播的消息，用 `LocalBroadcastManager` 而非全局广播。

---

---

# Day 19-C：ContentProvider 与跨应用数据共享

## 今日学习目标

1. 理解 ContentProvider 的设计目的和 URI 寻址方式。
2. 掌握 ContentResolver 的 CRUD 操作。
3. 了解自定义 ContentProvider 的基本步骤。

---

## 1. 什么是 ContentProvider

ContentProvider 是 Android 四大组件之一，用于**在不同应用之间共享数据**。

### 1.1 类比理解

| 平台 | 对应概念 | 说明 |
|------|----------|------|
| Android | ContentProvider | 封装数据访问接口，通过 URI 暴露数据 |
| iOS | App Groups / Share Extension | 应用间共享容器或文件 |
| 前端 Web | REST API / CORS | 通过标准接口暴露数据资源 |

### 1.2 为什么需要 ContentProvider？

Android 中每个应用运行在独立的进程中，**无法直接访问其他应用的文件或数据库**。ContentProvider 提供了标准化的跨进程数据访问方案。

系统内置的 ContentProvider：
- 联系人：`ContactsContract`
- 媒体库：`MediaStore`
- 通话记录：`CallLog`

---

## 2. URI（统一资源标识符）

ContentProvider 通过 URI 标识数据，格式如下：

```
content://com.example.provider/users/123
\____/ \___________________/ \____/ \_/
 协议        authority         路径    ID
```

- **content://**：固定协议头
- **authority**：Provider 的唯一标识（通常用包名）
- **path**：数据表名或资源类别
- **ID**：可选，指定具体记录

---

## 3. ContentResolver 读取系统联系人

ContentResolver 是访问 ContentProvider 的客户端代理：

```java
package com.example.providerdemo;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.util.Log;
import androidx.appcompat.app.AppCompatActivity;

public class ContactActivity extends AppCompatActivity {

    private static final String TAG = "ContactActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contact);

        readContacts();
    }

    private void readContacts() {
        ContentResolver resolver = getContentResolver();

        // 查询联系人 URI
        Uri uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI;

        // 需要查询的列
        String[] projection = new String[]{
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        };

        // Cursor 是查询结果集，类似数据库游标
        Cursor cursor = resolver.query(uri, projection, null, null, null);

        if (cursor != null) {
            while (cursor.moveToNext()) {
                String name = cursor.getString(
                    cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                );
                String number = cursor.getString(
                    cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                );
                Log.d(TAG, "联系人: " + name + " - " + number);
            }
            cursor.close();  // 必须关闭 Cursor，否则内存泄漏
        }
    }
}
```

**AndroidManifest.xml 中申请权限：**

```xml
<uses-permission android:name="android.permission.READ_CONTACTS" />
```

**Android 6+ 需要运行时权限申请（见 Day 15 学习内容）。**

---

## 4. 自定义 ContentProvider

### 4.1 创建 Provider 类

```java
package com.example.providerdemo;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;
import android.net.Uri;

public class NoteProvider extends ContentProvider {

    // Authority
    public static final String AUTHORITY = "com.example.providerdemo.note";

    // URI 定义
    public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/notes");

    // URI 匹配码
    private static final int NOTES = 1;
    private static final int NOTE_ID = 2;

    private static final UriMatcher uriMatcher = new UriMatcher(UriMatcher.NO_MATCH);
    static {
        uriMatcher.addURI(AUTHORITY, "notes", NOTES);       // 匹配 content://.../notes
        uriMatcher.addURI(AUTHORITY, "notes/#", NOTE_ID);   // 匹配 content://.../notes/123
    }

    private SQLiteDatabase database;

    @Override
    public boolean onCreate() {
        // 初始化数据库
        NoteDbHelper dbHelper = new NoteDbHelper(getContext());
        database = dbHelper.getWritableDatabase();
        return database != null;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables("notes");

        switch (uriMatcher.match(uri)) {
            case NOTES:
                break;
            case NOTE_ID:
                builder.appendWhere("_id=" + uri.getLastPathSegment());
                break;
            default:
                throw new IllegalArgumentException("未知 URI: " + uri);
        }

        return builder.query(database, projection, selection, selectionArgs, null, null, sortOrder);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        long id = database.insert("notes", null, values);
        return Uri.parse(CONTENT_URI + "/" + id);
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return database.delete("notes", selection, selectionArgs);
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return database.update("notes", values, selection, selectionArgs);
    }

    @Override
    public String getType(Uri uri) {
        // 返回 MIME 类型
        switch (uriMatcher.match(uri)) {
            case NOTES:
                return "vnd.android.cursor.dir/vnd.example.notes";
            case NOTE_ID:
                return "vnd.android.cursor.item/vnd.example.notes";
            default:
                throw new IllegalArgumentException("未知 URI: " + uri);
        }
    }
}
```

### 4.2 在 Manifest 中注册

```xml
<provider
    android:name=".NoteProvider"
    android:authorities="com.example.providerdemo.note"
    android:exported="false"  <!-- false 表示只在本应用内使用 -->
    android:grantUriPermissions="true" />
```

---

## 5. ContentProvider 常见坑点（Day 19-C）

1. **没有申请权限就读系统 Provider**：读取联系人、媒体库都需要权限。
2. **忘记关闭 Cursor**：`cursor.close()` 必须在 finally 或 try-with-resources 中执行。
3. **在主线程查询大量数据**：查询联系人可能耗时，应放在子线程（可用 AsyncTaskLoader 或协程）。
4. **URI 拼写错误**：authority 必须全局唯一，通常用应用包名。

---

## 6. 四大组件总结

| 组件 | 作用 | 典型场景 | 与其他平台对比 |
|------|------|----------|--------------|
| Activity | 用户界面 | 页面展示、用户交互 | iOS UIViewController / Web 页面 |
| Service | 后台运行 | 音乐播放、文件下载 | iOS Background Modes / Web Worker |
| BroadcastReceiver | 接收广播 | 电量变化、网络状态、应用内通知 | iOS NotificationCenter / JS EventEmitter |
| ContentProvider | 数据共享 | 读取联系人、应用间数据交换 | REST API / iOS App Groups |

---

## 今日作业

见 `exercises.md`。请根据你当前学习的天数（Day 19-A / 19-B / 19-C），完成对应部分的练习。

# Day 19 习题讲解与评分标准

> 以下参考答案按 Day 19-A / 19-B / 19-C 分为三组。

---

## Day 19-A 参考答案：下载进度 Service

### 评分维度（练习 1）

| 维度 | 权重 | 说明 |
|------|------|------|
| Service 与 Binder 实现 | 30% | Service 是否正确创建，Binder 是否返回 Service 实例 |
| 进度更新机制 | 25% | 子线程模拟下载，Activity 能实时获取进度 |
| 生命周期管理 | 25% | 绑定、解绑、Handler 清理是否正确 |
| 屏幕旋转恢复 | 10% | Activity 重建后能重新绑定并显示当前进度 |
| 代码规范 | 10% | 命名清晰，有适当注释 |

### DownloadService.java

```java
package com.example.servicedemo;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;

public class DownloadService extends Service {

    private final IBinder binder = new LocalBinder();
    private int progress = 0;
    private boolean isDownloading = false;
    private Thread downloadThread;

    public class LocalBinder extends Binder {
        public DownloadService getService() {
            return DownloadService.this;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    public void startDownload() {
        if (isDownloading) return;
        isDownloading = true;
        progress = 0;

        downloadThread = new Thread(() -> {
            while (progress < 100 && isDownloading) {
                try {
                    Thread.sleep(200);
                    progress += 5;
                } catch (InterruptedException e) {
                    break;
                }
            }
            isDownloading = false;
        });
        downloadThread.start();
    }

    public void cancelDownload() {
        isDownloading = false;
        if (downloadThread != null) {
            downloadThread.interrupt();
        }
    }

    public int getProgress() {
        return progress;
    }

    public boolean isDownloading() {
        return isDownloading;
    }
}
```

### DownloadActivity.java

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
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable updateRunnable;

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            DownloadService.LocalBinder binder = (DownloadService.LocalBinder) service;
            downloadService = binder.getService();
            isBound = true;
            // 如果正在下载，恢复进度更新
            if (downloadService.isDownloading()) {
                startProgressUpdate();
            }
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
        Button btnStart = findViewById(R.id.btnStart);
        Button btnCancel = findViewById(R.id.btnCancel);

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
        updateRunnable = new Runnable() {
            @Override
            public void run() {
                if (isBound && downloadService.isDownloading()) {
                    int p = downloadService.getProgress();
                    progressBar.setProgress(p);
                    tvProgress.setText(p + "%");
                    handler.postDelayed(this, 200);
                }
            }
        };
        handler.post(updateRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(updateRunnable);
        if (isBound) {
            unbindService(connection);
            isBound = false;
        }
    }
}
```

### 练习 2 前台 Service 关键点

```java
// 必须在 Service 启动后 5 秒内调用 startForeground()
startForeground(NOTIFICATION_ID, notification);

// AndroidManifest.xml 中声明权限
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<service android:name=".MusicService"
    android:foregroundServiceType="mediaPlayback" />
```

### Day 19-A 常见错误提醒

1. **Service 中直接做耗时操作**：Service 默认在主线程，必须开子线程。
2. **Binder 返回 null**：`onBind()` 返回 null 会导致 `bindService()` 连接失败。
3. **忘记 unbindService()**：Activity 销毁前必须解绑，否则 Service 无法回收。
4. **Handler 未 removeCallbacks()**：Activity 销毁后 Handler 继续发消息导致内存泄漏。
5. **旋转屏幕后进度丢失**：Activity 重建后需要重新绑定 Service，恢复进度显示。

---

---

## Day 19-B 参考答案：BroadcastReceiver

### 评分维度（练习 1：网络状态监听）

| 维度 | 权重 | 说明 |
|------|------|------|
| 动态注册实现 | 30% | BroadcastReceiver 是否正确创建和注册 |
| 网络状态判断 | 30% | 是否正确区分连接/断开，以及 WiFi/蜂窝 |
| 生命周期管理 | 25% | Activity 销毁时是否正确 unregister |
| 兼容性处理 | 15% | 是否处理了 Android 9+ 的网络 API 变化 |

### NetworkReceiver.java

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
            String networkType = getNetworkType(context);
            if (networkType != null) {
                Toast.makeText(context, "网络已连接 (" + networkType + ")", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(context, "网络已断开", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private String getNetworkType(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            android.net.Network network = cm.getActiveNetwork();
            if (network == null) return null;
            NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
            if (capabilities == null) return null;

            if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                return "WiFi";
            } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                return "蜂窝";
            }
        } else {
            NetworkInfo info = cm.getActiveNetworkInfo();
            if (info != null && info.isConnected()) {
                int type = info.getType();
                if (type == ConnectivityManager.TYPE_WIFI) return "WiFi";
                if (type == ConnectivityManager.TYPE_MOBILE) return "蜂窝";
            }
        }
        return null;
    }
}
```

### MainActivity.java（注册与注销）

```java
public class MainActivity extends AppCompatActivity {
    private NetworkReceiver receiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        receiver = new NetworkReceiver();
        IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(receiver, filter);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(receiver);
    }
}
```

### 练习 2 LocalBroadcastManager 关键点

```java
// 发送
LocalBroadcastManager.getInstance(this).sendBroadcast(
    new Intent("com.example.ACTION_LOGIN_SUCCESS")
        .putExtra("username", "张三")
);

// 接收
LocalBroadcastManager.getInstance(this).registerReceiver(
    new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String username = intent.getStringExtra("username");
            // 更新 UI
        }
    },
    new IntentFilter("com.example.ACTION_LOGIN_SUCCESS")
);
```

### Day 19-B 常见错误提醒

1. **静态注册隐式广播**：Android 8+ 限制了大部分隐式广播的静态注册，必须用动态注册。
2. **onReceive 中做耗时操作**：会导致 ANR，超过 10 秒未返回就会崩溃。
3. **动态注册后未 unregister**：Activity 销毁后仍持有 Receiver 引用，内存泄漏。
4. **未处理 Android 版本差异**：`NetworkInfo` 在 API 29 已废弃，需要兼容新 API。

---

---

## Day 19-C 参考答案：ContentProvider

### 评分维度（练习 1：读取联系人）

| 维度 | 权重 | 说明 |
|------|------|------|
| 权限申请 | 25% | 运行时权限是否正确申请和处理 |
| ContentResolver 查询 | 25% | URI、projection 是否正确 |
| Cursor 处理 | 25% | 是否正确遍历和关闭 Cursor |
| RecyclerView 展示 | 15% | 是否正确展示联系人列表 |
| 拒绝权限处理 | 10% | 拒绝后是否有友好提示 |

### ContactActivity.java

```java
package com.example.providerdemo;

import android.Manifest;
import android.content.ContentResolver;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Build;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class ContactActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;
    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private ContactAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contact);

        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty = findViewById(R.id.tvEmpty);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        checkPermissionAndLoad();
    }

    private void checkPermissionAndLoad() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, PERMISSION_REQUEST_CODE);
            } else {
                loadContacts();
            }
        } else {
            loadContacts();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadContacts();
            } else {
                tvEmpty.setText("需要联系人权限才能查看列表");
                tvEmpty.setVisibility(TextView.VISIBLE);
                recyclerView.setVisibility(RecyclerView.GONE);
            }
        }
    }

    private void loadContacts() {
        List<Contact> contacts = new ArrayList<>();
        ContentResolver resolver = getContentResolver();

        Cursor cursor = resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            new String[]{
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            },
            null, null, null
        );

        if (cursor != null) {
            while (cursor.moveToNext()) {
                String name = cursor.getString(
                    cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                );
                String number = cursor.getString(
                    cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                );
                contacts.add(new Contact(name, number));
            }
            cursor.close();
        }

        adapter = new ContactAdapter(contacts);
        recyclerView.setAdapter(adapter);

        if (contacts.isEmpty()) {
            tvEmpty.setText("暂无联系人");
            tvEmpty.setVisibility(TextView.VISIBLE);
        } else {
            tvEmpty.setVisibility(TextView.GONE);
        }
    }
}
```

### 练习 2 自定义 Provider 关键点

```java
// 1. 继承 ContentProvider，实现 query/insert/update/delete/getType
// 2. 用 UriMatcher 匹配不同的 URI 模式
// 3. 在 AndroidManifest.xml 中注册，指定 authority

<provider
    android:name=".NoteProvider"
    android:authorities="com.example.notes.provider"
    android:exported="false" />
```

### Day 19-C 常见错误提醒

1. **未申请 READ_CONTACTS 权限**：直接查询会抛出 SecurityException。
2. **Cursor 未关闭**：导致内存泄漏，大量查询时会崩溃。
3. **未处理权限拒绝**：应用直接崩溃或空白页面，体验差。
4. **在主线程查询大量数据**：联系人较多时会造成 ANR，应放到子线程。
5. **authority 冲突**：多个应用使用相同 authority 会导致安装失败，确保全局唯一。

# Day 41 习题讲解与评分标准

## 评分维度（练习 1：网络状态检测与提示）

| 维度 | 权重 | 说明 |
|------|------|------|
| 网络检测 | 35% | 是否正确检测网络状态 |
| 状态显示 | 25% | 是否正确显示当前状态 |
| 跳转设置 | 25% | 无网络时是否正确跳转 |
| 代码规范 | 15% | 命名、权限 |

---

## MainActivity.java 参考答案

```java
public class MainActivity extends AppCompatActivity {

    private TextView tvNetworkStatus;
    private Button btnAction;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvNetworkStatus = findViewById(R.id.tv_network_status);
        btnAction = findViewById(R.id.btn_action);

        updateNetworkStatus();

        btnAction.setOnClickListener(v -> {
            if (isNetworkAvailable()) {
                updateNetworkStatus();
            } else {
                startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS));
            }
        });
    }

    private void updateNetworkStatus() {
        if (isNetworkAvailable()) {
            tvNetworkStatus.setText("网络状态: 已连接");
            tvNetworkStatus.setTextColor(Color.GREEN);
            btnAction.setText("刷新");
        } else {
            tvNetworkStatus.setText("网络状态: 未连接");
            tvNetworkStatus.setTextColor(Color.RED);
            btnAction.setText("去设置");
        }
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo info = cm.getActiveNetworkInfo();
            return info != null && info.isConnected();
        }
        return false;
    }
}
```

---

## 常见错误提醒

1. **没有申请 ACCESS_NETWORK_STATE 权限**：无法获取网络状态。
2. **ConnectivityManager 返回 null**：某些设备上需要判空。
3. **广播接收器在 Android 7.0+ 无效**：隐式广播不再后台接收，应使用动态注册。
4. **没有处理 Wi-Fi 和数据网络的区分**：可以用 cm.getNetworkCapabilities() 判断网络类型。
5. **跳转到设置页面后没有重新检测**：用户可能开启了飞行模式后又关闭，应 onResume 时重新检测。

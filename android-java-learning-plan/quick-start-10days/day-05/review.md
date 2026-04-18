# 第五天作业批改标准

## 评分维度
| 维度 | 权重 |
|------|------|
| 生命周期理解 | 35% |
| 状态管理 | 25% |
| Intent 使用 | 25% |
| 组件选型 | 15% |

## 逐题讲解

### 练习 1
标准生命周期输出：
1. 首次打开：`onCreate` → `onStart` → `onResume`
2. 按 Home：`onPause` → `onStop`
3. 切回：`onRestart` → `onStart` → `onResume`
4. 跳转第二个 Activity：`onPause` → [第二个 Activity 创建] → `onStop`
5. 返回：`onRestart` → `onStart` → `onResume`
6. 退出：`onPause` → `onStop` → `onDestroy`

### 练习 2
**方式一（onSaveInstanceState）**：
```java
@Override
protected void onSaveInstanceState(@NonNull Bundle outState) {
    super.onSaveInstanceState(outState);
    outState.putString("text", textView.getText().toString());
}

@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    if (savedInstanceState != null) {
        textView.setText(savedInstanceState.getString("text"));
    }
}
```

**方式二（ViewModel）**：
```java
public class MyViewModel extends ViewModel {
    public MutableLiveData<String> text = new MutableLiveData<>();
}
```
在 Activity 中观察 LiveData，配置变更时 ViewModel 会自动保留。

### 练习 3
User 类实现 Parcelable：
```java
public class User implements Parcelable {
    private String name;
    private int age;
    // 构造器、getter、writeToParcel、CREATOR 省略...
}
```
传值：`intent.putExtra("user", user);`
取值：`User user = getIntent().getParcelableExtra("user");`

### 练习 4
`singleTop` 模式下，如果目标 Activity 位于任务栈顶，不会创建新实例，而是调用其 `onNewIntent()`。因此 `onCreate()` 只调用一次，后续两次启动触发 `onPause` → `onNewIntent` → `onResume`。

### 练习 5
1. **Service**：背景音乐需要长期在后台运行，无界面。
2. **BroadcastReceiver**：接收系统广播（网络变化），可启动 Activity 或 Service 做进一步处理。
3. **Activity**：展示详情页是标准的 UI 场景。
4. **ContentProvider**：标准化数据共享接口，支持跨应用查询和操作。

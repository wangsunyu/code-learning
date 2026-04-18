# Day 44 习题讲解与评分标准

## 评分维度（练习 1：LiveData 实时数据更新）

| 维度 | 权重 | 说明 |
|------|------|------|
| LiveData 使用 | 35% | 是否正确使用 MutableLiveData 和 observe |
| 定时器实现 | 30% | 定时器是否正确运行和停止 |
| 生命周期感知 | 25% | 后台是否暂停更新，前台是否恢复 |
| 内存安全 | 10% | onCleared 中是否正确清理 |

---

## TimerViewModel.java 参考答案

```java
public class TimerViewModel extends ViewModel {
    private MutableLiveData<Integer> seconds = new MutableLiveData<>(0);
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable timerRunnable;

    public LiveData<Integer> getSeconds() {
        return seconds;
    }

    public TimerViewModel() {
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                Integer current = seconds.getValue();
                seconds.setValue(current != null ? current + 1 : 0);
                handler.postDelayed(this, 1000);
            }
        };
        handler.postDelayed(timerRunnable, 1000);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        handler.removeCallbacks(timerRunnable);
    }
}
```

## MainActivity.java 参考答案

```java
public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TimerViewModel viewModel = new ViewModelProvider(this).get(TimerViewModel.class);
        TextView tvTimer = findViewById(R.id.tv_timer);

        viewModel.getSeconds().observe(this, sec -> {
            tvTimer.setText("秒数: " + sec);
        });
    }
}
```

---

## 常见错误提醒

1. **setValue 在子线程调用**：会抛出异常，子线程应使用 postValue。
2. **没有清理 Handler 回调**：ViewModel 销毁后定时器还在运行，导致内存泄漏。
3. **observe 没有传入 LifecycleOwner**：LiveData 无法感知生命周期。
4. **MutableLiveData 对外暴露**：外部可以直接修改数据，应暴露 LiveData 接口。
5. **定时器没有在 onCleared 中停止**：ViewModel 销毁后还在更新不存在的观察者。

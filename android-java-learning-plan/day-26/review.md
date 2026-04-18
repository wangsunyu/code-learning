# Day 26 习题讲解与评分标准

## 评分维度（练习 1：按钮点击动画）

| 维度 | 权重 | 说明 |
|------|------|------|
| 动画实现 | 50% | 三种动画是否正确实现 |
| 属性动画使用 | 30% | 是否正确使用 ObjectAnimator |
| 代码规范 | 20% | 命名、动画启动和释放 |

---

## AnimationActivity.java 参考答案

```java
public class AnimationActivity extends AppCompatActivity {

    private ImageView ivTarget;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_animation);

        ivTarget = findViewById(R.id.iv_target);

        findViewById(R.id.btn_scale).setOnClickListener(v -> animateScale());
        findViewById(R.id.btn_rotate).setOnClickListener(v -> animateRotate());
        findViewById(R.id.btn_fade).setOnClickListener(v -> animateFade());
    }

    private void animateScale() {
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(ivTarget, "scaleX", 1f, 1.5f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(ivTarget, "scaleY", 1f, 1.5f, 1f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY);
        set.setDuration(500);
        set.start();
    }

    private void animateRotate() {
        ObjectAnimator.ofFloat(ivTarget, "rotation", 0f, 360f)
            .setDuration(500);
        animator.start();
    }

    private void animateFade() {
        ObjectAnimator.ofFloat(ivTarget, "alpha", 1f, 0.3f, 1f)
            .setDuration(500);
        animator.start();
    }
}
```

---

## 常见错误提醒

1. **使用了补间动画而非属性动画**：补间动画只改变视觉位置，不改变实际属性。
2. **动画没有 start()**：创建 ObjectAnimator 后忘记调用 start()。
3. **频繁点击导致动画叠加**：快速连续点击会导致多个动画同时运行。
4. **Activity 销毁时动画没取消**：可能导致内存泄漏。
5. **ofFloat 的属性名写错**：比如写成了 "scale" 而不是 "scaleX" 或 "scaleY"。

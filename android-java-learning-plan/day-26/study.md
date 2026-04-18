# Day 26：属性动画与补间动画

## 学习目标

1. 掌握 Android 中常用的动画类型。
2. 理解属性动画（Property Animation）和补间动画（Tween Animation）的区别。
3. 能为 View 添加平移、缩放、旋转、淡入淡出等动画效果。

## 前置知识

- Day 24 ~ Day 25 的内容。

---

## 1. 补间动画（View Animation）

早期的动画方式，只改变视图的**绘制位置**，不改变实际属性。

### 1.1 XML 定义动画

在 `res/anim/` 下创建动画文件：

**fade_in.xml**（淡入）
```xml
<?xml version="1.0" encoding="utf-8"?>
<alpha xmlns:android="http://schemas.android.com/apk/res/android"
    android:fromAlpha="0.0"
    android:toAlpha="1.0"
    android:duration="500" />
```

**scale_up.xml**（缩放）
```xml
<?xml version="1.0" encoding="utf-8"?>
<scale xmlns:android="http://schemas.android.com/apk/res/android"
    android:fromXScale="0.5"
    android:toXScale="1.0"
    android:fromYScale="0.5"
    android:toYScale="1.0"
    android:pivotX="50%"
    android:pivotY="50%"
    android:duration="300" />
```

### 1.2 代码中使用

```java
Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
view.startAnimation(fadeIn);
```

### 1.3 代码创建动画

```java
// 平移动画
TranslateAnimation translate = new TranslateAnimation(0, 200, 0, 0);
translate.setDuration(500);
view.startAnimation(translate);

// 旋转动画
RotateAnimation rotate = new RotateAnimation(0, 360, Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
rotate.setDuration(1000);
view.startAnimation(rotate);
```

### 补间动画的局限

- 只改变视觉位置，不改变实际属性（如点击区域不会跟随移动）。
- 只能作用于 View，不能作用于非 View 对象。

---

## 2. 属性动画（Property Animation）

Android 3.0+ 引入，真正改变对象的属性值。

### 2.1 ObjectAnimator

```java
// 透明度变化
ObjectAnimator alphaAnimator = ObjectAnimator.ofFloat(view, "alpha", 1f, 0f, 1f);
alphaAnimator.setDuration(1000);
alphaAnimator.start();

// 平移（X 轴）
ObjectAnimator.ofFloat(view, "translationX", 0f, 200f)
    .setDuration(500)
    .start();

// 缩放
ObjectAnimator.ofFloat(view, "scaleX", 1f, 1.5f, 1f)
    .setDuration(500)
    .start();

// 旋转
ObjectAnimator.ofFloat(view, "rotation", 0f, 360f)
    .setDuration(1000)
    .start();
```

### 常用属性名

| 属性名 | 说明 |
|--------|------|
| `alpha` | 透明度（0~1） |
| `translationX` / `translationY` | X/Y 方向平移 |
| `scaleX` / `scaleY` | X/Y 方向缩放 |
| `rotation` | 旋转（度数） |
| `rotationX` / `rotationY` | X/Y 轴 3D 旋转 |
| `x` / `y` | 最终坐标 |

### 2.2 ValueAnimator

不直接操作对象，通过回调获取动画值：

```java
ValueAnimator animator = ValueAnimator.ofFloat(0f, 100f);
animator.setDuration(1000);
animator.addUpdateListener(animation -> {
    float value = (float) animation.getAnimatedValue();
    view.setTranslationX(value);
});
animator.start();
```

### 2.3 AnimatorSet 组合动画

```java
ObjectAnimator moveX = ObjectAnimator.ofFloat(view, "translationX", 0f, 200f);
ObjectAnimator rotate = ObjectAnimator.ofFloat(view, "rotation", 0f, 360f);
ObjectAnimator fadeOut = ObjectAnimator.ofFloat(view, "alpha", 1f, 0.5f);

AnimatorSet animatorSet = new AnimatorSet();
// 先平移，平移完成后同时旋转和淡入淡出
animatorSet.play(rotate).with(fadeOut).after(moveX);
animatorSet.setDuration(1000);
animatorSet.start();
```

---

## 3. 完整示例：按钮点击动画

文件路径：`examples/AnimationDemo/`（完整 Android 项目）

```java
public class AnimationActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_animation);

        Button btnAnimate = findViewById(R.id.btn_animate);
        ImageView ivTarget = findViewById(R.id.iv_target);

        btnAnimate.setOnClickListener(v -> {
            // 缩放 + 旋转 + 恢复
            ObjectAnimator scaleX = ObjectAnimator.ofFloat(ivTarget, "scaleX", 1f, 1.5f, 1f);
            ObjectAnimator scaleY = ObjectAnimator.ofFloat(ivTarget, "scaleY", 1f, 1.5f, 1f);
            ObjectAnimator rotation = ObjectAnimator.ofFloat(ivTarget, "rotation", 0f, 360f);

            AnimatorSet set = new AnimatorSet();
            set.playTogether(scaleX, scaleY, rotation);
            set.setDuration(800);
            set.setInterpolator(new BounceInterpolator());  // 弹跳效果
            set.start();
        });
    }
}
```

### Interpolator（插值器）

| 插值器 | 效果 |
|--------|------|
| `LinearInterpolator` | 匀速 |
| `AccelerateInterpolator` | 加速 |
| `DecelerateInterpolator` | 减速 |
| `AccelerateDecelerateInterpolator` | 先加速后减速 |
| `BounceInterpolator` | 弹跳 |
| `OvershootInterpolator` | 超出后回弹 |

---

## 4. 常见坑点

1. **补间动画改变的是绘制位置**：动画结束后，View 的实际位置不变，点击区域在原位。
2. **属性动画要求对象有对应的 setter**：`ObjectAnimator.ofFloat(view, "xxx")` 要求 view 有 `setXxx()` 方法。
3. **动画没有取消导致内存泄漏**：Activity 销毁时，应取消正在运行的动画。
4. **频繁触发动画**：快速连续点击会导致动画叠加，体验不好。应判断动画是否正在运行。
5. **属性动画改变布局参数**：如果要改变 `layout_width`，需要用 `ValueAnimator` 配合更新 `LayoutParams`。

---

## 5. 今日作业

见 `exercises.md`。

# Day 48 习题讲解与评分标准

## 评分维度（练习 1：在 Java 中调用 Kotlin 工具类）

| 维度 | 权重 | 说明 |
|------|------|------|
| Kotlin 单例创建 | 30% | object + @JvmStatic 是否正确使用 |
| Java 调用 | 30% | 是否能正确调用 Kotlin 方法 |
| 功能正确性 | 25% | isAdult 和 formatName 逻辑是否正确 |
| UI 展示 | 15% | 结果是否正确显示在界面上 |

---

## UserUtils.kt 参考答案

```kotlin
object UserUtils {
    @JvmStatic
    fun isAdult(age: Int): Boolean {
        return age >= 18
    }

    @JvmStatic
    fun formatName(first: String, last: String): String {
        return "$first $last"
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

        TextView tvAdult = findViewById(R.id.tv_adult);
        TextView tvName = findViewById(R.id.tv_name);

        // 调用 Kotlin 的 @JvmStatic 方法（类似 Java 静态方法）
        boolean adult = UserUtils.isAdult(20);
        tvAdult.setText("是否成年: " + adult);

        String fullName = UserUtils.formatName("张", "三");
        tvName.setText("姓名: " + fullName);
    }
}
```

---

## 常见错误提醒

1. **忘记加 @JvmStatic**：Kotlin 的 object 方法在 Java 中默认通过 `UserUtils.INSTANCE.isAdult()` 访问，加了 `@JvmStatic` 后才能像静态方法一样直接调用。
2. **Kotlin 文件编译后的类名不对**：默认是 `文件名 + Kt`，如 `UserUtils.kt` 编译后是 `UserUtilsKt`。可以用 `@file:JvmName("UserUtils")` 自定义。
3. **Kotlin 的可空类型在 Java 中的处理**：Kotlin 的 `String?` 在 Java 中是 `@Nullable String`，调用前需要做空判断。
4. **没有引入 Kotlin 标准库依赖**：Java 项目调用 Kotlin 代码时，必须引入 `kotlin-stdlib` 依赖。
5. **混淆 Kotlin 的 val/var 和 Java 的 final**：Kotlin 的 `val` 等价于 Java 的 `final`，`var` 等价于普通变量。

# Day 15 习题讲解与评分标准

## 评分维度（练习 1：用户注册页面跳转）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能正确性 | 40% | 页面跳转、数据传递是否正确 |
| 布局设计 | 25% | 界面是否整洁、控件是否对齐 |
| 代码规范 | 20% | 命名、Intent 使用是否正确 |
| 返回逻辑 | 15% | 返回按钮是否正常工作 |

---

## RegisterActivity.java 参考答案

```java
public class RegisterActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        EditText etUsername = findViewById(R.id.et_username);
        EditText etPassword = findViewById(R.id.et_password);
        Button btnRegister = findViewById(R.id.btn_register);

        btnRegister.setOnClickListener(v -> {
            String username = etUsername.getText().toString();
            String password = etPassword.getText().toString();

            Intent intent = new Intent(RegisterActivity.this, HomeActivity.class);
            intent.putExtra("username", username);
            intent.putExtra("password", password);
            startActivity(intent);
        });
    }
}
```

## HomeActivity.java 参考答案

```java
public class HomeActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        String username = getIntent().getStringExtra("username");
        String password = getIntent().getStringExtra("password");

        TextView tvWelcome = findViewById(R.id.tv_welcome);
        tvWelcome.setText("欢迎, " + username + "!");

        TextView tvPassword = findViewById(R.id.tv_password);
        tvPassword.setText("你的密码是: " + password);

        Button btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());
    }
}
```

---

## 常见错误提醒

1. **Activity 没有在 Manifest 中注册**：这是最常见的错误。
2. **`findViewById` 返回 null**：检查 ID 是否一致，以及是否在 `setContentView` 之后调用。
3. **`getStringExtra` 返回 null**：如果 key 拼写错误，返回 null。建议用常量定义 key。
4. **返回按钮用 `startActivity` 而非 `finish()`**：这样会创建一个新的 Activity 实例，导致返回栈混乱。
5. **密码明文显示**：实际项目中应使用 `android:inputType="textPassword"`。

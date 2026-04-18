# multi-module-demo

Day 62 完整代码示例：Gradle 多模块项目。

## 项目结构

```
multi-module-demo/
├── app/                    # Application 模块
├── library-core/           # Library 模块（基础工具）
└── library-feature/        # Library 模块（业务功能，依赖 core）
```

## 运行方式

1. 用 Android Studio 打开 `multi-module-demo` 文件夹。
2. 等待 Gradle Sync 完成。
3. 选择 `app` 模块，点击运行按钮。
4. 预期看到：`Processed: olleh` 和 `dlrow`。

## 关键知识点

- `settings.gradle` 注册所有模块。
- `api project(':library-core')` 让依赖传递；`implementation` 则不会。
- library 模块使用 `com.android.library` 插件，不能设置 `applicationId`。

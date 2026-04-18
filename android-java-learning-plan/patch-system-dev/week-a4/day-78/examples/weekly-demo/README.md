# Day 78 周末项目：SdkInitDemo

## 项目说明

本项目模拟 aiuiassistant2.0 的 App 启动初始化流程，演示 HandlerThread + 回调接口的完整架构。

## 功能特性

1. **5 步串行初始化**：加载配置 → 网络检查 → 数据库初始化 → 语音 SDK → UI 预加载。
2. **实时进度更新**：进度条 + 步骤名称 + 状态文本。
3. **取消功能**：初始化过程中可随时取消。
4. **生命周期安全**：Activity 旋转或销毁时，后台线程正确停止，无内存泄漏。
5. **扩展功能**：错误模拟、耗时统计、HandlerThread / ExecutorService 双版本切换。

## 如何导入运行

1. 打开 Android Studio。
2. File → Open → 选择 `examples/weekly-demo` 目录。
3. 等待 Gradle Sync 完成。
4. Build → Make Project（或 `./gradlew assembleDebug`）。
5. Run → Run 'app'。

## 项目结构

```
app/src/main/java/com/example/sdkinitdemo/
├── MainActivity.java          # 主界面
├── SdkInitManager.java        # 初始化管理器（抽象基类）
├── HandlerThreadSdkInitManager.java  # HandlerThread 实现
└── ExecutorSdkInitManager.java       # ExecutorService 实现
```

## 验收 Checklist

- [ ] 点击"开始初始化"后，进度条从 0% 到 100%，约 4.4 秒完成。
- [ ] 每个步骤名称正确显示。
- [ ] 点击"取消"后，流程中断，UI 重置。
- [ ] 初始化完成后，"进入应用"按钮可点击。
- [ ] 旋转屏幕后，旧线程被停止，新 Activity 可重新开始。
- [ ] （扩展）约 20% 概率触发错误，显示"重试"按钮。
- [ ] （扩展）Logcat 中输出每个步骤的耗时统计。

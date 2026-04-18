# Day 54（项目实战 Day 5）课后练习

## 练习：完成设置页与主题切换（必做）

为习惯追踪 App 添加设置页面。

### 需求

1. **设置页面**（SettingsFragment）：
   - 夜间模式开关（Switch）
   - 清除所有数据按钮（带确认对话框）
   - 关于信息（应用名称、版本号）

2. **夜间模式切换**：
   - 使用 `AppCompatDelegate.setDefaultNightMode()`
   - 用 SharedPreferences 保存用户选择
   - 应用重启后恢复上次设置

3. **数据清除**：
   - 点击"清除所有数据"弹出确认对话框
   - 确认后清空 Room 数据库所有表
   - 显示 Toast 提示清除成功

### 提示

- `AppCompatDelegate.MODE_NIGHT_YES` 强制夜间模式
- `AppCompatDelegate.MODE_NIGHT_NO` 强制日间模式
- 在 MainActivity 的 `super.onCreate()` 之前设置主题模式
- 数据库清空用 `RoomDatabase.clearAllTables()`

### 验收标准

- [ ] 设置页显示夜间模式开关
- [ ] 开关切换即时生效
- [ ] 应用重启后保持主题设置
- [ ] 清除数据功能正常工作
- [ ] 清除后列表页显示空状态

---

## 提交方式

截图运行效果（日间/夜间模式 + 清除数据）+ SettingsFragment 代码发送给我。

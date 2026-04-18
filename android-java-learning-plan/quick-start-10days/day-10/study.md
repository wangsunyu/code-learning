# 第十天：综合实战 — 待办事项 App

## 学习目标
1. 综合运用前 9 天所学的 Java 基础、Android UI、数据存储和网络请求知识。
2. 独立完成一个具备完整功能闭环的 Android 应用。
3. 建立从需求分析到代码实现的完整开发思维。

## 项目需求

开发一个**待办事项管理应用（Todo App）**，核心功能如下：

### 1. 任务列表展示
- 使用 `RecyclerView` 展示所有待办事项。
- 每个 item 显示任务标题、完成状态（勾选框）。
- 已完成的任务文字显示删除线并置灰。

### 2. 添加任务
- 底部有一个输入框和"添加"按钮。
- 输入任务标题后点击添加，任务立即出现在列表顶部。

### 3. 完成任务
- 点击 item 左侧的 Checkbox 可切换完成/未完成状态。

### 4. 删除任务
- 长按 item 弹出确认对话框，确认后从列表中删除。

### 5. 数据持久化
- 使用 `SQLite` 保存任务数据，应用重启后数据不丢失。
- （可选）首次启动时从网络 API 加载一组示例任务并入库。

### 6. 网络同步（选做）
- 添加任务后同步到远程服务器（Mock API 即可）。
- 展示一个 Toast 提示同步成功或失败。

## 技术要求
- **语言**：Java
- **布局**：`ConstraintLayout` + `RecyclerView`
- **数据**：`SQLiteOpenHelper` + `Cursor`
- **网络**：`OkHttp` + `Gson`（仅选做部分）
- **适配器**：自定义 `RecyclerView.Adapter` + `ViewHolder`

## 项目结构建议
```
com.example.todoapp/
├── MainActivity.java          # 主界面
├── TodoAdapter.java           # RecyclerView 适配器
├── TodoDbHelper.java          # SQLite 数据库帮助类
├── TodoItem.java              # 任务数据模型
├── NetworkUtils.java          # 网络请求工具类（选做）
└── res/layout/
    ├── activity_main.xml      # 主界面布局
    └── item_todo.xml          # 列表项布局
```

## 开发流程建议
1. **设计数据模型**：定义 `TodoItem`（id, title, completed）。
2. **搭建数据库**：创建 `TodoDbHelper`，建表并实现增删改查。
3. **设计 UI 布局**：`activity_main.xml`（输入框+按钮+RecyclerView），`item_todo.xml`（Checkbox+TextView）。
4. **实现 Adapter**：绑定数据，处理点击和长按事件。
5. **组装 Activity**：初始化 RecyclerView、加载数据、处理添加/删除/完成逻辑。
6. **网络同步（选做）**：使用 OkHttp 发送 POST 请求。

## 验收标准
- [ ] 应用能正常编译安装并运行
- [ ] 能添加任务并实时显示在列表中
- [ ] 能切换任务的完成状态，UI 同步更新
- [ ] 能长按删除任务，且数据库同步删除
- [ ] 重启应用后数据不丢失
- [ ] 代码结构清晰，命名规范，有适当注释
- [ ] （选做）网络请求成功且 Toast 提示正确

## 常见坑点提醒
1. `Cursor` 遍历完后未关闭，导致数据库连接泄漏。
2. 在 `onBindViewHolder()` 中设置监听器时使用了外部 position 变量，删除后 position 错乱。
3. 添加任务后直接 `notifyDataSetChanged()`，虽然可用但丢失了插入动画，建议 `notifyItemInserted(0)` 配合 `recyclerView.scrollToPosition(0)`。
4. SQLite 的 `completed` 字段用 boolean 存储时，Java 层用 0/1 int 转换，不要直接用字符串。
5. 网络请求未切到后台线程，导致 `NetworkOnMainThreadException`。

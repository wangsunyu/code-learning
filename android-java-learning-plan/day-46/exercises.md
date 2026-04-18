# Day 46 课后练习

## 练习 1：Jetpack 待办事项应用（必做）

创建一个使用 Room + ViewModel + LiveData + Repository 的待办事项应用。

### 需求

1. 使用 Room 创建 `Todo` 实体和 DAO：
   - 字段：`id`（自增主键）、`title`（String）、`completed`（boolean）
   - DAO 提供：查询全部（返回 LiveData）、插入、更新、删除
2. 创建 `TodoRepository`：
   - 封装 DAO 的所有操作
   - 增删改放在子线程执行
3. 创建 `TodoViewModel`（继承 AndroidViewModel）：
   - 持有 Repository
   - 对外暴露 `LiveData<List<Todo>>`
4. Activity 中：
   - 用 RecyclerView 展示待办列表
   - 提供输入框和"添加"按钮添加新待办
   - 点击待办项切换完成状态（completed 取反）
   - 长按待办项删除该项
5. 旋转屏幕验证：列表数据不丢失，无需重新加载

### 提示

- 数据库操作（增删改）必须在子线程，可以用 `ExecutorService`
- 查询返回 LiveData 后，Room 会自动在后台线程执行并在主线程回调
- RecyclerView 的点击和长按事件通过接口回调到 Activity，再调用 ViewModel 方法

### 验收标准

- [ ] 可以添加待办事项，列表实时更新
- [ ] 点击待办项可以切换完成/未完成状态
- [ ] 长按待办项可以删除
- [ ] 旋转屏幕后数据不丢失
- [ ] 代码结构清晰：Entity → DAO → Database → Repository → ViewModel → UI

---

## 练习 2：添加"清空全部"功能（选做）

在上面的项目中添加：
1. 菜单栏（Toolbar 右上角）添加"清空全部"按钮
2. 点击后弹出确认对话框
3. 确认后删除所有待办事项

---

## 提交方式

截图运行效果（添加/切换状态/删除 + 旋转屏幕测试）+ 核心代码（Repository、ViewModel、Activity）发送给我。

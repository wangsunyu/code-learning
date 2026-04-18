# Day 48 课后练习

## 练习 1：在 Java 中调用 Kotlin 工具类（必做）

创建一个 Kotlin 工具类，在 Java Activity 中调用。

### 需求

1. 创建一个 Kotlin 文件 `UserUtils.kt`：
   - `object UserUtils` 单例
   - 方法 `isAdult(age: Int): Boolean` — 判断是否成年
   - 方法 `formatName(first: String, last: String): String` — 格式化姓名
   - 给 `isAdult` 添加 `@JvmStatic` 注解
2. 在 Java 的 `MainActivity` 中调用这两个方法
3. 在布局中显示调用结果

### 提示

- Kotlin 的 `object` 在 Java 中默认通过 `INSTANCE` 访问
- `@JvmStatic` 可以让方法变成 Java 的静态方法
- Kotlin 文件编译后默认类名是 `文件名 + Kt`

### 验收标准

- [ ] Kotlin 工具类正确创建并能在 Java 中调用
- [ ] `isAdult` 能正确判断年龄
- [ ] `formatName` 能正确拼接姓名
- [ ] 结果显示在界面上

---

## 练习 2：对比 Java 和 Kotlin 代码（选做）

将 Day 46 的 `TodoAdapter.java` 重写为 Kotlin 版本 `TodoAdapter.kt`，要求：
1. 使用 Kotlin 语法（val/var、fun、lambda）
2. 保持功能完全一致
3. 对比两个版本的代码行数差异

---

## 提交方式

截图运行效果 + Kotlin 工具类代码 + Java 调用代码发送给我。

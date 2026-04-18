# Day 12 课后练习

## 练习 1：对象属性打印器（必做）

编写一个工具方法 `printObjectInfo(Object obj)`，使用反射打印对象的所有字段名和值。

### 需求

1. 方法签名：`public static void printObjectInfo(Object obj)`
2. 遍历对象的所有字段（包括私有字段）。
3. 打印格式：`字段名 = 值`
4. 如果字段有 `@Column` 注解（自定义注解），打印注解中指定的 `name` 替代字段名。
5. 测试用 `Person` 类：包含 `name`、`age`、`email` 字段，其中 `name` 有 `@Column(name = "user_name")`。

---

## 练习 2：简单对象拷贝器（选做）

编写一个方法 `copy(Object source, Object target)`，将 source 对象中同名字段的值拷贝到 target 对象中。

### 要求

- 只拷贝类型相同的字段。
- 使用反射实现。

---

## 提交方式

将练习 1 的 Java 源代码发送给我。

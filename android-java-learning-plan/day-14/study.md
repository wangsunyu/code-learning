# Day 14（周末项目）：用 Java 写一个简化版 JSON 解析器

## 学习目标

1. 综合运用泛型、反射、集合、字符串处理等 Java 知识。
2. 理解 JSON 数据结构和 Java 对象之间的映射关系。
3. 完成一个可独立运行的命令行 JSON 解析工具。

## 前置知识

- Day 01 ~ Day 13 的全部内容。

---

## 项目需求

实现一个简化版 JSON 解析器 `SimpleJsonParser`，支持以下功能：

1. **解析简单对象**：将 `{"name":"Tom","age":20}` 解析为 `Map<String, Object>`。
2. **解析嵌套对象**：支持 `{"user":{"name":"Tom","age":20}}`。
3. **解析数组**：支持 `{"hobbies":["reading","coding"]}`。
4. **JSON 转 Java 对象**：通过反射将 JSON 映射到指定类型的 Java 对象。

### 不支持的功能（简化）

- 不处理转义字符（如 `\"`）。
- 不处理数字中的小数（只支持整数）。
- 不处理 null、true、false 以外的布尔值。

---

## 类设计参考

### SimpleJsonParser.java

```java
public class SimpleJsonParser {
    // 将 JSON 字符串解析为 Map
    public static Map<String, Object> parse(String json) { ... }

    // 将 Map 转换为指定类型的对象
    public static <T> T toObject(Map<String, Object> map, Class<T> clazz) { ... }
}
```

### 解析思路

1. 去掉首尾大括号。
2. 按逗号分割顶层键值对（注意嵌套对象和数组中的逗号不能简单分割）。
3. 对每个键值对，按第一个冒号分割为 key 和 value。
4. 根据 value 的类型（字符串、数字、对象、数组）分别处理。

---

## 完整参考实现

参考实现位于 `examples/weekly-demo/` 目录下，包含：
- `SimpleJsonParser.java`
- `Person.java`
- `JsonParserApp.java`

你可以先**不看参考代码**，自己尝试实现，遇到困难再对照。

---

## 测试用例

```java
String json1 = "{\"name\":\"Tom\",\"age\":20}";
String json2 = "{\"user\":{\"name\":\"Tom\",\"age\":20}}";
String json3 = "{\"names\":[\"Tom\",\"Jerry\"]}";
```

---

## 常见坑点

1. **字符串值中包含冒号或逗号**：分割时要先判断是否在字符串内。
2. **嵌套对象的递归处理**：解析对象值时需要递归调用解析方法。
3. **数组元素的解析**：数组中的每个元素可能是字符串、数字或对象。
4. **trim 时去掉空格但保留字符串内的空格**：`"Tom Cat"` 不能变成 `"TomCat"`。
5. **反射创建对象时找不到构造器**：确保类有无参构造器。

---

## 今日作业

见 `exercises.md`。

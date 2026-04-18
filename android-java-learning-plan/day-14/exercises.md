# Day 14（Week 2 周末项目）作业：简化版 JSON 解析器

## 作业要求

独立完成一个简化版 JSON 解析器。

### 功能需求（必须实现）

1. **解析简单 JSON 对象**
   - 输入：`{"name":"Tom","age":20}`
   - 输出：`Map<String, Object>`，其中 `name` 对应 `"Tom"`，`age` 对应 `20`

2. **支持嵌套对象**
   - 输入：`{"user":{"name":"Tom","age":20}}`
   - 输出：外层 Map 的 `user` 值是一个内层 `Map<String, Object>`

3. **支持数组**
   - 输入：`{"hobbies":["reading","coding"]}`
   - 输出：`hobbies` 的值是一个 `List<Object>`

4. **JSON 转 Java 对象**
   - 定义 `Person` 类（含 `name` 和 `age` 字段）。
   - 提供方法 `toObject(Map<String, Object> map, Class<T> clazz)`，通过反射将 Map 转为对象。

### 技术要求

- [ ] 至少使用 3 个类：`SimpleJsonParser`、`Person`、`JsonParserApp`
- [ ] 使用 `Map` 和 `List` 存储解析结果
- [ ] 使用反射将 Map 转为对象
- [ ] 命令行程序，在 `main` 中测试至少 3 个用例

### 提交方式

将你写好的 Java 源文件打包发送给我（或直接粘贴代码），我会运行测试并给出评分。

---

## 扩展挑战（选做，+10 分）

1. **支持基本类型自动转换**：`{"age":"20"}` 能正确转为 `int` 类型的 `20`。
2. **支持列表转对象数组**：`[{"name":"Tom"},{"name":"Jerry"}]` 能解析为 `List<Person>`。

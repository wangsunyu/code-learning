# Day 06 课后练习

## 练习 1：单词频率统计器（必做）

编写一个程序，统计一段文本中每个单词出现的次数。

### 需求

1. 给定一段英文文本（如 `"hello world hello java world hello"`）。
2. 将文本按空格分割成单词。
3. 使用 `HashMap<String, Integer>` 统计每个单词出现的次数。
4. 按出现次数从高到低排序输出。

### 示例

```
hello: 3
world: 2
java: 1
```

### 提示

- 可以用 `Map.Entry<String, Integer>` 存入 `List`，然后用 `Collections.sort()` 排序。
- 比较器写法：`Collections.sort(list, (a, b) -> b.getValue() - a.getValue());`

---

## 练习 2：去除重复元素并保持顺序（选做）

给定一个 `List<String>`，要求：
1. 去除重复元素。
2. 保持原列表中的出现顺序。

### 要求

- 不能使用 `HashSet`（因为它不保证顺序）。
- 使用 `LinkedHashSet` 实现，或者手写遍历逻辑。

---

## 提交方式

将练习 1 的 Java 源代码发送给我。

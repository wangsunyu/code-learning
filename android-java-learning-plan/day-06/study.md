# Day 06：集合框架 — List、Set、Map 及常用实现

## 学习目标

1. 掌握 Java 集合框架的核心接口和常用实现类。
2. 理解 `ArrayList`、`LinkedList`、`HashMap` 的基本用法和适用场景。
3. 能在实际开发中选择合适的集合类型。

## 前置知识

- Day 01 ~ Day 05 的内容。

---

## 1. 集合框架概览

Java 集合框架（Java Collections Framework）位于 `java.util` 包下，核心接口有三类：
- **List**：有序、可重复
- **Set**：无序、不可重复
- **Map**：键值对（Key-Value）

### 继承关系简图

```
Collection
├── List
│   ├── ArrayList
│   └── LinkedList
├── Set
│   ├── HashSet
│   └── TreeSet
└── Queue
    └── LinkedList

Map
├── HashMap
└── TreeMap
```

---

## 2. List

List 是有序集合，允许元素重复，可以通过索引访问。

### 2.1 ArrayList

基于动态数组实现，查询快、增删慢（中间位置）。

```java
import java.util.ArrayList;
import java.util.List;

List<String> names = new ArrayList<>();
names.add("Alice");
names.add("Bob");
names.add(1, "Charlie");  // 在索引 1 处插入

System.out.println(names.get(0));  // Alice
System.out.println(names.size());  // 3
names.remove("Bob");
```

### 2.2 LinkedList

基于双向链表实现，增删快、查询慢。

```java
List<String> names = new LinkedList<>();
```

### 对比速查

| 特性 | ArrayList | LinkedList |
|------|-----------|------------|
| 底层结构 | 数组 | 双向链表 |
| 随机访问 | O(1) | O(n) |
| 尾部插入 | O(1) 均摊 | O(1) |
| 中间插入 | O(n) | O(1) |
| 内存占用 | 较少 | 较多（每个节点存前后指针） |

**Android 开发中 90% 的场景用 `ArrayList`**。

---

## 3. Set

Set 是不允许重复元素的集合。

### 3.1 HashSet

基于 `HashMap` 实现，元素无序，去重依赖 `hashCode()` 和 `equals()`。

```java
import java.util.HashSet;
import java.util.Set;

Set<String> tags = new HashSet<>();
tags.add("java");
tags.add("android");
tags.add("java");  // 重复，不会添加
System.out.println(tags.size());  // 2
```

### 3.2 TreeSet

基于红黑树实现，元素会自动排序。

```java
Set<Integer> numbers = new TreeSet<>();
numbers.add(3);
numbers.add(1);
numbers.add(2);
System.out.println(numbers);  // [1, 2, 3]
```

---

## 4. Map

Map 存储键值对，Key 不能重复，Value 可以重复。

### 4.1 HashMap

最常用的 Map 实现，查询、插入、删除都是 O(1) 均摊。

```java
import java.util.HashMap;
import java.util.Map;

Map<String, Integer> scores = new HashMap<>();
scores.put("Alice", 90);
scores.put("Bob", 85);
scores.put("Alice", 95);  // 覆盖原值

System.out.println(scores.get("Alice"));  // 95
System.out.println(scores.containsKey("Bob"));  // true
scores.remove("Bob");

// 遍历
for (Map.Entry<String, Integer> entry : scores.entrySet()) {
    System.out.println(entry.getKey() + ": " + entry.getValue());
}
```

### 4.2 常用方法速查

```java
map.put(key, value);      // 添加/覆盖
map.get(key);             // 获取，不存在返回 null
map.containsKey(key);     // 是否包含某 key
map.remove(key);          // 删除
map.size();               // 元素个数
map.isEmpty();            // 是否为空
map.keySet();             // 获取所有 key
map.values();             // 获取所有 value
```

### 对比速查

| 概念 | Java | Swift | JavaScript |
|------|------|-------|------------|
| 动态数组 | `ArrayList<T>` | `[T]`（Array） | `Array` |
| 键值对 | `HashMap<K, V>` | `[K: V]`（Dictionary） | `Map` / `Object` |
| 去重集合 | `HashSet<T>` | `Set<T>` | `Set` |

---

## 5. 集合工具类

### 5.1 `Collections` 类

```java
import java.util.Collections;

List<Integer> list = new ArrayList<>();
list.add(3);
list.add(1);
list.add(2);

Collections.sort(list);              // 排序
Collections.reverse(list);           // 反转
Collections.max(list);               // 最大值
Collections.min(list);               // 最小值
Collections.shuffle(list);           // 随机打乱
```

### 5.2 `Arrays.asList()`

快速创建固定大小的 List：

```java
List<String> list = Arrays.asList("a", "b", "c");
// 注意：这个 List 不能 add/remove，底层是固定大小数组！
```

如果需要可变 List：

```java
List<String> list = new ArrayList<>(Arrays.asList("a", "b", "c"));
```

---

## 6. 完整示例：学生成绩管理系统

这个示例展示了 `ArrayList`、`HashMap` 和 `Collections` 的综合运用。

文件路径：`examples/StudentScoreManager.java`

```java
import java.util.*;

public class StudentScoreManager {
    public static void main(String[] args) {
        Map<String, List<Integer>> scoreMap = new HashMap<>();

        addScore(scoreMap, "Alice", 85);
        addScore(scoreMap, "Alice", 90);
        addScore(scoreMap, "Bob", 78);
        addScore(scoreMap, "Bob", 82);
        addScore(scoreMap, "Charlie", 95);

        for (String name : scoreMap.keySet()) {
            List<Integer> scores = scoreMap.get(name);
            double avg = calculateAverage(scores);
            System.out.println(name + " 的平均分: " + String.format("%.2f", avg));
        }

        System.out.println("\n所有学生: " + scoreMap.keySet());
    }

    public static void addScore(Map<String, List<Integer>> map, String name, int score) {
        if (!map.containsKey(name)) {
            map.put(name, new ArrayList<>());
        }
        map.get(name).add(score);
    }

    public static double calculateAverage(List<Integer> scores) {
        int sum = 0;
        for (int score : scores) {
            sum += score;
        }
        return scores.isEmpty() ? 0 : (double) sum / scores.size();
    }
}
```

---

## 7. 常见坑点

1. **`Arrays.asList()` 返回的 List 不能增删**：底层是固定大小的数组视图。
2. **`HashMap` 的 Key 为自定义对象时没有重写 `hashCode()` 和 `equals()`**：会导致"相同内容"的对象被视为不同 Key。
3. **`List` 遍历时删除元素**：用 `for-each` 删除会抛出 `ConcurrentModificationException`，应使用 `Iterator`。
4. **`Map.get()` 返回 `null`**：如果 Key 不存在，不会抛异常，而是返回 `null`。对基本类型拆箱时要小心 NPE。
5. **`ArrayList` 初始容量**：大量数据时预先指定容量（`new ArrayList<>(1000)`）可以减少扩容开销。

---

## 8. 今日作业

见 `exercises.md`。

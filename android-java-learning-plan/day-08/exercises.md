# Day 08 课后练习

## 练习 1：泛型容器 Pair（必做）

设计一个泛型类 `Pair<K, V>`，可以存储一对键值。

### 需求

1. 字段：`key`（类型 `K`）、`value`（类型 `V`）。
2. 构造器：`Pair(K key, V value)`。
3. 方法：`getKey()`、`getValue()`、`setValue(V value)`、`toString()` 返回 `"(key, value)"`。
4. 在 `main` 中创建：
   - `Pair<String, Integer>` 存储姓名和年龄
   - `Pair<Integer, String>` 存储学号和班级
   - 打印它们

---

## 练习 2：泛型方法查找最大值（选做）

写一个泛型方法 `findMax(T[] array, Comparator<T> comparator)`，返回数组中按比较器判断的最大值。

### 提示

- `Comparator<T>` 是 Java 标准接口，有 `int compare(T o1, T o2)` 方法。
- 可以传入 `String::compareTo` 或自定义 lambda 比较器。

---

## 提交方式

将练习 1 的 Java 源代码发送给我。

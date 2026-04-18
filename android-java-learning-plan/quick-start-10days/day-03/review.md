# 第三天作业批改标准

## 评分维度
| 维度 | 权重 |
|------|------|
| 集合理解 | 35% |
| 泛型应用 | 30% |
| 源码分析 | 35% |

## 逐题讲解

### 练习 1
- **尾部追加**：两者差距不大，ArrayList 均摊 O(1)，LinkedList 也是 O(1)。
- **头部插入**：LinkedList O(1) 完胜，ArrayList 需要整体后移，O(n)。
- **随机访问**：ArrayList O(1) 完胜，LinkedList 需要遍历，O(n)。

### 练习 2
```java
class LRUCache<K, V> extends LinkedHashMap<K, V> {
    private final int capacity;
    LRUCache(int capacity) {
        super(capacity, 0.75f, true);
        this.capacity = capacity;
    }
    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > capacity;
    }
}
```

### 练习 3
```java
public static <T> void swap(List<T> list, int i, int j) {
    T tmp = list.get(i);
    list.set(i, list.get(j));
    list.set(j, tmp);
}

public static <T> void copyTo(List<? extends T> src, List<? super T> dst) {
    dst.addAll(src);
}
```

### 练习 4
输出 `null`。`Person` 放入 `HashMap` 后修改了 `age`（假设 `hashCode` 依赖 `age`），导致 `hashCode` 变化，`get()` 时计算的新 hash 与存储位置不匹配。
**教训**：作为 `HashMap` key 的对象必须是不可变的。

### 练习 5
1. 高 16 位与低 16 位异或是为了将 hashCode 的高位信息混合到低位，减少低位的冲突，因为 `table` 索引计算只使用了低位（`hash & (n-1)`）。
2. 链表长度达到 **8** 时转红黑树，前提是 `table.length >= 64`。若 table 长度不足 64，优先扩容而非转树。
3. `resize()` 中，旧数组元素按 `(hash & oldCap) == 0` 分为两组：为 0 的保持原位，为 1 的迁移到 `j + oldCap` 位置。这一优化使得 rehash 不需要重新计算模运算。

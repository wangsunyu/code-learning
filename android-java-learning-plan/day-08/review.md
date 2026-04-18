# Day 08 习题讲解与评分标准

## 评分维度（练习 1：Pair 类）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能正确性 | 50% | 泛型类定义、方法实现是否正确 |
| 泛型使用 | 30% | 是否正确声明和使用泛型参数 |
| 代码规范 | 20% | 命名、格式、toString |

---

## 练习 1 参考答案

```java
public class Pair<K, V> {
    private K key;
    private V value;

    public Pair(K key, V value) {
        this.key = key;
        this.value = value;
    }

    public K getKey() {
        return key;
    }

    public V getValue() {
        return value;
    }

    public void setValue(V value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return "(" + key + ", " + value + ")";
    }

    public static void main(String[] args) {
        Pair<String, Integer> person = new Pair<>("Alice", 25);
        Pair<Integer, String> student = new Pair<>(2024001, "计算机1班");

        System.out.println(person);
        System.out.println(student);
    }
}
```

---

## 练习 2 参考答案

```java
import java.util.Comparator;

public class MaxFinder {
    public static <T> T findMax(T[] array, Comparator<T> comparator) {
        if (array == null || array.length == 0) {
            return null;
        }
        T max = array[0];
        for (int i = 1; i < array.length; i++) {
            if (comparator.compare(array[i], max) > 0) {
                max = array[i];
            }
        }
        return max;
    }

    public static void main(String[] args) {
        String[] names = {"Charlie", "Alice", "Bob"};
        String max = findMax(names, String::compareTo);
        System.out.println("最大值: " + max);
    }
}
```

---

## 常见错误提醒

1. **泛型参数写在方法上而非类上**：类级别的泛型参数声明在类名后。
2. **`toString` 没有 `@Override`**：虽然不影响运行，但建议加上。
3. **`Pair` 实例化时省略了类型参数**：`new Pair("a", 1)` 是裸类型，应写 `new Pair<>("a", 1)`。
4. **通配符 `?` 误用**：初学者常把 `?` 当成泛型参数名，其实它是通配符不是类型名。

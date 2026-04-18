# Day 06 习题讲解与评分标准

## 评分维度（练习 1：单词频率统计器）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能正确性 | 50% | 分词、统计、排序是否正确 |
| 代码结构 | 30% | 集合选择是否合理，逻辑是否清晰 |
| 边界处理 | 20% | 空文本、只有一个单词等情况 |

---

## 练习 1 参考答案

```java
import java.util.*;

public class WordFrequencyCounter {
    public static void main(String[] args) {
        String text = "hello world hello java world hello";
        Map<String, Integer> frequencyMap = countWords(text);

        // 按频率排序
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(frequencyMap.entrySet());
        Collections.sort(entries, (a, b) -> b.getValue() - a.getValue());

        for (Map.Entry<String, Integer> entry : entries) {
            System.out.println(entry.getKey() + ": " + entry.getValue());
        }
    }

    public static Map<String, Integer> countWords(String text) {
        Map<String, Integer> map = new HashMap<>();
        if (text == null || text.isEmpty()) {
            return map;
        }

        String[] words = text.split(" ");
        for (String word : words) {
            word = word.trim().toLowerCase();
            if (word.isEmpty()) continue;
            map.put(word, map.getOrDefault(word, 0) + 1);
        }
        return map;
    }
}
```

---

## 练习 2 参考答案

```java
import java.util.*;

public class DeduplicationDemo {
    public static void main(String[] args) {
        List<String> list = Arrays.asList("a", "b", "a", "c", "b", "d");
        List<String> result = removeDuplicates(list);
        System.out.println(result);  // [a, b, c, d]
    }

    public static List<String> removeDuplicates(List<String> list) {
        return new ArrayList<>(new LinkedHashSet<>(list));
    }
}
```

---

## 常见错误提醒

1. **`split` 后没有 trim 和过滤空字符串**：多个连续空格会产生空字符串元素。
2. **`map.get(word)` 返回 `null` 时直接 `+ 1`**：第一次出现的单词会 NPE。应使用 `getOrDefault(word, 0)` 或先 `containsKey` 判断。
3. **排序比较器写反**：`a.getValue() - b.getValue()` 是升序，题目要求降序。
4. **用 `HashSet` 去重但丢失了顺序**：`HashSet` 不保证插入顺序，应使用 `LinkedHashSet`。
5. **`Collections.sort()` 和 `List.sort()` 混淆**：两者都可以，`List.sort()` 是 Java 8 引入的方法。

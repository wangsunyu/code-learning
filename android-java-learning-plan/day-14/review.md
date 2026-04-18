# Day 14 评分标准与参考答案

## 评分维度（满分 100 分 + 扩展 10 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 功能完整性 | 40% | 4 个核心功能是否全部正确实现 |
| 代码结构 | 25% | 类的划分、递归处理是否合理 |
| 边界处理 | 20% | 嵌套、数组、空值等是否处理 |
| 代码规范 | 15% | 命名、注释、异常处理 |
| 扩展加分 | +10 | 类型自动转换、对象数组解析 |

---

## 参考答案

### SimpleJsonParser.java

```java
import java.lang.reflect.Field;
import java.util.*;

public class SimpleJsonParser {

    public static Map<String, Object> parse(String json) {
        json = json.trim();
        if (!json.startsWith("{") || !json.endsWith("}")) {
            throw new IllegalArgumentException("Invalid JSON object");
        }
        json = json.substring(1, json.length() - 1).trim();
        return parseObjectContent(json);
    }

    private static Map<String, Object> parseObjectContent(String content) {
        Map<String, Object> result = new HashMap<>();
        if (content.isEmpty()) return result;

        List<String> pairs = splitTopLevel(content, ',');
        for (String pair : pairs) {
            pair = pair.trim();
            int colonIndex = pair.indexOf(':');
            if (colonIndex == -1) continue;

            String key = extractString(pair.substring(0, colonIndex).trim());
            String valueStr = pair.substring(colonIndex + 1).trim();
            result.put(key, parseValue(valueStr));
        }
        return result;
    }

    private static Object parseValue(String value) {
        value = value.trim();
        if (value.startsWith("\"") && value.endsWith("\"")) {
            return extractString(value);
        }
        if (value.startsWith("{") && value.endsWith("}")) {
            return parseObjectContent(value.substring(1, value.length() - 1).trim());
        }
        if (value.startsWith("[") && value.endsWith("]")) {
            return parseArray(value.substring(1, value.length() - 1).trim());
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return value;
        }
    }

    private static List<Object> parseArray(String content) {
        List<Object> result = new ArrayList<>();
        if (content.isEmpty()) return result;

        List<String> items = splitTopLevel(content, ',');
        for (String item : items) {
            result.add(parseValue(item.trim()));
        }
        return result;
    }

    private static String extractString(String str) {
        if (str.startsWith("\"") && str.endsWith("\"")) {
            return str.substring(1, str.length() - 1);
        }
        return str;
    }

    private static List<String> splitTopLevel(String content, char delimiter) {
        List<String> result = new ArrayList<>();
        int depth = 0;
        boolean inString = false;
        StringBuilder current = new StringBuilder();

        for (char c : content.toCharArray()) {
            if (c == '"') {
                inString = !inString;
            }
            if (!inString) {
                if (c == '{' || c == '[') depth++;
                if (c == '}' || c == ']') depth--;
                if (c == delimiter && depth == 0) {
                    result.add(current.toString());
                    current = new StringBuilder();
                    continue;
                }
            }
            current.append(c);
        }
        if (current.length() > 0) {
            result.add(current.toString());
        }
        return result;
    }

    public static <T> T toObject(Map<String, Object> map, Class<T> clazz) {
        try {
            T instance = clazz.getDeclaredConstructor().newInstance();
            for (Field field : clazz.getDeclaredFields()) {
                field.setAccessible(true);
                if (map.containsKey(field.getName())) {
                    Object value = map.get(field.getName());
                    if (field.getType() == int.class || field.getType() == Integer.class) {
                        field.set(instance, Integer.parseInt(String.valueOf(value)));
                    } else {
                        field.set(instance, value);
                    }
                }
            }
            return instance;
        } catch (Exception e) {
            throw new RuntimeException("Failed to convert map to object", e);
        }
    }
}
```

### Person.java

```java
public class Person {
    private String name;
    private int age;

    public Person() {}

    @Override
    public String toString() {
        return "Person{name='" + name + "', age=" + age + "}";
    }
}
```

### JsonParserApp.java

```java
import java.util.Map;

public class JsonParserApp {
    public static void main(String[] args) {
        String json1 = "{\"name\":\"Tom\",\"age\":20}";
        Map<String, Object> map1 = SimpleJsonParser.parse(json1);
        System.out.println("Map: " + map1);

        Person person = SimpleJsonParser.toObject(map1, Person.class);
        System.out.println("Object: " + person);

        String json2 = "{\"user\":{\"name\":\"Tom\",\"age\":20}}";
        Map<String, Object> map2 = SimpleJsonParser.parse(json2);
        System.out.println("Nested: " + map2);

        String json3 = "{\"hobbies\":[\"reading\",\"coding\"]}";
        Map<String, Object> map3 = SimpleJsonParser.parse(json3);
        System.out.println("Array: " + map3);
    }
}
```

---

## 常见错误提醒

1. **简单按逗号分割**：嵌套对象中的逗号会被错误分割，需要用深度计数。
2. **没有处理引号内的冒号**：字符串值中的冒号不应作为键值对分隔符。
3. **递归深度没有限制**：恶意深层嵌套可能导致栈溢出。
4. **反射字段类型不匹配**：`Map` 中存的是 `String`，但字段是 `int`，需要转换。
5. **没有无参构造器**：反射 `newInstance()` 需要类有无参构造器。

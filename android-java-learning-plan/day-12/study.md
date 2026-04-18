# Day 12：注解与反射入门

## 学习目标

1. 理解注解的基本概念和常见内置注解。
2. 了解反射的基本用法：获取类信息、创建对象、调用方法。
3. 为后续学习 Gson、Retrofit、Room 的注解使用做铺垫。

## 前置知识

- Day 01 ~ Day 11 的全部内容。

---

## 1. 注解（Annotation）

注解是附加在代码上的元数据，编译器或运行时工具可以读取它们。

### 1.1 常见内置注解

```java
@Override          // 表示方法重写父类方法
@Deprecated       // 表示方法已废弃，不建议使用
@SuppressWarnings // 抑制编译器警告
@FunctionalInterface // 标记函数式接口
```

### 1.2 自定义注解

```java
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)  // 注解保留到运行时
public @interface MyAnnotation {
    String value();      // 必需参数
    int priority() default 0;  // 可选参数，有默认值
}
```

使用：

```java
@MyAnnotation(value = "test", priority = 1)
public class MyClass {
}
```

### 1.3 RetentionPolicy

- `SOURCE`：只在源码中保留，编译后丢弃（如 `@Override`）。
- `CLASS`：保留到字节码中，运行时不可见（默认）。
- `RUNTIME`：保留到运行时，可以通过反射读取。

---

## 2. 反射（Reflection）

反射允许程序在运行时检查类、方法、字段的信息，并动态调用它们。

### 2.1 获取 Class 对象

```java
// 方式1
Class<?> clazz = String.class;

// 方式2
String s = "hello";
Class<?> clazz = s.getClass();

// 方式3
Class<?> clazz = Class.forName("java.lang.String");
```

### 2.2 创建对象

```java
Class<?> clazz = Class.forName("com.example.Person");
Object obj = clazz.newInstance();  // 调用无参构造器（已废弃）

// 推荐方式
Constructor<?> constructor = clazz.getConstructor(String.class, int.class);
Object obj = constructor.newInstance("Alice", 25);
```

### 2.3 获取方法并调用

```java
Class<?> clazz = obj.getClass();
Method method = clazz.getMethod("sayHello");
method.invoke(obj);

// 调用带参数的方法
Method method2 = clazz.getMethod("greet", String.class);
method2.invoke(obj, "World");
```

### 2.4 获取字段

```java
Field field = clazz.getDeclaredField("name");
field.setAccessible(true);  // 访问私有字段
field.set(obj, "Bob");
String name = (String) field.get(obj);
```

---

## 3. 反射 + 注解 综合示例

这是 Gson 库的核心思路：通过反射读取字段，通过注解指定序列化名。

文件路径：`examples/SimpleJsonMapper.java`

```java
import java.lang.annotation.*;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

@Retention(RetentionPolicy.RUNTIME)
@interface JsonField {
    String name();
}

class User {
    @JsonField(name = "user_name")
    private String name;

    @JsonField(name = "user_age")
    private int age;

    public User(String name, int age) {
        this.name = name;
        this.age = age;
    }
}

public class SimpleJsonMapper {

    public static String toJson(Object obj) throws IllegalAccessException {
        Class<?> clazz = obj.getClass();
        Map<String, Object> map = new HashMap<>();

        for (Field field : clazz.getDeclaredFields()) {
            JsonField annotation = field.getAnnotation(JsonField.class);
            if (annotation != null) {
                field.setAccessible(true);
                map.put(annotation.name(), field.get(obj));
            }
        }

        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) sb.append(", ");
            first = false;
            sb.append("\"").append(entry.getKey()).append("\": ");
            if (entry.getValue() instanceof String) {
                sb.append("\"").append(entry.getValue()).append("\"");
            } else {
                sb.append(entry.getValue());
            }
        }
        sb.append("}");
        return sb.toString();
    }

    public static void main(String[] args) throws IllegalAccessException {
        User user = new User("Alice", 25);
        String json = toJson(user);
        System.out.println(json);  // {"user_name": "Alice", "user_age": 25}
    }
}
```

---

## 4. 常见坑点

1. **反射性能较低**：反射调用比直接调用慢 10~100 倍。在热路径上避免频繁使用。
2. **`setAccessible(true)` 可能受安全限制**：某些环境下（如 Android 9+ 的 Hidden API）可能失效。
3. **字段名与实际序列化名不一致**：通过注解映射可以解决这个问题（如 Gson 的 `@SerializedName`）。
4. **泛型擦除导致类型丢失**：`List<String>` 在运行时只能看到 `List`，看不到 `String`。
5. **反射破坏了封装**：可以访问私有成员，应谨慎使用。

---

## 5. 今日作业

见 `exercises.md`。

# Day 12 习题讲解与评分标准

## 评分维度（练习 1：对象属性打印器）

| 维度 | 权重 | 说明 |
|------|------|------|
| 反射使用 | 40% | 是否正确获取字段、设置可访问 |
| 注解读取 | 30% | 是否正确读取 `@Column` 注解 |
| 输出格式 | 20% | 格式是否正确、是否处理了各种类型 |
| 代码规范 | 10% | 异常处理、命名 |

---

## 练习 1 参考答案

```java
import java.lang.annotation.*;
import java.lang.reflect.Field;

@Retention(RetentionPolicy.RUNTIME)
@interface Column {
    String name();
}

class Person {
    @Column(name = "user_name")
    private String name;

    private int age;
    private String email;

    public Person(String name, int age, String email) {
        this.name = name;
        this.age = age;
        this.email = email;
    }
}

public class ObjectPrinter {
    public static void printObjectInfo(Object obj) {
        Class<?> clazz = obj.getClass();
        System.out.println("对象类型: " + clazz.getSimpleName());

        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            try {
                String displayName = field.getName();
                Column column = field.getAnnotation(Column.class);
                if (column != null) {
                    displayName = column.name();
                }
                System.out.println(displayName + " = " + field.get(obj));
            } catch (IllegalAccessException e) {
                e.printStackTrace();
            }
        }
    }

    public static void main(String[] args) {
        Person p = new Person("Alice", 25, "alice@example.com");
        printObjectInfo(p);
    }
}
```

---

## 练习 2 参考答案

```java
import java.lang.reflect.Field;

public class ObjectCopier {
    public static void copy(Object source, Object target) {
        Class<?> sourceClass = source.getClass();
        Class<?> targetClass = target.getClass();

        for (Field sourceField : sourceClass.getDeclaredFields()) {
            sourceField.setAccessible(true);
            try {
                Field targetField = targetClass.getDeclaredField(sourceField.getName());
                if (targetField.getType() == sourceField.getType()) {
                    targetField.setAccessible(true);
                    targetField.set(target, sourceField.get(source));
                }
            } catch (NoSuchFieldException | IllegalAccessException e) {
                // 目标类没有该字段，跳过
            }
        }
    }
}
```

---

## 常见错误提醒

1. **没有 `setAccessible(true)`**：访问私有字段会抛出 `IllegalAccessException`。
2. **没有处理 `getDeclaredFields` 只返回当前类的字段**：如果要获取父类字段，需要递归调用 `getSuperclass()`。
3. **注解没有 `@Retention(RUNTIME)`**：运行时反射读取不到注解。
4. **字段类型比较用 `==`**：基本类型和包装类型不同，比如 `int` 和 `Integer`。
5. **反射异常没有处理**：`NoSuchFieldException`、`IllegalAccessException` 等必须捕获或抛出。

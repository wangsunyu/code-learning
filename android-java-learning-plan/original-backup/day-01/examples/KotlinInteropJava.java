package com.example.day01;

import androidx.annotation.Nullable;
import java.util.List;

/**
 * 演示从 Java 调用 Kotlin 编译后的字节码。
 *
 * Kotlin object -> 静态字段 INSTANCE。
 * Kotlin data class -> componentN 访问器、copy、生成的 equals/hashCode。
 * Kotlin 可空类型 -> @Nullable 注解（需启用 kotlinc 注解生成）。
 */
public final class KotlinInteropJava {

    /** 模拟 Kotlin object 编译后的结果 */
    public static final class KotlinObject {
        public static final KotlinObject INSTANCE = new KotlinObject();
        private KotlinObject() {}
        public String greet(@Nullable String name) {
            return name == null ? "Hello" : "Hello, " + name;
        }
    }

    /** 模拟 Kotlin data class 编译后的结果 */
    public static final class UserDto {
        private final String name;
        private final int age;
        private final List<String> roles;

        public UserDto(String name, int age, List<String> roles) {
            this.name = name;
            this.age = age;
            this.roles = List.copyOf(roles);
        }

        public String getName() { return name; }
        public int getAge() { return age; }
        public List<String> getRoles() { return roles; }

        /** Kotlin data class 会暴露 componentN() 方法 */
        public String component1() { return name; }
        public int component2() { return age; }
        public List<String> component3() { return roles; }

        public UserDto copy(String name, int age, List<String> roles) {
            return new UserDto(name, age, roles);
        }
    }

    public static void consumeKotlinApis() {
        // 调用 Kotlin object
        String greeting = KotlinObject.INSTANCE.greet(null);

        // 通过 componentN 解构（Kotlin 编译器底层行为）
        UserDto user = new UserDto("Ada", 36, List.of("admin", "dev"));
        String n = user.component1();
        int a = user.component2();

        // 注意：Kotlin inline 函数在字节码中不存在，Java 无法调用
        System.out.println(greeting + " " + n + " " + a);
    }
}

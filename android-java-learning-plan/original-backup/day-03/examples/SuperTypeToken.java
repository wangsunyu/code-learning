package com.example.day03;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;

/**
 * 通过匿名子类在运行时捕获泛型类型参数。
 * 编译器会在匿名类的 Signature 属性中保留实际类型参数，
 * 从而可以通过 getGenericSuperclass() 读取。
 */
public abstract class SuperTypeToken<T> {
    private final Type type;

    protected SuperTypeToken() {
        ParameterizedType superClass = (ParameterizedType) getClass().getGenericSuperclass();
        this.type = superClass.getActualTypeArguments()[0];
    }

    public final Type getType() {
        return type;
    }

    public static void demonstrate() {
        SuperTypeToken<List<String>> token = new SuperTypeToken<List<String>>() {};
        // 输出: java.util.List<java.lang.String>
        System.out.println(token.getType());
    }
}

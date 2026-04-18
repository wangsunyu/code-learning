package com.example.day41;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 用于标记需要登录才能访问的页面。
 *
 * 使用方式：
 * 在 Activity 类上添加 @RequireLogin，LoginInterceptor 会在运行期通过反射检查该注解。
 * 注意：Retention 必须为 RUNTIME，否则运行期无法读取。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireLogin {
}

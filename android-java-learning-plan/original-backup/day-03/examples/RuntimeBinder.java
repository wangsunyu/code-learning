package com.example.day03;

import android.app.Activity;
import android.view.View;

/**
 * 运行时绑定器：通过 Class.forName 查找 APT 生成的 ViewBinding 类并实例化。
 * 这是 ButterKnife 风格“编译期生成 + 运行时轻量反射”的核心模式。
 */
public final class RuntimeBinder {

    private RuntimeBinder() {}

    public static void bind(Activity target) {
        String clsName = target.getClass().getName() + "_ViewBinding";
        try {
            Class<?> bindingClass = Class.forName(clsName);
            bindingClass.getConstructor(target.getClass(), View.class)
                    .newInstance(target, target.getWindow().getDecorView());
        } catch (Exception e) {
            throw new RuntimeException("Unable to bind views for " + target.getClass().getName(), e);
        }
    }
}

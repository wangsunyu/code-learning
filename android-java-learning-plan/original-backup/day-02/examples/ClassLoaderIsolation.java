package com.example.day02;

import dalvik.system.DexClassLoader;

/**
 * 演示两个 DexClassLoader 加载同一类会产生不兼容的 Class 对象。
 *
 * Android 中类的唯一标识是 (name + defining ClassLoader)。
 * 这是插件化框架中 ClassCastException 的根源。
 */
public final class ClassLoaderIsolation {

    public static void demonstrate(String apkPath, String optimizedDir) throws Exception {
        ClassLoader parent = ClassLoaderIsolation.class.getClassLoader();

        DexClassLoader loader1 = new DexClassLoader(apkPath, optimizedDir, null, parent);
        DexClassLoader loader2 = new DexClassLoader(apkPath, optimizedDir, null, parent);

        Class<?> c1 = loader1.loadClass("com.example.PluginInterface");
        Class<?> c2 = loader2.loadClass("com.example.PluginInterface");

        if (c1.equals(c2)) {
            throw new AssertionError("Classes should not be equal across loaders");
        }

        Object instance1 = c1.getDeclaredConstructor().newInstance();
        try {
            Object casted = c2.cast(instance1);
            throw new AssertionError("Cast should have failed but got " + casted);
        } catch (ClassCastException expected) {
            // 预期行为：instance1 绑定 loader1，无法转换为 loader2 的类
        }
    }

    /**
     * 安全跨边界调用：仅使用反射，参数和返回值限定为基本类型、String 或 Bundle。
     */
    public static Object invokeAcrossBoundary(
            DexClassLoader targetLoader,
            String className,
            String methodName,
            Object... args
    ) throws Exception {
        Class<?> clazz = targetLoader.loadClass(className);
        for (var method : clazz.getDeclaredMethods()) {
            if (method.getName().equals(methodName) && method.getParameterCount() == args.length) {
                Object instance = clazz.getDeclaredConstructor().newInstance();
                return method.invoke(instance, args);
            }
        }
        throw new NoSuchMethodException(methodName);
    }
}

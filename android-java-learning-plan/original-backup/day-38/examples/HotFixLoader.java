package com.example.day38;

import android.content.Context;
import dalvik.system.BaseDexClassLoader;
import dalvik.system.DexClassLoader;
import java.io.File;
import java.lang.reflect.Array;
import java.lang.reflect.Field;

/**
 * 极简热修复加载器。
 * 通过反射将补丁 DEX 的 dexElements 插入到应用 PathClassLoader 的最前面，
 * 利用 findClass 的顺序优先特性实现类替换。
 */
public class HotFixLoader {

    public static void install(Context context, File patchDex) throws Exception {
        if (patchDex == null || !patchDex.exists()) {
            throw new IllegalArgumentException("patchDex does not exist");
        }

        ClassLoader appLoader = context.getClassLoader();
        Object appPathList = getField(appLoader, BaseDexClassLoader.class, "pathList");
        Object[] appElements = (Object[]) getField(appPathList, "dexElements");

        File optDir = context.getDir("opt", Context.MODE_PRIVATE);
        DexClassLoader patchLoader = new DexClassLoader(
                patchDex.getAbsolutePath(),
                optDir.getAbsolutePath(),
                null,
                appLoader
        );
        Object patchPathList = getField(patchLoader, BaseDexClassLoader.class, "pathList");
        Object[] patchElements = (Object[]) getField(patchPathList, "dexElements");

        Object[] merged = (Object[]) Array.newInstance(
                appElements.getClass().getComponentType(),
                appElements.length + patchElements.length
        );
        System.arraycopy(patchElements, 0, merged, 0, patchElements.length);
        System.arraycopy(appElements, 0, merged, patchElements.length, appElements.length);

        setField(appPathList, "dexElements", merged);
    }

    private static Object getField(Object object, String fieldName) throws Exception {
        return getField(object, object.getClass(), fieldName);
    }

    private static Object getField(Object object, Class<?> clazz, String fieldName) throws Exception {
        Field field = clazz.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(object);
    }

    private static void setField(Object object, String fieldName, Object value) throws Exception {
        Field field = object.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(object, value);
    }
}

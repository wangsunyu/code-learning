package com.example.day37;

/**
 * Java 桥接类，通过 JNI_OnLoad 动态注册 Native 方法。
 * 动态注册可抵御 ProGuard/R8 混淆导致的方法名变化问题。
 */
public class NativeBridge {

    static {
        System.loadLibrary("day37native");
    }

    public native int add(int a, int b);

    public native String reverseString(String input);

    public native void fillArray(int[] array, int value);
}

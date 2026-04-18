#include <jni.h>

/**
 * 演示本地引用表溢出的 Native 方法。
 * 在循环中创建大量 jstring 局部引用而不释放，会触发 local reference table overflow 崩溃。
 * 修复方式：使用 PushLocalFrame/PopLocalFrame 或显式 DeleteLocalRef。
 */

extern "C" JNIEXPORT void JNICALL
Java_com_example_day37_NativeBridge_causeLocalRefOverflow(JNIEnv* env, jobject thiz) {
    for (int i = 0; i < 10000; i++) {
        // 每次迭代创建一个局部引用，循环结束后才返回 Java，导致溢出
        env->NewStringUTF("leak");
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_day37_NativeBridge_fixedLocalRefLoop(JNIEnv* env, jobject thiz) {
    env->PushLocalFrame(20);
    for (int i = 0; i < 10000; i++) {
        jstring s = env->NewStringUTF("safe");
        // 若需要保留最后一个引用，可在 PopLocalFrame 时传递它
        env->DeleteLocalRef(s);
    }
    env->PopLocalFrame(nullptr);
}

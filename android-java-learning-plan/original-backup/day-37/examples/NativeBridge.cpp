#include <jni.h>
#include <string>
#include <algorithm>

static jclass gBridgeClass = nullptr;

extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* reserved) {
    JNIEnv* env;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) {
        return JNI_ERR;
    }
    jclass localClass = env->FindClass("com/example/day37/NativeBridge");
    if (localClass == nullptr) return JNI_ERR;
    gBridgeClass = reinterpret_cast<jclass>(env->NewGlobalRef(localClass));
    env->DeleteLocalRef(localClass);

    JNINativeMethod methods[] = {
        {"add", "(II)I", reinterpret_cast<void*>(nativeAdd)},
        {"reverseString", "(Ljava/lang/String;)Ljava/lang/String;", reinterpret_cast<void*>(nativeReverseString)},
        {"fillArray", "([II)V", reinterpret_cast<void*>(nativeFillArray)}
    };
    env->RegisterNatives(gBridgeClass, methods, 3);
    return JNI_VERSION_1_6;
}

extern "C" JNIEXPORT void JNICALL JNI_OnUnload(JavaVM* vm, void* reserved) {
    JNIEnv* env;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) == JNI_OK) {
        if (gBridgeClass != nullptr) {
            env->UnregisterNatives(gBridgeClass);
            env->DeleteGlobalRef(gBridgeClass);
            gBridgeClass = nullptr;
        }
    }
}

extern "C" JNIEXPORT jint JNICALL nativeAdd(JNIEnv* env, jobject thiz, jint a, jint b) {
    return a + b;
}

extern "C" JNIEXPORT jstring JNICALL nativeReverseString(JNIEnv* env, jobject thiz, jstring input) {
    if (input == nullptr) return nullptr;
    const char* utf = env->GetStringUTFChars(input, nullptr);
    if (utf == nullptr) return nullptr;
    std::string str(utf);
    env->ReleaseStringUTFChars(input, utf);
    std::reverse(str.begin(), str.end());
    return env->NewStringUTF(str.c_str());
}

extern "C" JNIEXPORT void JNICALL nativeFillArray(JNIEnv* env, jobject thiz, jintArray array, jint value) {
    if (array == nullptr) return;
    jsize len = env->GetArrayLength(array);
    jint* elements = env->GetIntArrayElements(array, nullptr);
    if (elements == nullptr) return;
    for (jsize i = 0; i < len; i++) {
        elements[i] = value;
    }
    env->ReleaseIntArrayElements(array, elements, 0);
}

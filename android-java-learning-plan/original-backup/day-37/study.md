# 第三十七天：JNI/NDK 基础、so 加载流程、CMake 构建、JNI 引用类型管理

## 学习目标

- 深入理解 JNI（Java Native Interface）作为 Java/Kotlin 与 C/C++ 桥梁的底层实现原理。
- 完整追踪 `System.loadLibrary` 从 Java 层到 Native 层的调用链，理解 so 加载的每一个关键节点。
- 掌握 CMake 构建系统的核心语法，能够独立编写 `CMakeLists.txt` 并配置 NDK 工具链。
- 精通 JNI 的三种引用类型（Local、Global、Weak Global）及其生命周期管理，能够避免本地引用表溢出和内存泄漏。
- 了解 Android 7.0+ 的 `libnativeloader` 命名空间隔离机制及其对私有 API 调用的限制。

## 核心概念

### 1. JNI 函数表与动态注册

JNI 并不是直接的 C/C++ 函数调用，而是通过一个函数指针表 `JNINativeInterface` 间接调用。每个线程都有一个线程局部的 `JNIEnv*` 指针，指向这个函数表。Native 方法的注册有两种方式：

- **静态注册**：按照 `Java_包名_类名_方法名` 的命名约定编写 C 函数。例如 `Java_com_example_NativeBridge_add`。优点是简单直接，缺点是方法名冗长、容易被 ProGuard/R8 混淆破坏。
- **动态注册**：在 `JNI_OnLoad` 中调用 `RegisterNatives`，将 Java 方法签名与 C 函数指针绑定。优点是灵活、不受混淆影响、性能略优（省去运行时符号查找）。

动态注册的推荐做法：
```cpp
JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* reserved) {
    JNIEnv* env;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) {
        return JNI_ERR;
    }
    jclass clazz = env->FindClass("com/example/NativeBridge");
    JNINativeMethod methods[] = {
        {"add", "(II)I", (void*)nativeAdd}
    };
    env->RegisterNatives(clazz, methods, 1);
    return JNI_VERSION_1_6;
}
```

### 2. so 加载的完整流程

`System.loadLibrary("native-lib")` 的调用链：

1. `java.lang.System.loadLibrary(String libname)`
2. `java.lang.Runtime.loadLibrary0(ClassLoader loader, String libname)`
3. `java.lang.ClassLoader.findLibrary(String name)`
4. `dalvik.system.DexPathList.findLibrary(String name)` — 在 `nativeLibraryDirectories` 中查找 `libnative-lib.so`
5. `java.lang.System.mapLibraryName("native-lib")` — 映射为 `libnative-lib.so`
6. Native 方法 `Runtime_nativeLoad(String filename, ClassLoader loader, String librarySearchPath)`
7. `android::OpenNativeLibrary`（位于 `libnativeloader.so`）
8. `dlopen(filename, RTLD_LAZY)` — 打开动态库
9. `dlsym(handle, "JNI_OnLoad")` — 查找并调用 `JNI_OnLoad`

Android 7.0（API 24）引入了 **命名空间隔离（Namespace Isolation）**：
- 每个应用有一个独立的 `classloader-namespace`。
- 应用只能加载 APK 内或 `nativeLibraryPath` 下的 `.so` 文件。
- 系统私有库（如 `libicuuc.so`、`libgui.so`）不再允许直接 `dlopen`，防止应用依赖未公开的 Native API。

### 3. CMake 构建系统与 NDK 工具链

CMake 是 Android Studio 推荐的 NDK 构建工具。它通过 `CMakeLists.txt` 描述构建规则，Gradle 插件调用 CMake 生成 `build.ninja`，再由 Ninja 执行编译。

核心语法：
```cmake
cmake_minimum_required(VERSION 3.22.1)
project("day37native")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(day37native SHARED NativeBridge.cpp)

find_library(log-lib log)

target_link_libraries(day37native ${log-lib})
```

关键配置项：
- `CMAKE_CXX_STANDARD`：指定 C++ 标准（11/14/17/20）。
- `ANDROID_STL`：选择 C++ 标准库实现。推荐 `c++_shared`（共享的 libc++），避免多个 so 静态链接导致的 ODR（One Definition Rule）冲突。
- `abiFilters`：在 `build.gradle` 中配置，仅编译目标 ABI，减少 APK 体积。

### 4. JNI 引用类型与生命周期管理

| 引用类型 | 作用域 | 释放方式 | 典型用途 |
|----------|--------|----------|----------|
| Local Reference | 当前 Native 方法调用期间 | 方法返回时自动释放，或手动 `DeleteLocalRef` | `FindClass`、`NewObject` 的默认返回类型 |
| Global Reference | 直到显式删除 | `DeleteGlobalRef` | 跨多次 Native 调用缓存 jclass 或 jobject |
| Weak Global Reference | 直到 GC 回收目标对象 | `DeleteWeakGlobalRef` | 构建不阻止 GC 的长生命周期缓存 |

**本地引用表溢出（Local Reference Table Overflow）**：
- 每个 Native 方法的本地引用表容量有限（通常为 512 个或 1024 个，取决于 ART 版本）。
- 如果在 Native 代码的循环中创建大量 `jobject`（如 `NewStringUTF`、`NewObject`）而不释放，会触发 `local reference table overflow` 崩溃。
- 解决方案：
  - 在循环内调用 `DeleteLocalRef` 逐个释放。
  - 使用 `PushLocalFrame(capacity)` / `PopLocalFrame(result)` 批量管理局部引用。

### 5. 数组操作与临界区

JNI 提供了三种访问 Java 数组的方式：
- `Get<Type>ArrayElements` / `Release<Type>ArrayElements`：可能返回数组的副本（copy），也可能返回直接指针（pin）。
- `GetPrimitiveArrayCritical` / `ReleasePrimitiveArrayCritical`：返回直接指针，但会**固定（pin）**数组，阻止 GC 移动对象。必须尽快释放。
- `NewDirectByteBuffer` / `GetDirectBufferAddress`：在 Java 和 Native 之间共享直接内存（Direct Memory），无需拷贝，适合大数据量、高频传输场景（如音视频处理）。

## 源码分析

### `Runtime.loadLibrary0` 的 so 路径解析

```java
synchronized void loadLibrary0(ClassLoader loader, String libname) {
    if (libname.indexOf((int)File.separatorChar) != -1) {
        throw new UnsatisfiedLinkError(...);
    }
    String libraryName = mapLibraryName(libname);
    if (loader != null) {
        String filename = loader.findLibrary(libraryName);
        if (filename != null) {
            String error = nativeLoad(filename, loader, librarySearchPath);
            return;
        }
    }
    // fallback to system library path
}
```
- 逐行解读：
  - 第 1 行：`loadLibrary0` 是 `System.loadLibrary` 的实际实现，使用 `synchronized` 保证线程安全。
  - 第 2–4 行：检查库名是否包含路径分隔符，防止加载任意路径的 so 文件。
  - 第 5 行：`mapLibraryName` 将 `native-lib` 映射为平台相关的文件名（如 `libnative-lib.so`）。
  - 第 6–10 行：如果提供了 `ClassLoader`，调用其 `findLibrary` 在应用的 `nativeLibraryPath` 中查找 so 文件。找到后调用 `nativeLoad` 进入 Native 层加载。

### `JNI_OnLoad` 与 `RegisterNatives`

```cpp
JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* reserved) {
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
```
- 逐行解读：
  - 第 1 行：`JNI_OnLoad` 是 so 被加载后由虚拟机自动调用的入口函数。
  - 第 2–4 行：通过 `JavaVM::GetEnv` 获取当前线程的 `JNIEnv*`。如果失败，返回 `JNI_ERR`，虚拟机将拒绝加载该 so。
  - 第 5 行：`FindClass` 查找 Java 层的 `NativeBridge` 类，返回一个局部引用（Local Ref）。
  - 第 6 行：将局部引用提升为全局引用（Global Ref），存储到静态变量 `gBridgeClass` 中，供后续多次 Native 调用使用。
  - 第 7 行：删除局部引用，释放本地引用表槽位。
  - 第 9–13 行：定义 `JNINativeMethod` 数组，将 Java 方法名、签名和 C 函数指针绑定。
  - 第 14 行：`RegisterNatives` 一次性注册所有方法，避免运行时按名称符号查找。

## 最佳实践

1. **始终使用动态注册（`RegisterNatives`）**：避免静态方法名被 ProGuard/R8 混淆后找不到符号的问题，同时减少运行时符号解析开销。
2. **在 `JNI_OnLoad` 中缓存全局引用**：`FindClass` 调用开销较大，将频繁使用的 `jclass` 提升为 `GlobalRef` 并缓存，后续直接使用。
3. **每次 JNI 调用后检查异常状态**：使用 `ExceptionCheck`、`ExceptionDescribe`、`ExceptionClear` 处理 Java 层抛出的异常，不要在异常挂起状态下继续调用 JNI。
4. **减少 JNI 边界穿越次数**：将零散的小数据调用合并为批量操作，或使用 `DirectByteBuffer` 在两端共享内存，避免频繁拷贝。
5. **长循环中管理局部引用**：在创建大量 `jobject` 的循环中，使用 `PushLocalFrame` / `PopLocalFrame` 或显式 `DeleteLocalRef`，防止本地引用表溢出。
6. **谨慎使用 `GetPrimitiveArrayCritical`**：它固定数组并阻塞 GC，仅用于极短时间的数组访问。尽快配对调用 `ReleasePrimitiveArrayCritical`。
7. **统一 C++ STL 版本**：如果项目包含多个 so，统一使用 `c++_shared`，避免 `c++_static` 导致的 ODR 冲突和运行时崩溃。
8. **配置 `abiFilters` 控制 APK 体积**：仅保留目标 ABI（如 `arm64-v8a` 和 `armeabi-v7a`），减少不必要的 so 文件打包。

## 常见坑点

1. **本地引用表溢出**：在 Native 循环中调用 `NewStringUTF` 或 `NewObject` 数万次而不释放，导致 `local reference table overflow` 崩溃。
2. **未 `AttachCurrentThread` 的 Native 线程**：从 Java 创建的线程会自动附加到 JVM，但从 pthread 创建的 Native 线程必须手动 `AttachCurrentThread` 才能获取有效的 `JNIEnv*`。
3. **忘记 `DetachCurrentThread`**：Native 线程退出前必须调用 `DetachCurrentThread`，否则 JVM 的线程槽位泄漏，最终无法创建新线程。
4. **STL 静态链接冲突**：多个 so 都使用 `c++_static`，导致 `std::string`、`std::vector` 等符号存在多份定义，引发难以排查的内存崩溃。
5. **ABI 过滤遗漏**：未配置 `abiFilters`，导致 APK 包含全部 4 个 ABI，体积翻倍；或错误地过滤了 `arm64-v8a`，导致现代设备无法运行。
6. **混淆后静态 JNI 方法名失效**：使用静态注册但未在 ProGuard 中保留类名和方法名，Release 包加载 so 时找不到符号。
7. **`FindClass` 在 `JNI_OnLoad` 之外从 Native 线程调用失败**：因为 `FindClass` 使用当前线程的 `ClassLoader`，Native 线程的 `ClassLoader` 可能是系统 `BootClassLoader`，无法找到应用类。

## 知识延伸

- **libnativeloader 与命名空间隔离**：深入学习 Android 7.0+ 的 `libnativeloader` 源码，理解 `android::CreateClassLoaderNamespace` 如何限制应用加载系统私有 so，以及如何通过 `android:extractNativeLibs` 和 `uses-native-library` 标签声明依赖。
- **JNI 调用性能优化**：使用 `javah` 或 `javap -s` 生成方法签名，避免手写错误；使用 `GetMethodID` / `GetFieldID` 缓存 ID，减少重复查找。
- **OpenSL ES / AAudio 与 JNI**：在音视频处理场景中，结合 `NewDirectByteBuffer` 和 NDK 音频 API，构建零拷贝的音频数据流。
- **JNI 与 Kotlin 的互操作**：Kotlin 的 `external` 关键字等价于 Java 的 `native`。注意 Kotlin 编译后生成的类名和方法名可能包含 `$default` 后缀，在 JNI 中引用时需使用 `javap` 确认真实签名。

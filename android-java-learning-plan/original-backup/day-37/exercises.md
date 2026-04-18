# 第三十七天 课后练习

## 练习 1：源码阅读题 — `System.loadLibrary` 调用链
阅读 AOSP `libcore/ojluni/src/main/java/java/lang/Runtime.java` 和 `dalvik/system/DexPathList.java`，追踪 `loadLibrary0` 的完整调用链。请回答：
1. `ClassLoader.findLibrary` 是如何解析出 `libnative-lib.so` 的完整文件路径的？请描述 `DexPathList.findLibrary` 的查找顺序。
2. Android 7.0+ 的 `libnativeloader` 引入了命名空间隔离，它是如何阻止应用加载系统私有 `.so` 文件的？请结合 `android::OpenNativeLibrary` 的实现或官方文档说明。
3. 如果 `System.loadLibrary("native-lib")` 在运行时抛出 `UnsatisfiedLinkError`，请列出至少 5 种可能的原因。

## 练习 2：编码题 — 动态 Native 注册
编写一个完整的 JNI 模块，要求：
1. Java 层定义 `NativeBridge` 类，声明三个 native 方法：`int add(int a, int b)`、`String reverseString(String input)`、`void fillArray(int[] array, int value)`；
2. Native 层在 `JNI_OnLoad` 中使用 `RegisterNatives` 动态注册这三个方法；
3. 在 `JNI_OnLoad` 中将 `NativeBridge` 的 `jclass` 缓存为全局引用，在 `JNI_OnUnload` 中释放；
4. 使用 CMake 构建为 `libday37native.so`。
请提供完整的 Java、C++ 和 `CMakeLists.txt` 代码。

## 练习 3：编码题 — 本地引用表溢出与修复
在练习 2 的 `NativeBridge` 中增加两个 native 方法：
1. `void causeLocalRefOverflow()`：在 Native 代码的一个循环中创建 10,000 个 `jstring` 局部引用，不释放，直接返回 Java。运行该方法并截取 `logcat` 中的崩溃堆栈。
2. `void fixedLocalRefLoop()`：完成同样的 10,000 次循环，但使用 `PushLocalFrame`/`PopLocalFrame` 或 `DeleteLocalRef` 避免溢出。运行并验证不再崩溃。
请提供两个方法的 C++ 实现、Java 调用代码，以及 `logcat` 崩溃和修复后的输出对比。

## 练习 4：概念分析题 — JNI 数组访问方式对比
比较以下三种访问 Java 数组的方式：
1. `GetByteArrayElements` / `ReleaseByteArrayElements`
2. `GetPrimitiveArrayCritical` / `ReleasePrimitiveArrayCritical`
3. `NewDirectByteBuffer` / `GetDirectBufferAddress`

假设你正在开发一个实时音频处理应用，采样率为 44.1kHz，16-bit 立体声，每 10ms 需要从 Java 向 Native 传递一帧音频数据进行处理。请从以下维度评估三种方案：数据拷贝次数、GC 影响（ pinning / 阻塞）、实现复杂度、线程安全性。最终推荐一种方案并说明理由。

## 练习 5：源码阅读题 — `JNI_OnLoad` 与 `RegisterNatives`
阅读 `jni.h` 和 Android 源码中关于 `RegisterNatives` 的实现，回答：
1. `JNINativeMethod` 结构体包含哪三个字段？分别代表什么含义？
2. `RegisterNatives` 相比静态注册（`Java_com_xxx_xxx`）有哪些优势？
3. 如果 `RegisterNatives` 时传入的函数签名（signature）与实际 Java 方法不匹配，会发生什么？请说明是在编译期、加载期还是运行期报错。

## 练习 6：场景思考题 — Native 线程与 `JNIEnv*`
你的项目中有一个 C++ 后台线程池，负责处理图片解码任务。解码完成后需要回调 Java 层的 `onDecodeComplete(Bitmap bitmap)` 方法。请回答：
1. 该 C++ 线程如何获取有效的 `JNIEnv*`？
2. 如果线程是 `pthread_create` 创建的，是否需要 `AttachCurrentThread`？如果忘记 `DetachCurrentThread` 会有什么后果？
3. 回调完成后，如何安全地将 Native 层创建的 `jobject`（Bitmap）传递给 Java 层？是否需要使用全局引用？

## 练习 7：设计分析题 — CMake 与多 so 模块管理
你的项目包含两个 Native 模块：`libimageproc.so`（图像处理）和 `libaudioengine.so`（音频引擎）。两个模块都使用了 C++ 标准库（`std::vector`、`std::string`）。请回答：
1. 如果两个模块都使用 `c++_static`，可能会遇到什么问题？
2. 推荐如何配置 `ANDROID_STL` 和 `CMakeLists.txt` 来避免上述问题？
3. 如何在 `build.gradle` 中配置 `abiFilters`，使得 Release APK 仅包含 `arm64-v8a` 和 `x86_64`？

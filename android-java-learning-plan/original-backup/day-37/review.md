# 第三十七天 作业批改标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| so 加载源码追踪 | 15% | 是否正确描述 `findLibrary` 查找链和 `libnativeloader` 命名空间隔离 |
| 动态注册实现 | 20% | `JNI_OnLoad`、`RegisterNatives`、全局引用缓存和释放是否完整 |
| 本地引用溢出修复 | 20% | 是否能复现崩溃，修复方案是否正确，`logcat` 输出是否完整 |
| 音频数组方案分析 | 15% | 三种数组访问方式的对比是否深入，推荐方案是否有技术依据 |
| Native 线程 JNIEnv | 15% | `AttachCurrentThread` 和 `DetachCurrentThread` 的理解是否准确 |
| CMake 多 so 管理 | 15% | `c++_shared` 配置和 `abiFilters` 是否正确 |

## 参考答案

### 练习 1
1. `DexPathList.findLibrary` 的查找顺序：
   - 遍历 `nativeLibraryDirectories`（包含 APK 中的 `lib/<abi>/` 目录和应用私有 so 目录）；
   - 对每个目录，拼接 `目录 + "/" + System.mapLibraryName(libname)`；
   - 如果文件存在且可读，返回完整路径；否则继续下一个目录；
   - 如果全部未找到，返回 null，最终抛出 `UnsatisfiedLinkError`。

2. Android 7.0+ 的 `libnativeloader` 在 `android::OpenNativeLibrary` 中为每个 `ClassLoader` 创建一个独立的 `classloader-namespace`。该命名空间维护一个允许加载的 so 白名单（通常是应用 APK 内的 so 和公开的系统 so）。当应用尝试 `dlopen` 一个不在白名单中的系统私有 so（如 `libgui.so`）时，`libnativeloader` 会拒绝加载，返回 `dlopen failed: library "libgui.so" not found`。

3. `UnsatisfiedLinkError` 的可能原因：
   - so 文件未被打包进 APK 或未被解压到 `nativeLibraryPath`；
   - so 文件名与 `System.loadLibrary` 传入的名称不匹配；
   - so 文件的目标 ABI 与设备 CPU 架构不匹配；
   - so 内部依赖的其他 so 缺失；
   - Android 7.0+ 命名空间隔离阻止加载系统私有 so；
   - 静态注册的方法名被 ProGuard/R8 混淆后，Native 层找不到对应符号。

### 练习 2
完整实现见 `day-37/examples/NativeBridge.java`、`NativeBridge.cpp`、`CMakeLists.txt`。核心要点：
- `JNI_OnLoad` 中调用 `RegisterNatives` 注册三个方法；
- `NewGlobalRef` 缓存 `jclass`，`JNI_OnUnload` 中 `DeleteGlobalRef` 释放；
- CMake 中 `add_library(day37native SHARED NativeBridge.cpp)` 构建共享库。

### 练习 3
崩溃方法实现：
```cpp
extern "C" JNIEXPORT void JNICALL
Java_com_example_day37_NativeBridge_causeLocalRefOverflow(JNIEnv* env, jobject thiz) {
    for (int i = 0; i < 10000; i++) {
        env->NewStringUTF("leak");
    }
}
```
运行后 `logcat` 输出示例：
```
JNI ERROR (app bug): local reference table overflow (max=512)
local reference table dump:
    Last 10 entries (of 512):
        511: 0x12c00020 java.lang.String "leak"
        ...
```

修复方法实现：
```cpp
extern "C" JNIEXPORT void JNICALL
Java_com_example_day37_NativeBridge_fixedLocalRefLoop(JNIEnv* env, jobject thiz) {
    env->PushLocalFrame(20);
    for (int i = 0; i < 10000; i++) {
        jstring s = env->NewStringUTF("safe");
        env->DeleteLocalRef(s);
    }
    env->PopLocalFrame(nullptr);
}
```
修复后运行正常，无崩溃。

### 练习 4
| 维度 | GetByteArrayElements | GetPrimitiveArrayCritical | NewDirectByteBuffer |
|------|----------------------|---------------------------|---------------------|
| 数据拷贝 | 可能拷贝（copy），也可能直接映射 | 直接映射（pin） | 零拷贝（共享直接内存） |
| GC 影响 | 较低（若拷贝则不 pin） | 高（固定数组，阻塞 GC 移动） | 无（直接内存不受 GC 移动影响） |
| 实现复杂度 | 低 | 中（必须尽快释放） | 中（需在 Java 层预分配 DirectByteBuffer） |
| 线程安全 | 高 | 高（但持有期间 GC 受限） | 高 |

**推荐方案**：`NewDirectByteBuffer`。实时音频每 10ms 传递一帧，频率极高，`DirectByteBuffer` 可以实现 Java 与 Native 的零拷贝共享内存，且不会干扰 GC，是最适合实时音视频管道的方案。

### 练习 5
1. `JNINativeMethod` 包含：
   - `const char* name`：Java 方法名；
   - `const char* signature`：JNI 方法签名（如 `(II)I`）；
   - `void* fnPtr`：Native 函数指针。
2. 优势：不受 ProGuard 混淆影响、避免运行时符号查找、方法名更简洁、可集中管理 Native 接口。
3. 如果签名不匹配，会在 **so 加载期**（`JNI_OnLoad` 调用 `RegisterNatives` 时）报错，返回 `JNI_ERR`，虚拟机将拒绝加载该 so，抛出 `UnsatisfiedLinkError`。

### 练习 6
1. C++ 线程通过 `JavaVM::AttachCurrentThread(&env, nullptr)` 获取 `JNIEnv*`。
2. `pthread_create` 创建的线程必须 `AttachCurrentThread`。如果忘记 `DetachCurrentThread`，JVM 的线程槽位不会释放，长期运行后会导致 `pthread_create failed: Resource temporarily unavailable`。
3. 如果 Bitmap 是在 Native 线程中通过 JNI 创建的 `jobject`，需要将其提升为 `GlobalRef` 后再传递给 Java 主线程。因为局部引用仅在创建它的 Native 方法/线程上下文中有效，跨线程传递必须使用 `NewGlobalRef`。

### 练习 7
1. 两个模块都使用 `c++_static` 会导致 `std::vector`、`std::string` 等符号在各自的 so 中存在独立副本。如果两个 so 之间传递 C++ 对象（如 `std::string` 指针），可能会因为内存布局或 vtable 不一致导致崩溃（ODR 冲突）。
2. 推荐配置：在 `build.gradle` 中统一设置 `ANDROID_STL c++_shared`，两个模块的 `CMakeLists.txt` 不需要额外指定 STL，默认继承 Gradle 配置。
3. `abiFilters` 配置：
```gradle
android {
    defaultConfig {
        ndk {
            abiFilters 'arm64-v8a', 'x86_64'
        }
    }
}
```

## 常见错误提醒

1. **静态注册方法名被混淆**：Release 包使用 R8 后，`NativeBridge` 类名被混淆为 `a.b.c`，Native 层的 `Java_com_example_NativeBridge_add` 找不到符号，崩溃。
2. **忘记 `DeleteGlobalRef`**：在 `JNI_OnLoad` 中创建了全局引用，但应用运行期间从未释放，导致 Java 对象无法被 GC 回收。
3. **`GetPrimitiveArrayCritical` 持有时间过长**：在 Native 层执行了耗时计算后才释放，导致 GC 长时间阻塞，应用出现明显卡顿。
4. **`FindClass` 在 Native 线程中失败**：从 `pthread` 中调用 `FindClass("com/example/MyClass")` 返回 null，因为该线程的 `ClassLoader` 是 `BootClassLoader`，无法加载应用类。应通过 `JNI_OnLoad` 缓存全局引用。
5. **CMake `abiFilters` 拼写错误**：写成 `armeabi-v7a` 和 `arm64_v8a`（下划线），导致 Gradle 忽略配置，APK 仍然包含所有 ABI。

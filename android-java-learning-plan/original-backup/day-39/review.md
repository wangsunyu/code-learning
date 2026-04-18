# 第三十九天 作业批改标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| AMS 源码理解 | 15% | `IActivityManagerSingleton` 和 `startActivity` 流程分析是否准确 |
| AMS Hook 实现 | 20% | 动态代理是否正确替换 Intent，StubActivity 是否能接收并恢复 |
| 资源 ID 与 AAPT2 | 15% | `0xPPTTNNNN` 结构解释是否正确，Package ID 重写原理是否清楚 |
| RePlugin vs VirtualAPK | 15% | 对比是否全面，选型理由是否充分 |
| 生命周期与主题排查 | 15% | 样式冲突的根因分析是否合理，修复方案是否可行 |
| 隐藏 API 与演进 | 15% | 对限制机制、绕过技术和长期演进路线的思考是否有深度 |

## 参考答案

### 练习 1
1. `IActivityManagerSingleton` 是 `android.util.Singleton<IActivityManager>` 类型的单例对象。`mInstance` 指向 `IActivityManager` 的 binder 代理实例，负责与系统 AMS 进程通信。
2. 流程：`Instrumentation.execStartActivity` → `ActivityManager.getService()` → `IActivityManagerSingleton.get()` → `IActivityManager.startActivity(...)` → Binder IPC → `ActivityManagerService.startActivity(...)`。
3. 必须在 AMS 校验前替换 Intent，因为 AMS 会检查目标 Activity 是否在 Manifest 中声明。如果只在 `newActivity` 中替换类名，AMS 校验阶段看到的就是非法的插件 Activity，会直接抛出 `ActivityNotFoundException`。

### 练习 2
完整实现见 `day-39/examples/AmsHooker.java` 和 `StubActivity.java`。核心逻辑：
```java
public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
    if ("startActivity".equals(method.getName())) {
        int intentIndex = findIntentIndex(args);
        Intent rawIntent = (Intent) args[intentIndex];
        Intent stubIntent = new Intent();
        stubIntent.setComponent(new ComponentName(hostPkg, StubActivity.class.getName()));
        stubIntent.putExtra("target_intent", rawIntent);
        args[intentIndex] = stubIntent;
    }
    return method.invoke(rawAM, args);
}
```
`StubActivity` 在 `onCreate` 中提取 `target_intent` 并打印日志，验证替换成功。

### 练习 3
1. `PP` = Package ID（默认 `0x7f`），`TT` = Type ID（如 `drawable=0x01`、`string=0x02`），`NNNN` = Entry ID（该类型下的第 N 个资源）。
2. 使用 `--package-id 0x7e` 后，插件 `resources.arsc` 中所有资源 ID 的前缀从 `0x7f` 变为 `0x7e`，`R.java` 中生成的常量值也相应变为 `0x7e` 开头。
3. 冲突示例：宿主和插件都定义了 `R.drawable.ic_launcher`。如果两者 Package ID 都是 `0x7f`，且 Type ID 和 Entry ID 恰好相同（例如 `0x7f020001`），合并 `Resources` 后系统会返回先添加到 `AssetManager` 中的那个资源，导致插件加载到宿主的图标或宿主加载到插件的图标。

### 练习 4
| 维度 | RePlugin | VirtualAPK |
|------|----------|------------|
| Hook 的系统服务数量 | 少（ClassLoader、Resources、PMS） | 多（AMS、PMS、Instrumentation、ActivityThread） |
| Stub Activity 管理方式 | 大量预注册，按启动模式分类 | 较少，动态分配 |
| 资源隔离策略 | 独立 Resources 对象 | 合并 Resources，AAPT2 重写 Package ID |
| 插件开发侵入性 | 高（必须使用 RePlugin SDK） | 低（接近标准 Android） |
| Android P+ 兼容性 | 较好（反射面小） | 较差（大量系统私有 API 反射） |
| 适用场景 | 超级 App、小程序平台 | 中型 App 的功能拆分 |

选型推荐：
1. **超级 App**：推荐 RePlugin。宿主反射面小、稳定性高，插件进程可隔离，单个插件崩溃不会影响主进程，适合承载大量小程序。
2. **中型工具 App**：推荐 VirtualAPK。插件开发接近标准 Android，开发成本低，适合将不常用功能拆分为插件模块。

### 练习 5
可能原因：
- **Style 继承链解析错误**：合并 Resources 后，插件 Activity 的主题 `parent` 可能指向了宿主中的同名 style，导致控件样式被宿主覆盖。
- **Attr 值冲突**：虽然资源 ID 通过 AAPT2 重写了 Package ID，但某些 attr（如 `colorPrimary`）在主题中引用的值可能解析到宿主的资源。
- **Context.getTheme() 返回宿主主题**：如果插件 Activity 的 `Context` 没有正确重写 `getTheme()`，它会使用宿主的主题。

排查与修复：
- 使用 `android:theme="@style/PluginTheme"` 显式指定插件主题，并在 `PluginTheme` 中避免使用与宿主同名的 attr。
- 在插件 `Context` 中重写 `getTheme()`，确保返回插件自己的 `Resources.Theme`。
- 使用 RePlugin 的“独立 Resources”方案，彻底隔离宿主和插件的资源解析。

### 练习 6
原因：`System.loadLibrary` 默认只在应用的 `nativeLibraryPath` 中查找 so 文件，插件 APK 中的 so 目录不在该路径中。

修复代码（简化版）：
```java
public static void addPluginNativeLibraryPath(Object pathList, File pluginLibDir) throws Exception {
    // 获取 nativeLibraryPathElements 字段
    Field nativeLibraryPathElementsField = pathList.getClass().getDeclaredField("nativeLibraryPathElements");
    nativeLibraryPathElementsField.setAccessible(true);
    Object[] nativeLibraryPathElements = (Object[]) nativeLibraryPathElementsField.get(pathList);

    // 创建新的 Element（DexPathList.Element）
    Class<?> elementClass = Class.forName("dalvik.system.DexPathList$Element");
    Constructor<?> elementConstructor = elementClass.getConstructor(File.class, boolean.class, File.class, DexFile.class);
    Object pluginElement = elementConstructor.newInstance(pluginLibDir, true, null, null);

    // 合并数组
    Object[] newElements = (Object[]) Array.newInstance(elementClass, nativeLibraryPathElements.length + 1);
    System.arraycopy(nativeLibraryPathElements, 0, newElements, 0, nativeLibraryPathElements.length);
    newElements[nativeLibraryPathElements.length] = pluginElement;

    nativeLibraryPathElementsField.set(pathList, newElements);
}
```
（注：不同 Android 版本的 `Element` 构造函数参数可能不同，实际项目中需要做版本适配。）

### 练习 7
1. Android 9.0+ 通过 `hidden_api_policy` 限制应用对隐藏 API 的访问。系统在 `VMRuntime` 中维护了三类名单：whitelist（允许）、greylist（警告但仍允许）、blacklist（禁止）。当应用通过反射或 JNI 访问 blacklist 中的 API 时，会抛出 `NoSuchMethodException` 或导致应用崩溃。
2. 绕过技术：
   - **meta-reflection**：通过反射 `Method` 对象本身来绕过检查；
   - **JNI critical lookup**：在 Native 层直接查找方法地址；
   - **Unsafe 修改内存**：修改 `hidden_api_policy` 的内存值。
   这些技术的可靠性随 Android 版本升级而下降，Google 在每个大版本中都会封堵已知绕过手段，长期维护成本极高。
3. 长期演进路线建议：
   - **短期**：维持现有插件化方案，但逐步减少反射面，优先使用公开 API（如 `AppComponentFactory`）。
   - **中期**：评估将部分插件迁移到 Google 官方的 Dynamic Feature Modules，利用 Play Core API 实现按需分发。
   - **长期**：构建基于 WebView / Flutter 的小程序容器，将业务逻辑下沉到 H5/Flutter 层，减少对原生插件化的依赖，从根本上规避系统限制。

## 常见错误提醒

1. **API 26 前后反射目标混淆**：在 Android 8.0+ 设备上仍然反射 `ActivityManagerNative.gDefault`，导致获取不到 `IActivityManager` 实例。
2. **Intent 恢复时机错误**：在 `Activity.onCreate` 中才恢复 Intent，导致系统为 Stub Activity 创建的任务栈和启动模式与插件 Activity 不一致。
3. **AAPT2 Package ID 冲突**：虽然使用了 `--package-id`，但多个插件使用了相同的 Package ID（如都用 `0x7e`），导致插件之间发生资源冲突。
4. **Stub Activity 数量不足**：只预注册了 5 个 Stub Activity，但当同时启动多个插件 Activity 时，占坑用完，后续启动失败。
5. **隐藏 API 绕过未做版本判断**：在 Android 12+ 上仍然使用旧的 meta-reflection 代码，导致应用启动即崩溃。

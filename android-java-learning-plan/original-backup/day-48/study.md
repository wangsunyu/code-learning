# 第四十八天：Android 14 新特性适配与隐私合规实战

## 学习目标

1. 全面掌握 Android 14（API 34）的关键行为变更，能够独立完成 targetSdk 34 的适配工作。
2. 深入理解前台服务启动限制、Screen capture detection、更安全的隐式 Intent、部分照片访问权限等新机制。
3. 建立完整的隐私合规框架意识，能够在项目中落地权限最小化、数据收集透明化、用户同意与撤回机制。
4. 熟练使用 Photo Picker、MediaStore、SAF 三重方案替代传统的存储权限读取模式。
5. 通过源码分析理解 `ForegroundServiceStartNotAllowedException` 的触发条件、`MediaStore` 中 `PICK_IMAGES` 的系统实现逻辑。

## 核心概念

### 一、Android 14 关键行为变更详解

Android 14 是 Google 在隐私保护和系统安全方面的一次重要升级。对于 targetSdk 34 的应用，以下行为变更必须重点适配。

#### 1.1 更严格的前台服务启动限制

在 Android 14 之前，后台应用启动前台服务（Foreground Service）的限制相对宽松。从 Android 14 开始，后台应用启动前台服务受到了更严格的约束：
- 如果应用处于后台，且不满足特定豁免条件，调用 `startForegroundService()` 将抛出 `ForegroundServiceStartNotAllowedException`。
- 即使成功启动，也必须在 5 秒内调用 `startForeground()` 并展示对应类型的通知，否则应用将被系统 ANR 杀死。

**豁免条件** 包括但不限于：
- 应用拥有可见的 Activity 或前台 Service。
- 应用是设备管理员、当前输入法、无障碍服务。
- 应用收到了高优先级 FCM 消息。
- 用户最近与应用有过交互（如点击通知）。

**前台服务类型（foregroundServiceType）** 必须精确声明：
- `mediaPlayback`：音乐、视频播放
- `dataSync`：数据同步、文件上传下载
- `location`：定位追踪
- `microphone`：录音
- `camera`：视频通话、录像
- `health`：健身追踪（Android 14 新增）

如果 `foregroundServiceType` 与实际业务不匹配，应用商店审核可能拒绝上架。

#### 1.2 Screen Capture Detection（屏幕录制检测）

Android 14 引入了屏幕录制检测机制，允许应用检测到自己的窗口是否正在被录制或截屏：
- 应用可以通过 `WindowManager.LayoutParams` 设置 `FLAG_SECURE`，提示系统该窗口内容不应被截屏/录屏。
- 系统会在录制开始时向应用发送通知，开发者可以在回调中采取保护措施（如隐藏敏感信息、提示用户）。

这对于金融类应用、视频会议应用、隐私聊天应用尤为重要。

#### 1.3 更安全的隐式 Intent

从 Android 14 开始，发送给内部组件的隐式 Intent 必须明确声明 `exported="false"`。如果应用内部组件接收了隐式 Intent 但未正确声明导出属性，系统会抛出 `SecurityException`。

这一变更是为了防止恶意应用通过隐式 Intent 劫持或注入内部组件。所有使用 `<intent-filter>` 的内部 Activity、Service、BroadcastReceiver 都应检查 `exported` 属性。

#### 1.4 部分照片访问权限（Selected Photos Access）

Android 14 引入了更细粒度的照片访问权限模型：
- 用户在授权媒体权限时，可以选择仅授予应用访问「选中的照片」，而非整个媒体库。
- 应用需要处理 `READ_MEDIA_VISUAL_USER_SELECTED` 权限，并在运行时动态检查用户当前授权了哪些照片。
- 如果用户撤销了某张照片的访问权限，应用通过 `ContentResolver` 查询时将无法获取该照片的数据。

### 二、隐私合规框架落地

#### 2.1 权限最小化原则

权限最小化是隐私合规的第一道防线。具体落地要求：
- **只申请业务必需的权限**：如果一个功能可以通过无需权限的方案实现（如 Photo Picker 替代 `READ_MEDIA_IMAGES`），则不应申请存储权限。
- **动态权限需有明确使用场景说明**：在申请敏感权限前，应向用户展示权限用途说明弹窗，告知用户「为什么需要这个权限」以及「拒绝后会有什么影响」。
- **定期清理未使用的权限**：每季度审查一次 `AndroidManifest.xml` 中的权限声明，移除已下线功能遗留的权限。

#### 2.2 数据收集透明化

数据收集透明化要求应用在隐私政策中明确列出：
- 收集的数据类型（如设备信息、位置信息、通讯录、剪贴板内容）。
- 每种数据的收集目的（如个性化推荐、统计分析、广告推送）。
- 数据共享的第三方 SDK 名称及其收集的数据类型。
- 数据的存储位置和保留期限。

**特别注意**：第三方 SDK（如推送、统计、广告、分享）的数据收集行为也必须在隐私政策中完整披露。国内应用商店（华为、小米、OPPO、vivo）均有自动化工具扫描隐私政策与权限/SDK 声明的一致性。

#### 2.3 用户同意与撤回机制

- **首次启动同意弹窗**：应用首次启动时应展示隐私政策摘要，用户点击「同意」后方可收集数据。不同意则仅提供最小化功能或退出应用。
- **账号注销与数据删除**：提供明确的账号注销入口，注销后应在合理期限内删除用户的个人数据（法律法规要求保留的除外）。
- **权限撤回入口**：在应用设置中提供「权限管理」入口，方便用户随时撤回已授权的权限。
- **个性化推荐关闭**：如果应用基于用户数据做个性化推荐，应提供「关闭个性化推荐」的开关。

### 三、Photo Picker 与存储权限替代方案

#### 3.1 Photo Picker 的使用

Android 13+ 推荐使用系统级 Photo Picker 替代 `READ_EXTERNAL_STORAGE` 和 `READ_MEDIA_IMAGES`：

```kotlin
val pickMedia = registerForActivityResult(
    ActivityResultContracts.PickVisualMedia()
) { uri ->
    uri?.let {
        // 处理选中的图片
    }
}

pickMedia.launch(
    PickVisualMediaRequest(
        ActivityResultContracts.PickVisualMedia.ImageOnly
    )
)
```

Photo Picker 的优势：
- **无需存储权限**：用户选择图片后，应用获得该图片的临时 URI 读取权限。
- **用户只授权选中的图片**：避免了应用获取整个媒体库的隐私风险。
- **自动兼容 Scoped Storage**：无需处理复杂的存储分区逻辑。

#### 3.2 MediaStore 与 SAF 的适用场景

- **MediaStore**：适合需要批量读取媒体库元数据（如相册分类、视频时长）的场景。在 Android 14 上，使用 `READ_MEDIA_IMAGES` 仍可能被限制为「部分照片访问」。
- **SAF（Storage Access Framework）**：适合需要用户选择特定文档（如 PDF、Word）或特定目录长期访问权限的场景。SAF 通过 `Intent.ACTION_OPEN_DOCUMENT` 和 `Intent.ACTION_OPEN_DOCUMENT_TREE` 实现。

**三重方案覆盖策略**：
- 单张/多张图片选择 → Photo Picker
- 媒体库批量操作 → MediaStore + `READ_MEDIA_*`
- 文档/目录长期访问 → SAF

### 四、国内应用商店的隐私合规检测

国内主流应用商店均提供了隐私合规自动化检测工具：
- **华为应用市场**：检测隐私政策 URL 可访问性、权限与功能匹配度、SDK 声明完整性。
- **小米应用商店**：检测敏感权限申请时机、隐私政策弹窗合规性、第三方 SDK 信息披露。
- **OPPO/vivo 应用商店**：检测应用是否超范围收集个人信息、是否存在隐私政策未覆盖的数据项。

开发者应在提交审核前，使用各商店的「隐私合规自测工具」进行预检，避免因合规问题被驳回。

## 源码分析

### ForegroundServiceStartNotAllowedException 的触发条件

在 Android 14 源码 `ActivityManager.java` 中，系统通过 `canStartForegroundService()` 方法判断是否允许后台应用启动前台服务：

```java
// 伪代码，基于 AOSP 逻辑
boolean canStartForegroundService(int uid, String packageName) {
    if (isUidActive(uid)) return true;
    if (hasVisibleActivity(uid)) return true;
    if (isDeviceAdmin(packageName)) return true;
    if (recentlyInteracted(packageName)) return true;
    if (hasHighPriorityFcmMessage(packageName)) return true;
    return false;
}
```

当 `canStartForegroundService()` 返回 `false` 时，`Context.startForegroundService()` 将抛出 `ForegroundServiceStartNotAllowedException`。

**兜底策略**：在调用 `startForegroundService()` 时使用 `try-catch` 捕获异常，降级为发送普通通知或提示用户手动启动服务。

### MediaStore 中 PICK_IMAGES 的系统实现

在 Android 13+ 的 `MediaStore` 中，系统提供了 `ACTION_PICK_IMAGES` Intent：

```java
Intent intent = new Intent(MediaStore.ACTION_PICK_IMAGES);
intent.setType("image/*");
startActivityForResult(intent, REQUEST_CODE);
```

系统 Photo Picker 的实现基于 `DocumentsUI` 组件，它从 `MediaProvider` 中读取媒体库索引，向用户展示一个独立的图片选择界面。用户选择图片后，系统返回一个带有临时读取权限的 `content://` URI。该 URI 的权限会在应用进程结束后自动失效，不需要应用手动撤销。

### FOREGROUND_SERVICE_DEFERRED 机制

Android 14 引入了 `FOREGROUND_SERVICE_DEFERRED` 标志，允许应用在满足特定条件时延迟展示前台服务的通知：
- 当服务类型为 `dataSync` 或 `mediaPlayback` 时，应用可以声明 `FOREGROUND_SERVICE_DEFERRED`。
- 系统会在用户不太可能被打扰的时机（如屏幕关闭、应用不在前台）再展示通知。
- 这减少了前台服务通知对用户的频繁打扰，但开发者仍需确保服务本身在后台正确运行。

## 最佳实践

1. **targetSdk 34 前进行全面回归测试**：重点测试前台服务、闹钟、精确通知、隐式 Intent、存储权限相关功能的行为变更。
2. **使用 Photo Picker + MediaStore + SAF 三重方案覆盖不同图片选择场景**：避免一刀切地申请 `READ_MEDIA_IMAGES`。
3. **隐私政策 URL 必须在应用内可访问，且与上架时提交的一致**：应用商店会定期爬取隐私政策页面，检测声明内容是否更新。
4. **敏感操作添加使用说明弹窗**：在申请相机、位置、麦克风、通讯录等敏感权限前，先展示自定义说明弹窗，提升用户授权率。
5. **前台服务必须精确声明 `foregroundServiceType`**：服务类型与实际业务不匹配会导致应用商店审核被拒，也可能在 Android 14 上触发异常。
6. **捕获 `ForegroundServiceStartNotAllowedException` 并提供降级方案**：如将后台任务推迟到应用下次进入前台执行，或通过通知引导用户手动启动。
7. **定期审查第三方 SDK 的隐私合规声明**：每季度检查一次 SDK 更新日志，确认新版本是否新增了数据收集项，及时更新隐私政策。
8. **建立权限申请日志埋点**：记录每次权限申请的结果（同意/拒绝/不再询问），用于分析功能使用率和优化权限申请时机。

## 常见坑点

1. **targetSdk 34 未适配前台服务类型，导致崩溃**：如果 `AndroidManifest.xml` 中 Service 未声明 `foregroundServiceType`，或声明的类型与实际调用 `startForeground()` 时的类型不一致，应用在 Android 14 上会直接崩溃。
2. **使用 `READ_MEDIA_IMAGES` 替代 `READ_EXTERNAL_STORAGE` 但仍在 Android 14 上被限制**：Android 14 引入了「部分照片访问」，即使申请了 `READ_MEDIA_IMAGES`，用户也可以选择仅授权部分照片。应用必须处理查询结果为空或部分为空的情况。
3. **隐私政策中遗漏了第三方 SDK 的数据收集行为**：很多开发者只关注自己代码中的数据收集，忽略了集成的推送、统计、广告 SDK 也会收集设备信息、位置、应用列表等数据。
4. **后台启动前台服务未捕获异常**：在 Android 14 上，后台启动前台服务可能抛出 `ForegroundServiceStartNotAllowedException`。如果未做异常处理，应用会崩溃。
5. **隐式 Intent 发送给内部组件未声明 `exported="false"`**：Android 14 对此类情况会抛出 `SecurityException`。所有内部组件如果包含 `<intent-filter>`，必须显式声明 `exported` 属性。
6. **Photo Picker 返回的 URI 权限在应用重启后失效**：如果应用需要长期访问选中的图片，应在收到 URI 后使用 `ContentResolver.takePersistableUriPermission()` 获取持久权限，或将图片复制到应用私有目录。
7. **未处理用户撤销部分照片访问权限的场景**：在 Android 14 上，用户可以随时在系统设置中撤销某张照片的访问权限。应用再次通过 `ContentResolver` 查询时，该照片不会出现在结果中，但应用缓存中可能仍保留旧数据，导致访问失败。

## 知识延伸

1. **欧盟 GDPR 与国内《个人信息保护法》**：除了满足应用商店的合规检测，出海应用还需遵守 GDPR 的「数据最小化」「目的限制」「存储期限限制」原则；国内应用则需遵守《个人信息保护法》中关于敏感个人信息、自动化决策、跨境数据传输的规定。
2. **Apple 的 ATT（App Tracking Transparency）与 Google 的 Privacy Sandbox**：随着 iOS 的 ATT 和 Android 的 Privacy Sandbox 推进，基于设备标识符（IMEI、Android ID、IDFA）的广告追踪将受到越来越严格的限制。开发者应提前布局基于第一方数据的用户运营体系。
3. **TikTok / 微信的隐私合规最佳实践**：头部应用通常采用「模块化隐私政策」设计，即每个功能模块在首次使用时单独展示该模块的数据收集说明，而不是在首次启动时一次性展示冗长的隐私政策全文。这种设计显著提升了用户同意率。
4. **Android 15 的隐私方向预览**：Android 15 预计将进一步收紧后台启动 Activity 的限制、强化对侧载应用的权限审查、并可能引入更严格的剪贴板访问控制。开发者应保持对预览版 API 的关注。
5. **隐私计算与联邦学习**：在数据合规要求日益严格的背景下，如何在「不收集原始数据」的前提下实现个性化推荐和模型训练，成为高级技术方向。联邦学习、差分隐私、同态加密等技术正在从学术界走向工业界。

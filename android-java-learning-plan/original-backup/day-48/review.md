# 第四十八天习题逐题讲解与评分标准

## 评分标准（共 8 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| Photo Picker 集成 | 20% | 权限移除彻底、URI 持久化处理正确、裁剪流程完整 |
| 前台服务适配 | 20% | 类型声明正确、异常捕获和降级方案完善、通知交互合理 |
| 隐私合规意识 | 20% | 自查清单完整、SDK 审计到位、同意/撤回机制设计合理 |
| 源码理解 | 20% | 对 AMS 限制条件、deferred 机制、近期交互判断回答准确 |
| 工程化与深度思考 | 20% | 无障碍适配方案可行、跨国合规对比有见解、Intent 安全改造正确 |

---

## 习题 1：Photo Picker 完整改造

### 参考答案

```kotlin
class AvatarPicker(private val activity: AppCompatActivity) {

    private val pickMedia = activity.registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { copyToPrivateAndCrop(it) }
    }

    fun launch() {
        pickMedia.launch(
            PickVisualMediaRequest(
                ActivityResultContracts.PickVisualMedia.ImageOnly
            )
        )
    }

    private fun copyToPrivateAndCrop(sourceUri: Uri) {
        val inputStream = activity.contentResolver.openInputStream(sourceUri)
        val destFile = File(activity.filesDir, "avatar/original.jpg").apply {
            parentFile?.mkdirs()
        }
        inputStream?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        val destinationUri = Uri.fromFile(File(activity.filesDir, "avatar/cropped.jpg"))
        UCrop.of(Uri.fromFile(destFile), destinationUri)
            .withAspectRatio(1f, 1f)
            .withOptions(UCrop.Options().apply {
                setCircleDimmedLayer(true)
            })
            .start(activity)
    }
}
```

### 核心思路分析

- Photo Picker 返回的 URI 是临时授权，应用退出后可能失效。因此必须先将图片复制到应用私有目录（`filesDir`），再对本地文件进行裁剪。
- `AndroidManifest.xml` 中必须完全移除 `READ_EXTERNAL_STORAGE`、`READ_MEDIA_IMAGES` 等存储权限声明。
- UCrop 需要传入本地文件 URI，不能直接使用 Photo Picker 返回的 `content://` URI。

### 常见错误提醒

- 直接用 Photo Picker 返回的 URI 传递给 UCrop，导致 UCrop 因权限不足崩溃。
- 未移除 Manifest 中的 `READ_EXTERNAL_STORAGE`，应用商店审核要求提供使用声明视频。
- 复制文件时未使用 `use { }` 自动关闭流，导致文件句柄泄漏。

---

## 习题 2：前台服务合规适配

### 参考答案

```xml
<!-- AndroidManifest.xml -->
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />

<service
    android:name=".RideTrackingService"
    android:foregroundServiceType="location"
    android:exported="false" />
```

```kotlin
class RideTrackingService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification(isPaused = false)
        startForeground(1, notification)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(isPaused: Boolean): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("正在记录骑行轨迹")
            .setContentText(if (isPaused) "已暂停" else "骑行中")
            .setSmallIcon(R.drawable.ic_notification)
            .addAction(R.drawable.ic_pause, "暂停", pausePendingIntent)
            .addAction(R.drawable.ic_stop, "结束", stopPendingIntent)
            .build()
    }
}

fun startRideService(context: Context) {
    try {
        ContextCompat.startForegroundService(context, Intent(context, RideTrackingService::class.java))
    } catch (e: ForegroundServiceStartNotAllowedException) {
        NotificationManagerCompat.from(context).notify(
            2,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setContentTitle("骑行记录已暂停")
                .setContentText("请点击通知重新打开 App 继续记录")
                .setSmallIcon(R.drawable.ic_notification)
                .setContentIntent(openAppPendingIntent)
                .build()
        )
    }
}
```

### 核心思路分析

- `foregroundServiceType="location"` 必须与实际业务匹配，不能用 `dataSync` 替代。
- `FOREGROUND_SERVICE_LOCATION` 是 Android 14 新增的权限，必须在 Manifest 中声明。
- 后台启动前台服务时必须捕获 `ForegroundServiceStartNotAllowedException`，并提供用户可感知的降级方案。

### 常见错误提醒

- `foregroundServiceType` 声明为 `dataSync` 但实际做定位，导致审核被拒。
- 未捕获异常，后台启动时直接崩溃。
- 通知中没有提供暂停/结束等交互按钮，用户体验差。

---

## 习题 3：隐私合规自查清单

### 参考答案

**自查报告模板**：

| 类别 | 项目 | 状态 | 备注 |
|------|------|------|------|
| 权限 | `CAMERA` | 使用中 | 头像拍摄、扫码 |
| 权限 | `ACCESS_FINE_LOCATION` | 使用中 | 骑行轨迹记录 |
| 权限 | `READ_EXTERNAL_STORAGE` | **待移除** | 已改用 Photo Picker |
| 权限 | `RECORD_AUDIO` | 未使用 | 旧版本语音评论已下线，应移除 |
| 数据 | 设备信息（Android ID、OAID） | 已声明 | 用于统计分析和崩溃上报 |
| 数据 | 位置信息 | 已声明 | 骑行记录功能 |
| 数据 | 剪贴板内容 | **未声明** | 分享功能读取链接，需补充 |
| SDK | Firebase Crashlytics | 已声明 | 崩溃上报 |
| SDK | 某广告 SDK | 已声明 | 收集 IMEI、MAC、应用列表 |
| SDK | 某推送 SDK | **未声明** | 需补充到隐私政策 |

**整改建议**：
1. 移除 `READ_EXTERNAL_STORAGE` 和 `RECORD_AUDIO` 权限声明。
2. 在隐私政策中补充剪贴板读取说明和某推送 SDK 的数据收集行为。
3. 在设置页增加「权限管理」「账号注销」「关闭个性化推荐」入口。

### 核心思路分析

- 自查清单应覆盖权限、数据、SDK 三个维度，并与代码、Manifest、隐私政策三方交叉验证。
- 未使用的权限不仅会增加审核风险，还会降低用户对应用的信任度。

### 常见错误提醒

- 只检查了自己代码中的权限申请，忽略了第三方 SDK 在 Manifest 中合并的权限。
- 隐私政策中只写了"我们使用第三方 SDK"，没有列出具体 SDK 名称和数据项。

---

## 习题 4：源码阅读 — ActivityManager

### 参考答案

1. **后台应用仍可启动前台服务的条件**（基于 AOSP 源码逻辑）：
   - 应用当前有可见的 Activity（`hasVisibleActivity`）。
   - 应用当前已有正在运行的前台 Service。
   - 设备处于解锁状态，且用户在过去约 10 秒内与应用有过交互（如点击通知、打开应用）。
   - 应用收到了高优先级 FCM 消息（`highPriority`）。
   - 应用是设备管理员（Device Owner / Profile Owner）。
   - 应用正在进行蓝牙 LE 扫描、Wi-Fi 扫描等系统允许的后台活动。

2. **`FOREGROUND_SERVICE_DEFERRED`**：
   - 这是 Android 14 引入的一种前台服务通知延迟机制。
   - 当服务类型为 `dataSync` 或 `mediaPlayback` 时，应用可以在 `startForeground()` 时传入 `FOREGROUND_SERVICE_DEFERRED` 标志。
   - 系统会在用户不太可能被打扰的时机（如屏幕关闭、应用不在前台）再展示前台服务通知。
   - 这减少了前台服务通知对用户的频繁打扰，但服务本身仍需在后台正常运行。

3. **"用户近期与 App 交互"的判断**：
   - 系统通过 `ActivityManagerService` 中的 `mLastInteractionTime` 或类似机制记录用户最后一次与应用窗口交互的时间。
   - 通常时间窗口为 **10 秒**。如果用户在过去 10 秒内点击过应用窗口或与应用通知交互，则认为"近期有交互"。
   - 具体时间窗口可能因系统版本和 OEM 定制而略有差异。

### 核心思路分析

- 理解 AMS 的权限检查逻辑有助于设计更健壮的前台服务启动策略，避免在后台直接调用 `startForegroundService()` 导致崩溃。
- `FOREGROUND_SERVICE_DEFERRED` 是一种用户体验优化机制，但不能用于规避前台服务的限制。

### 常见错误提醒

- 误以为只要应用在前台最近 1 分钟内启动过，后台就可以随时启动前台服务。实际上时间窗口通常只有 10 秒。
- 混淆 `FOREGROUND_SERVICE_DEFERRED` 和后台任务调度（WorkManager），前者仍然是前台服务，只是通知延迟展示。

---

## 习题 5：无障碍适配

### 参考答案

**问题描述**：
在 Android 14 中，系统支持非线性字体缩放，最大可达 200%。一个固定高度为 48dp、显示两行文字的 TextView，在字体放大后可能出现：
- 文字被截断（只显示部分文字）。
- 行与行之间重叠，导致可读性极差。
- 底部按钮或其他相邻视图被文字覆盖。

**兼容性布局方案**：

```xml
<TextView
    android:id="@+id/tv_description"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:minHeight="48dp"
    android:maxLines="3"
    android:ellipsize="end"
    android:textSize="14sp"
    android:lineHeight="20sp" />
```

**代码动态适配**（可选）：

```kotlin
val fontScale = resources.configuration.fontScale
if (fontScale > 1.3f) {
    textView.maxLines = 4
}
```

### 核心思路分析

- 固定高度布局在字体缩放场景下极易出问题，应优先使用 `wrap_content` + `minHeight` 的组合。
- `maxLines` 和 `ellipsize="end"` 可以防止文字无限扩展，破坏整体布局。
- 对于关键信息（如按钮文字、提示文案），应确保在 200% 字体缩放下仍然完整可读。

### 常见错误提醒

- 仅将固定高度改为 `wrap_content`，但未设置 `minHeight`，导致字体正常大小时高度过小。
- 未设置 `ellipsize`，文字超出后直接被截断，用户无法知道后面还有内容。

---

## 习题 6：SDK 合规审计

### 参考答案

1. **代码层面控制收集行为**：
   - **延迟初始化**：在用户同意隐私政策之前，不初始化广告 SDK。将初始化代码放在用户点击「同意」之后执行。
   - **配置关闭**：通过 SDK 提供的 API 关闭个性化广告。例如：
     ```kotlin
     AdConfig.setPersonalizedAdsEnabled(false)
     AdConfig.setAppListCollectionEnabled(false)
     ```
   - **动态权限控制**：如果 SDK 需要读取设备信息，确保仅在用户授权 `READ_PHONE_STATE` 后才调用相关 API。

2. **隐私政策披露**：
   - 明确列出 SDK 名称：如「XX 广告 SDK」。
   - 列出收集的具体字段：IMEI、MAC 地址、应用列表、设备型号、操作系统版本。
   - 说明用途：广告投放、效果归因、反欺诈。
   - 说明共享方：该 SDK 运营方（XX 公司）。
   - 说明保留期限：通常为 30-90 天。

3. **用户拒绝个性化广告的降级策略**：
   - 展示非个性化广告（上下文广告，基于应用内容而非用户画像）。
   - 如果用户完全拒绝广告追踪，可以隐藏广告位，用其他内容（如应用内推荐）填充。
   - 记录用户偏好，下次启动时不再请求个性化广告。

### 核心思路分析

- 广告 SDK 是隐私合规的重灾区，很多应用因为广告 SDK 超范围收集数据而被应用商店下架。
- 延迟初始化和配置关闭是最有效的代码层面控制手段，必须在用户同意前严格执行。

### 常见错误提醒

- 在 `Application.onCreate()` 中无条件初始化广告 SDK，即使用户尚未同意隐私政策。
- 隐私政策中只写"我们使用广告 SDK"，没有列出具体收集的数据项。

---

## 习题 7：隐式 Intent 安全加固

### 参考答案

**改造前（隐式 Intent，存在安全风险）**：

```java
Intent intent = new Intent("com.example.news.INTERNAL_ACTION");
intent.putExtra("data", sensitiveData);
startActivity(intent);
```

**改造后（显式 Intent，安全）**：

```java
Intent intent = new Intent(context, InternalActivity.class);
intent.putExtra("data", sensitiveData);
startActivity(intent);
```

**Manifest 配置**：

```xml
<activity
    android:name=".InternalActivity"
    android:exported="false">
    <intent-filter>
        <action android:name="com.example.news.INTERNAL_ACTION" />
        <category android:name="android.intent.category.DEFAULT" />
    </intent-filter>
</activity>
```

**为什么能防止 Intent 拦截攻击**：
- 当组件声明 `exported="false"` 时，只有同一 UID 的应用（即应用自身）才能通过显式 Intent 启动该组件。
- 恶意应用无法通过发送匹配的隐式 Intent 来劫持或注入该组件，因为系统会拒绝外部应用对该非导出组件的访问。
- 显式 Intent 直接指定了目标组件的类名，消除了 Intent 匹配过程中的不确定性，进一步降低了被拦截的风险。

### 核心思路分析

- Android 14 强制要求内部组件的隐式 Intent 必须配合 `exported="false"`，这是为了防止「Intent 劫持」和「Intent 注入」攻击。
- 最佳实践是：内部通信全部使用显式 Intent，并给所有内部组件设置 `exported="false"`。

### 常见错误提醒

- 只修改了代码中的 Intent 为显式，但忘记在 Manifest 中设置 `exported="false"`。
- 给需要被外部应用调用的组件（如分享入口）错误地设置了 `exported="false"`，导致功能失效。

---

## 习题 8：跨国隐私合规对比

### 参考答案

| 维度 | GDPR（欧盟） | CCPA（美国加州） | 中国《个人信息保护法》 |
|------|-------------|-----------------|----------------------|
| **同意机制** | **Opt-in（明确同意）**：收集个人数据前必须获得用户的明确同意，且同意可随时撤回。 | **Opt-out（选择退出）**：默认可以收集，但必须提供"拒绝出售/分享个人信息"的选项。 | **告知-同意**：处理个人信息前应向个人告知并取得同意；处理敏感个人信息需取得**单独同意**。 |
| **删除权** | **Right to Erasure（被遗忘权）**：用户有权要求删除其个人数据，控制者有义务在特定情况下执行。 | **Right to Delete**：用户有权要求删除其个人信息，但范围较 GDPR 窄，企业有更多豁免理由。 | **删除权**：个人有权要求个人信息处理者删除其个人信息；处理者应在规定期限内删除。 |
| **跨境传输** | 要求目标国家/地区通过"充分性认定"，或签署欧盟委员会批准的标准合同条款（SCC）。 | 相对宽松，主要关注企业是否提供了 Opt-out 机制，对跨境传输本身限制较少。 | 要求关键信息基础设施运营者和处理大量个人信息的企业进行**安全评估**；其他企业可通过**标准合同**或**专业机构认证**实现跨境传输。 |

### 核心思路分析

- GDPR 是全球最严格的隐私法规，其「明确同意」和「被遗忘权」对产品设计影响最大。
- CCPA 更侧重于消费者对企业出售其个人信息的控制权，同意机制是 Opt-out 而非 Opt-in。
- 中国《个保法》在同意机制上接近 GDPR，但在跨境传输方面增加了安全评估和标准合同等要求，出海企业需特别关注。

### 常见错误提醒

- 将 GDPR 的 Opt-in 机制直接套用到 CCPA 合规上，导致美国用户体验过度打扰。
- 忽视中国《个保法》对敏感个人信息的定义（如人脸、行踪轨迹、金融账户），未做单独同意处理。
- 认为只要在国内运营就不需要关注 GDPR，忽略了欧盟用户可能通过 VPN 或应用商店下载应用的情况。

# 第十七天 作业批改标准

## 评分维度（满分 100）

| 维度 | 权重 | 评分标准 |
|------|------|----------|
| 源码阅读 | 20% | 能说明 `MediaProvider` 通过 `AppOpsManager` / `PackageManager` 校验权限；理解 Scoped Storage 的过滤逻辑（`MediaColumns.IS_TRASHED`、`DATA` 路径过滤等）。 |
| MediaStore 实现 | 20% | 代码正确处理 `IS_PENDING`、版本分支清晰、兼容 Android 9 及以下、返回结果准确、异常处理完善。 |
| 适配方案 | 20% | Checklist 完整，`MANAGE_EXTERNAL_STORAGE` 申请流程正确，对 Google Play 政策有基本认知，替代方案合理。 |
| SAF 设计 | 20% | 持久化权限使用正确，备份流程可重入，对 `DocumentFile` 性能瓶颈有认知。 |
| 场景思考 | 20% | 相机应用的保存策略合理，能区分 MediaStore 与 File API 的适用边界，SD 卡方案可行。 |

## 逐题讲解

### 练习 1：源码阅读

**参考答案：**

1. `MediaProvider` 在 `query()` 中通过 `checkCallingUriPermission` 与 `AppOpsManager` 判断调用者是否有 `READ_EXTERNAL_STORAGE` 或细分媒体权限（`READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` / `READ_MEDIA_AUDIO`）。具体流程为：先检查 UID 是否有权限，再通过 `AppOpsManager.noteProxyOpNoThrow()` 检查应用操作记录，最终决定是否返回该行数据。
2. Scoped Storage 下，`MediaStore` 只索引媒体类型（图片、视频、音频、下载），非媒体文件不会出现在查询结果中；过滤逻辑在 `ModernMediaScanner` 的 MIME-type 白名单中实现，扫描时会根据文件扩展名和 MIME 类型决定是否插入数据库。
3. `setRequireOriginal()` 用于请求访问原始文件（未经 HEIC 转换或编辑的原始图像），在 `MediaProvider` 中会返回带有 `original` 路径的 URI。专业摄影类应用、RAW 图像处理应用需要用到这个 API。

**核心思路分析：**
本题考查对 AOSP 源码的理解深度。`MediaProvider` 不仅是 ContentProvider，还承担了权限网关的角色。Scoped Storage 的过滤并非在 `query()` 中简单加 WHERE 条件，而是在扫描阶段就决定哪些文件进入索引。`setRequireOriginal()` 是 Android 10 引入的进阶 API，容易被忽略。

**常见错误提醒：**
- 误以为 `MediaProvider` 只检查 `READ_EXTERNAL_STORAGE`，忽略 Android 13 的细分权限。
- 将过滤逻辑说成在 `query()` 中通过 `DATA` 路径过滤，实际上 `DATA` 路径在 Android 10+ 已不可靠。

### 练习 2：编码实践

**参考答案骨架：**

```kotlin
object MediaStoreSaver {
    fun saveBitmap(context: Context, bitmap: Bitmap, displayName: String): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/MyApp")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
            ) ?: return null
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                } ?: run {
                    Log.e("MediaStoreSaver", "openOutputStream returned null")
                    return null
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                uri
            } catch (e: Exception) {
                Log.e("MediaStoreSaver", "Failed to save bitmap", e)
                null
            }
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
            val file = File(dir, "MyApp/$displayName").apply { parentFile?.mkdirs() }
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
            Uri.fromFile(file)
        }
    }
}
```

**核心思路分析：**
Android 10+ 必须使用 `IS_PENDING` 机制，否则图库会在文件尚未写完时就尝试读取，导致显示损坏或不可见。`openOutputStream` 返回 null 的情况虽然不常见，但在存储空间不足或 URI 失效时可能发生，必须处理。

**常见错误提醒：**
- 在 Android 10+ 仍然使用 `File` API 直接写入公共目录，导致 `FileNotFoundException`。
- 忘记调用 `IS_PENDING = 0`，导致图库中无法看到新保存的图片。
- 未处理 `openOutputStream` 返回 null 的异常情况。

### 练习 3：适配题

**参考答案要点：**

1. 必须替换的 API：
   - `Environment.getExternalStorageDirectory()` → `Context.getExternalFilesDir()` 或 MediaStore / SAF
   - `File.listFiles()` 遍历公共目录 → MediaStore 查询或 SAF
   - 直接修改其他应用文件 → 使用 `Intent.createEditIntent()` 或 SAF

2. `MANAGE_EXTERNAL_STORAGE` 申请：
   - 在 `AndroidManifest.xml` 中声明权限。
   - 引导用户到系统设置页 `Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION`。
   - Google Play 要求提交使用声明，仅限文件管理器、杀毒、备份等核心场景。审批不通过的替代方案：将应用功能拆分为“文件管理器”与“普通功能”，或改用 SAF 完成所有文件操作。

3. “打开”和“分享”功能：
   - 使用 `FileProvider` 生成 `content://` URI，通过 `Intent.ACTION_VIEW` 或 `Intent.ACTION_SEND` 分享。
   - 若文件在共享存储中，也可直接使用 `MediaStore` 返回的 URI。

4. 批量重命名：
   - SAF 不是唯一选择，但是最合规的选择。
   - 性能优化：通过 `ContentResolver.openFileDescriptor()` 获取 `ParcelFileDescriptor` 后使用 NIO 通道操作，避免 `DocumentFile` 的高频 IPC。

**核心思路分析：**
文件管理器是 Scoped Storage 下最受影响的品类。适配的核心思路是：能用 SAF 解决的就不用 `MANAGE_EXTERNAL_STORAGE`，因为后者审批门槛极高且用户体验差。

**常见错误提醒：**
- 误以为 `MANAGE_EXTERNAL_STORAGE` 可以无限制申请，不了解 Google Play 的审批门槛。
- 未提供 `FileProvider` 配置，导致分享功能在 Android 7.0+ 崩溃。

### 练习 4：设计题

**参考答案要点：**

1. 持久化权限：使用 `takePersistableUriPermission()` 保存权限；定期检查 `contentResolver.persistedUriPermissions` 确认权限未失效。
2. `DocumentFile` 封装了完整的树遍历与元数据读取，但每个操作都是一次 IPC；大文件写入应直接使用 `ContentResolver.openOutputStream(targetUri, "w")` 获取流后写入。
3. 如果目标目录是网络存储（如 Google Drive），大文件上传应注意：
   - 网络存储的写入流可能不是本地文件系统流，直接写入大文件可能导致内存溢出或超时。
   - 建议分块上传，或在本地先创建临时文件，再通过系统提供的同步机制上传。

**核心思路分析：**
SAF 的持久化权限是其最大优势，但性能是最大短板。设计备份功能时，必须在“用户体验（无需重复授权）”与“性能（避免高频 IPC）”之间取得平衡。

**常见错误提醒：**
- SAF 授权后未持久化权限，应用重启后无法访问用户之前选择的目录。
- 使用 `DocumentFile` 逐字节写入大文件，导致备份过程极慢。

### 练习 5：场景思考题

**参考答案要点：**

1. 照片保存必须使用 MediaStore，因为系统图库依赖 MediaStore 索引。若使用直接 File API，即使文件保存到 `DCIM/`，图库也可能无法立即识别（尤其是 Android 10+）。
2. 代码统一方案：封装一个 `PhotoSaver` 工具类，内部按版本分支处理。Android 10+ 使用 MediaStore + `IS_PENDING`；Android 9 及以下使用 `File` + `MediaScannerConnection.scanFile`。
3. “保存到 SD 卡”：若 SD 卡是可移除存储，Android 5.0+ 可通过 `Context.getExternalFilesDirs()` 获取所有外部存储路径，但可移除存储的 App-specific 目录在应用卸载时不会自动删除。若需要保存到 SD 卡的公共目录，SAF 是唯一合规选择。

**核心思路分析：**
相机应用是 MediaStore 最典型的使用场景。本题考查的是“合规性”与“用户体验”的平衡：MediaStore 保证图库可见，但写入流程稍复杂；直接 File API 简单但可能导致图库不可见。

**常见错误提醒：**
- 在 Android 10+ 仍使用 `File` API 保存到 `DCIM/`，导致图库延迟识别或无法识别。
- 未区分内部存储与可移除 SD 存储的生命周期差异。

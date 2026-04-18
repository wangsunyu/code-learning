# 第十七天 课后练习

## 1. 源码阅读：MediaProvider 的权限检查

在 AOSP 源码中阅读 `MediaProvider.java`（或 `ModernMediaScanner`），回答以下问题：

- 当应用通过 `ContentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ...)` 查询时，`MediaProvider` 是如何判断应用是否有权访问某张图片的？请说明 `AppOpsManager`、`PackageManager` 与 `checkCallingUriPermission` 的协作关系。
- 在 Android 10+ 的 Scoped Storage 模式下，`MediaStore` 查询结果是否会自动过滤掉其他应用的非媒体文件（如 `.txt`、`.apk`）？过滤逻辑在哪里实现？请指出具体的类或方法名。
- `MediaStore.setRequireOriginal()` 的作用是什么？它在 `MediaProvider` 中如何影响返回的 `Uri`？什么类型的应用需要用到这个 API？

## 2. 编码实践：使用 MediaStore 保存 Bitmap

编写一个工具类 `MediaStoreSaver`，实现将 `Bitmap` 保存到 `DCIM/MyApp/` 目录：

- Android 10+ 使用 `MediaStore.Images.Media` + `IS_PENDING` 标志，确保写入完成前图库不可见，写入完成后立即可见。
- Android 9 及以下使用 `File` 直接写入 `Environment.getExternalStoragePublicDirectory(DIRECTORY_DCIM)`，并发送 `MediaScannerConnection.scanFile` 广播通知系统索引。
- 返回保存后的 `Uri` 或 `File` 路径。
- 额外要求：处理保存过程中 `openOutputStream` 返回 null 的异常情况，并打印日志。

## 3. 适配题：Scoped Storage 迁移方案

假设你维护一个文件管理器应用，targetSdkVersion 需要从 29 升级到 33。请列出完整的存储适配 checklist：

- 哪些原有 API 必须替换？请给出替换前后的代码对比。
- 如何申请 `MANAGE_EXTERNAL_STORAGE`？Google Play 的审批条件是什么？如果审批不通过，有什么替代方案？
- 对于用户已下载的文件，如何在 Scoped Storage 下继续提供“打开”和“分享”功能？请说明 `FileProvider` 与 `content://` URI 的使用方式。
- 如果应用需要批量重命名用户目录中的文件，SAF 是否是唯一选择？有无性能优化方案？请讨论 `DocumentFile` 与 `ContentResolver.openFileDescriptor()` 的适用边界。

## 4. 设计题：基于 SAF 的文档备份功能

设计一个“文档备份”功能：

- 用户通过 SAF 选择目标目录（如 Google Drive、SD 卡）。
- 应用定期将本地数据库导出为 `.db` 文件并复制到该目录。
- 要求应用重启后仍能访问该目录，无需用户再次授权。
- 讨论：SAF 的 `DocumentFile` 与 `ContentResolver.openOutputStream()` 在性能与兼容性上的差异。如果目标目录是网络存储（如 Google Drive），大文件上传应注意什么问题？

## 5. 场景思考题：相机应用的照片保存策略

你正在开发一款相机应用，用户拍摄的照片需要满足以下需求：

- 照片必须能被系统图库立即识别。
- 应用自身需要快速读取最近拍摄的照片用于缩略图展示。
- 用户可以选择将照片保存到 SD 卡（如果存在）。

请设计完整的保存与读取方案：

- 使用 MediaStore 还是直接 File API？为什么？
- 如何在 Android 10+ 和 Android 9 及以下保持代码统一？
- 如果需要支持“保存到 SD 卡”，SAF 是否是唯一选择？

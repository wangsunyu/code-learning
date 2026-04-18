# 第十七天：文件存储、MediaStore、SAF、Scoped Storage Android 10+ 适配

## 学习目标

1. 掌握 Android 文件系统的分区模型（Internal / External / App-specific / Shared Storage），理解不同分区的生命周期、可见性与权限要求。
2. 深入理解 Scoped Storage（Android 10+）对 `READ/WRITE_EXTERNAL_STORAGE` 权限的重定义，掌握 targetSdk 29/30/33 的适配差异。
3. 熟练使用 MediaStore API 进行媒体文件的增删改查，理解 `IS_PENDING`、`IS_TRASHED`、`RELATIVE_PATH` 等关键字段的语义与使用时机。
4. 掌握 Storage Access Framework（SAF）的文档树授权与持久化 URI 机制，能够在应用重启后恢复对用户目录的访问权限。
5. 建立完整的文件存储选型与适配方法论，能够针对文件管理器、相机、社交分享等不同场景给出合理的存储方案。

## 核心概念

### 一、Android 存储分区模型

Android 文件系统从应用视角可分为四大分区：

- **内部存储（Internal Storage）**：`/data/data/<package>/`，始终私有，无需任何权限即可读写，卸载应用时自动删除。适合保存用户配置、敏感数据库、小型缓存文件。空间通常较小（由设备厂商决定），不应存放大量数据。
- **应用专属外部存储（App-specific External）**：`/Android/data/<package>/files/` 和 `/Android/obb/<package>/`。Android 4.4+ 开始无需权限即可访问，对其他应用不可见（Android 7.0+），卸载时删除。适合保存大型缓存、下载的视频包、日志文件。
- **共享存储（Shared Storage）**：`DCIM/`、`Pictures/`、`Download/`、`Music/`、`Movies/`、`Documents/` 等。所有应用可读（受 Scoped Storage 限制），卸载不删除。用户通过系统文件管理器可直接访问。
- **系统分区（System Partitions）**：`/system`、`/vendor`、`/product` 等，普通应用只读，无法写入。

从 Android 10 开始，共享存储的访问模型发生了根本性变化。应用不再能自由遍历外部存储的根目录，也不能随意修改其他应用创建的文件。这一变化被称为 **Scoped Storage（分区存储）**。

### 二、Scoped Storage 的演进与适配

- **Android 9 及以下（targetSdk <= 28）**：`WRITE_EXTERNAL_STORAGE` 权限授予对整个外部存储的写权限。应用可以使用 `File` API 直接读写 `Environment.getExternalStorageDirectory()` 下的任意目录。
- **Android 10（targetSdk 29）**：默认启用 Scoped Storage。应用只能访问自己创建的文件，以及通过 MediaStore 访问的媒体文件。可通过 `AndroidManifest.xml` 中声明 `android:requestLegacyExternalStorage="true"` 临时回退到旧模式。
- **Android 11（targetSdk 30）**：强制 Scoped Storage，`requestLegacyExternalStorage` 完全失效。引入 `MANAGE_EXTERNAL_STORAGE` 权限（需特殊审批），仅允许文件管理器、杀毒软件、备份工具等核心场景申请。
- **Android 13+（targetSdk 33）**：进一步细分媒体权限，引入 `READ_MEDIA_IMAGES`、`READ_MEDIA_VIDEO`、`READ_MEDIA_AUDIO`，取代原有的 `READ_EXTERNAL_STORAGE`。

适配策略总结：
- 新开发的应用应彻底放弃 `requestLegacyExternalStorage` 和 `Environment.getExternalStorageDirectory()`。
- 需要访问用户照片/视频/音频时，使用 MediaStore + 细分权限。
- 需要访问用户文档（PDF、Word 等）时，使用 SAF（`Intent.ACTION_OPEN_DOCUMENT` / `ACTION_OPEN_DOCUMENT_TREE`）。
- 仅在文件管理器等极少数场景下申请 `MANAGE_EXTERNAL_STORAGE`，且需通过 Google Play 的使用声明审批。

### 三、MediaStore 架构与使用

MediaStore 是 ContentProvider 的封装，将媒体文件元数据索引到 SQLite 数据库（路径通常为 `/data/data/com.android.providers.media/databases/external.db`）。应用通过 `ContentResolver` 查询该索引，而非直接扫描文件系统。

关键 URI：
- `MediaStore.Images.Media.EXTERNAL_CONTENT_URI`
- `MediaStore.Video.Media.EXTERNAL_CONTENT_URI`
- `MediaStore.Audio.Media.EXTERNAL_CONTENT_URI`
- `MediaStore.Downloads.EXTERNAL_CONTENT_URI`（Android 10+）

关键字段：
- `MediaStore.MediaColumns.DISPLAY_NAME`：文件名（如 `photo.jpg`）。
- `MediaStore.MediaColumns.MIME_TYPE`：MIME 类型（如 `image/jpeg`）。
- `MediaStore.MediaColumns.RELATIVE_PATH`：相对路径（Android 10+，如 `DCIM/MyApp`）。
- `MediaStore.MediaColumns.IS_PENDING`：挂起标志（Android 10+）。插入时应先设为 1，写入完成后再设为 0，否则图库无法立即看到该文件。
- `MediaStore.MediaColumns.IS_TRASHED`：回收站标志（Android 11+）。
- `MediaStore.MediaColumns.DATE_TAKEN`：拍摄时间，常用于排序。
- `MediaStore.MediaColumns.SIZE`：文件大小。

查询其他应用创建的媒体文件时，Android 10+ 默认只能看到图片、视频、音频。非媒体文件（如 `.txt`、`.apk`）不会出现在 MediaStore 查询结果中，这一过滤逻辑在 `ModernMediaScanner` 的 MIME-type 白名单中实现。

### 四、Storage Access Framework (SAF)

SAF 基于 `DocumentsProvider`，允许用户通过系统文件选择器授权应用访问特定目录或文件。授权后返回的 `Uri` 可通过 `takePersistableUriPermission()` 持久化，应用重启后仍可访问。

核心 Intent：
- `Intent.ACTION_OPEN_DOCUMENT`：选择单个文件。
- `Intent.ACTION_OPEN_DOCUMENT_TREE`：选择整个目录树。
- `Intent.ACTION_CREATE_DOCUMENT`：创建新文件。

持久化权限存储在 `/data/system/urigrants.xml`，由系统服务 `UriGrantsManagerService` 管理。应用应定期检查 `contentResolver.persistedUriPermissions` 确认权限未失效。

SAF 的性能特点：
- `DocumentFile` 封装了完整的树遍历与元数据读取，但每个操作都是一次跨进程调用（IPC），性能远低于直接 `File` API。
- 大文件写入应直接使用 `ContentResolver.openOutputStream(targetUri, "w")` 获取流后写入，避免通过 `DocumentFile` 逐字节操作。
- 高频 IO（如解压 ZIP、批量复制）若必须通过 SAF 进行，可考虑通过 `ContentResolver.openFileDescriptor()` 获取 `ParcelFileDescriptor`，再使用 NIO 通道提升性能。

## 源码分析

### MediaStore 插入流程（逐行解读）

```java
// MediaStore.java
public static final class Images {
    public static final class Media implements ImageColumns {
        public static final Uri EXTERNAL_CONTENT_URI = getContentUri("external");
    }
}
```
`EXTERNAL_CONTENT_URI` 指向 `content://media/external/images/media`，是外部存储图片表的统一入口。

```java
ContentValues values = new ContentValues();
values.put(MediaStore.Images.Media.DISPLAY_NAME, "photo.jpg");
values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
values.put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/MyApp");
Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
```
底层进入 `MediaProvider.java` 的 `insert()` 方法：
1. 校验调用者是否有 `WRITE_EXTERNAL_STORAGE`（Android 9 及以下）或无需权限（Android 10+，因为应用创建的文件默认属于自己）。
2. 将元数据写入 `external.db` 的 `images` 表。
3. 在 `DCIM/MyApp/` 下创建实际文件（若目录不存在则自动创建）。
4. 返回带有 `_id` 的 `content://` URI。

### SAF 持久化权限（逐行解读）

```java
Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
startActivityForResult(intent, REQUEST_CODE_TREE);
```
系统弹出文档选择器，用户选择目标目录后，结果通过 `onActivityResult` 返回。

```java
Uri treeUri = resultData.getData();
getContentResolver().takePersistableUriPermission(
    treeUri,
    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
);
```
`takePersistableUriPermission()` 向 `UriGrantsManagerService` 注册持久化授权。即使应用进程重启，只要用户未在系统设置中撤销权限，应用仍可访问该 URI。

```java
// 应用重启后恢复访问
List<UriPermission> perms = getContentResolver().getPersistedUriPermissions();
for (UriPermission perm : perms) {
    if (perm.getUri().equals(treeUri) && perm.isWritePermission()) {
        // 权限有效
    }
}
```

## 最佳实践

1. **优先使用 App-specific 目录** 存储缓存、日志、下载文件，避免权限申请与 Scoped Storage 适配成本。
2. **共享媒体文件必须通过 MediaStore 插入**，确保其他应用能立即在图库/相册中看到，同时避免直接 `File` API 导致的 `FileNotFoundException`。
3. **批量文件操作使用 `ContentResolver.applyBatch()`**，减少 IPC 次数，提升执行效率。
4. **Android 10+ 读取其他应用创建的图片需申请 `READ_MEDIA_IMAGES`**；修改其他应用文件需使用 `Intent.createEditIntent()` 或 SAF，不可直接覆盖。
5. **SAF 授权后务必持久化权限并定期校验**，避免应用重启后因权限失效导致功能异常。

## 常见坑点

1. **直接通过 `java.io.File` 访问外部存储路径在 Scoped Storage 下会抛出 `FileNotFoundException` 或 `EACCES`**，即使持有 `READ_EXTERNAL_STORAGE`。
2. **`Environment.getExternalStorageDirectory()` 已废弃**，不应在新代码中使用，应替换为 `Context.getExternalFilesDir()` 或 MediaStore / SAF。
3. **SAF 的 `DocumentFile` 操作性能远低于直接 File API**，高频 IO（如解压 ZIP）应避免通过 SAF 进行，必要时使用 `ParcelFileDescriptor` + NIO。
4. **Android 10 的 `requestLegacyExternalStorage` 在 Android 11 无效**，不能作为长期解决方案，必须尽早迁移到 Scoped Storage。
5. **忘记将 `IS_PENDING` 从 1 改为 0** 会导致图库中无法看到新保存的图片，用户可能误以为保存失败。

## 知识延伸

- **DataStore 与文件存储的关系**：对于键值对型配置数据，优先使用 Jetpack DataStore（Preferences 或 Proto）替代 `SharedPreferences` 和手动文件读写，获得类型安全、事务性写入和异步 API。
- **Photo Picker（Android 13+）**：Google 引入了系统级照片选择器 `ACTION_PICK_IMAGES`，无需申请任何媒体权限即可让用户选择照片，是访问用户相册的推荐方式。
- **MediaStore 的 `setRequireOriginal()`**：用于请求访问原始文件（未经 HEIC 转换或编辑的原始图像），在 `MediaProvider` 中会返回带有 `original` 路径的 URI，适用于专业摄影类应用。
- **MANAGE_EXTERNAL_STORAGE 的 Google Play 审批**：该权限属于敏感权限，Google Play 要求提交详细的使用声明视频，仅批准文件管理器、备份还原、设备传输等核心功能。普通应用滥用将导致下架。

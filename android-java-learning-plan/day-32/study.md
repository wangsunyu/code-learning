# Day 32：文件存储与 Scoped Storage（Android 10+）

## 学习目标

1. 理解 Android 内部存储和外部存储的区别。
2. 掌握文件读写的基本方法。
3. 了解 Android 10+ 的 Scoped Storage 限制和适配方法。

## 前置知识

- Day 30 ~ Day 31 的内容。

---

## 1. 内部存储 vs 外部存储

### 1.1 内部存储（Internal Storage）

- 路径：`/data/data/<package>/`
- 只有本应用可以访问。
- 应用卸载时自动删除。
- 不需要权限。

```java
// 写入内部存储
String filename = "myfile.txt";
String content = "Hello, Android!";

FileOutputStream fos = openFileOutput(filename, Context.MODE_PRIVATE);
fos.write(content.getBytes());
fos.close();

// 读取
FileInputStream fis = openFileInput(filename);
BufferedReader reader = new BufferedReader(new InputStreamReader(fis));
String line = reader.readLine();
fis.close();
```

### 1.2 外部存储（External Storage）

- 路径：`/storage/emulated/0/`（即用户可见的"手机存储"）
- 其他应用可以访问（Android 10 前）。
- 应用卸载时，私有目录删除，公共目录保留。
- Android 10+ 需要 Scoped Storage 适配。

---

## 2. Scoped Storage（分区存储）

Android 10（API 29）引入，Android 11（API 30）强制执行。

### 核心变化

| Android 版本 | 行为 |
|-------------|------|
| < 10 | 申请权限后可以随意读写外部存储 |
| >= 10 | 应用只能访问自己的私有目录和特定媒体类型 |
| >= 11 | 无法通过路径直接访问其他应用的文件 |

### 应用私有目录（无需权限）

```java
// 外部存储中的应用私有目录
File externalDir = getExternalFilesDir(null);  // /storage/emulated/0/Android/data/<package>/files/
File picturesDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
```

### 公共目录（需要权限）

```java
// 使用 MediaStore API 访问公共媒体文件
ContentValues values = new ContentValues();
values.put(MediaStore.Images.Media.DISPLAY_NAME, "my_image.jpg");
values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");

Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
```

---

## 3. 完整示例：保存图片到相册

文件路径：`examples/SaveToGallery/`（完整 Android 项目）

```java
public void saveImageToGallery(Bitmap bitmap, String filename) {
    ContentValues values = new ContentValues();
    values.put(MediaStore.Images.Media.DISPLAY_NAME, filename);
    values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        values.put(MediaStore.Images.Media.IS_PENDING, 1);
    }

    Uri uri = getContentResolver().insert(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

    if (uri != null) {
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                getContentResolver().update(uri, values, null, null);
            }
            Toast.makeText(this, "已保存到相册", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
```

---

## 4. 常见坑点

1. **Android 10+ 没有适配 Scoped Storage**：直接在公共目录创建文件会失败。
2. **忘记申请权限**：Android 9 及以下需要 `WRITE_EXTERNAL_STORAGE` 权限。
3. **文件路径硬编码**：如 `/sdcard/xxx`，应使用 `Environment.getExternalStorageDirectory()`。
4. **没有处理 `IS_PENDING`**：Android 10+ 保存媒体文件时需要先标记为 pending，完成后再取消。
5. **Uri 为空没有判断**：`insert()` 可能返回 null，需要判空。

---

## 5. 今日作业

见 `exercises.md`。

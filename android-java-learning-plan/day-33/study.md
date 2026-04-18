# Day 33：Bitmap 加载与内存管理

## 学习目标

1. 理解 Bitmap 的内存占用计算。
2. 掌握 Bitmap 的高效加载方式（采样率）。
3. 了解内存不足时的处理策略。

## 前置知识

- Day 32 的内容。
- **学习顺序建议**：本节内容属于 **UI 渲染与性能优化** 范畴，与 Week 4（Day 22~28）的 UI 进阶知识关联更紧密。如果你在学习 Week 5 时感觉跳跃，可以**在学完 Week 4 后提前学习本节**，再回到 Day 29~32 的持久化内容。

---

## 1. Bitmap 内存计算

Bitmap 占用的内存 = 宽度 × 高度 × 每个像素的字节数

| 格式 | 每像素字节 | 说明 |
|------|-----------|------|
| ARGB_8888 | 4 字节 | 最高质量，最常用 |
| RGB_565 | 2 字节 | 没有透明通道，节省一半内存 |
| ARGB_4444 | 2 字节 | 质量差，已废弃 |
| ALPHA_8 | 1 字节 | 只有透明度 |

```java
// 一张 1920×1080 的 ARGB_8888 图片
int memory = 1920 * 1080 * 4;  // ≈ 8.3 MB
```

---

## 2. 高效加载大图

使用 `BitmapFactory.Options` 的 `inSampleSize` 来缩小图片：

```java
public static Bitmap decodeSampledBitmapFromResource(Resources res, int resId,
        int reqWidth, int reqHeight) {

    final BitmapFactory.Options options = new BitmapFactory.Options();
    options.inJustDecodeBounds = true;
    BitmapFactory.decodeResource(res, resId, options);

    // 计算采样率
    options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight);

    options.inJustDecodeBounds = false;
    return BitmapFactory.decodeResource(res, resId, options);
}

public static int calculateInSampleSize(BitmapFactory.Options options,
        int reqWidth, int reqHeight) {
    final int height = options.outHeight;
    final int width = options.outWidth;
    int inSampleSize = 1;

    if (height > reqHeight || width > reqWidth) {
        final int halfHeight = height / 2;
        final int halfWidth = width / 2;

        while ((halfHeight / inSampleSize) >= reqHeight
                && (halfWidth / inSampleSize) >= reqWidth) {
            inSampleSize *= 2;
        }
    }
    return inSampleSize;
}
```

---

## 3. Bitmap 复用

Android 3.0+ 支持 Bitmap 复用，减少 GC：

```java
BitmapFactory.Options options = new BitmapFactory.Options();
options.inMutable = true;
Bitmap bitmap = BitmapFactory.decodeResource(getResources(), R.drawable.image, options);

// 复用同一个内存区域加载新图片
options.inBitmap = bitmap;
Bitmap newBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.image2, options);
```

---

## 4. 完整示例：加载本地图片并显示

文件路径：`examples/BitmapLoader/`（完整 Android 项目）

```java
public class BitmapLoader {

    public static Bitmap loadBitmapFromPath(String path, int maxWidth, int maxHeight) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);

        options.inSampleSize = calculateInSampleSize(options, maxWidth, maxHeight);
        options.inJustDecodeBounds = false;

        return BitmapFactory.decodeFile(path, options);
    }

    private static int calculateInSampleSize(BitmapFactory.Options options,
            int reqWidth, int reqHeight) {
        int width = options.outWidth;
        int height = options.outHeight;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            int halfHeight = height / 2;
            int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight
                    && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }
}
```

---

## 5. 常见坑点

1. **直接加载大图**：`BitmapFactory.decodeFile()` 不设置采样率会导致 OOM。
2. **忘记设置 `inJustDecodeBounds = true`**：先获取尺寸时如果为 false，会真正加载图片。
3. **`inSampleSize` 必须是 2 的幂次**：如果不是，系统会向下取整到最近的 2 的幂次。
4. **没有回收 Bitmap**：Android 2.3 之前需要手动 `bitmap.recycle()`，之后由 GC 管理。
5. **在 UI 线程加载大图**：会导致 ANR，应放到子线程（后续学 Glide 会自动处理）。

---

## 6. 今日作业

见 `exercises.md`。

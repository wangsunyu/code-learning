# Day 33 习题讲解与评分标准

## 评分维度（练习 1：加载本地图片并缩放显示）

| 维度 | 权重 | 说明 |
|------|------|------|
| 图片加载 | 35% | 是否正确使用 BitmapFactory |
| 采样率计算 | 30% | inSampleSize 是否正确计算 |
| 内存计算 | 20% | 内存大小计算是否正确 |
| 代码规范 | 15% | Options 使用、异常处理 |

---

## BitmapLoader.java 参考答案

```java
public class BitmapLoader {

    public static Bitmap loadSampledBitmap(Resources res, int resId, int reqWidth, int reqHeight) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeResource(res, resId, options);

        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight);
        options.inJustDecodeBounds = false;

        return BitmapFactory.decodeResource(res, resId, options);
    }

    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        int width = options.outWidth;
        int height = options.outHeight;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            int halfHeight = height / 2;
            int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    public static long getBitmapMemorySize(Bitmap bitmap) {
        return bitmap.getByteCount();
    }
}
```

---

## 常见错误提醒

1. **没有设置 inJustDecodeBounds = true**：直接加载了完整图片，失去了计算采样率的意义。
2. **inSampleSize 不是 2 的幂次**：虽然可以传任意整数，但系统会向下取整到最近的 2 的幂次。
3. **忘记还原 inJustDecodeBounds = false**：第二次解码时仍然只获取边界，返回 null。
4. **getByteCount 在旧版本 API 上不可用**：Android 3.0 之前用 getRowBytes() * getHeight()。
5. **在 UI 线程加载多张图片**：即使是采样后的图片，多张同时加载也会卡顿。

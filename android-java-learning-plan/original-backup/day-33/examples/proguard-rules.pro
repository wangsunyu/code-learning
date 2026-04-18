# ProGuard/R8 规则示例：Retrofit + Gson + Room + 动态反射
# 用于 Day 33 APK 包体积优化实践

# 保留 JSON 序列化模型类的字段名和注解
-keep class com.example.app.data.model.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# 保留 Room 数据库相关类
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class *
-keepclassmembers @androidx.room.Dao class * { *; }

# 保留 Retrofit 接口（使用动态代理生成实现）
-keep interface com.example.app.network.** { *; }

# 保留行号信息，便于线上崩溃定位
-keepattributes SourceFile,LineNumberTable

# 移除所有 Log 调用（减少代码体积并提升安全性）
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
}

# 保留通过反射加载的类（如插件化框架或热修复入口）
-keep class com.example.app.hotfix.** { *; }

# 保留 Vector Drawable 使用的属性名（R8 可能会误删）
-keep public class android.support.graphics.drawable.VectorDrawableCompat { *; }

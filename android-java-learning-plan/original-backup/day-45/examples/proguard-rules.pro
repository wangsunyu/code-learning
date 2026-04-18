# ProGuard / R8 规则示例：新闻客户端（Room + Retrofit + Gson + Parcelable）
# 设计原则：只保留反射、序列化、框架边界所必需的最小集合。

# === Room ===
# 保留数据库类及其构造器，Room 需要在运行期实例化它
-keep class * extends androidx.room.RoomDatabase {
  <init>();
  <fields>;
  <methods>;
}

# 保留实体类及被 Room 注解标记的字段
-keep class * { @androidx.room.Entity <fields>; }
-keep class * { @androidx.room.Embedded <fields>; }
-keep class * { @androidx.room.Relation <fields>; }

# 保留 DAO 接口及其方法，Room 在编译期生成实现类
-keep interface * { @androidx.room.Dao <methods>; }
-keep interface * { @androidx.room.Query <methods>; }
-keep interface * { @androidx.room.Insert <methods>; }
-keep interface * { @androidx.room.Update <methods>; }
-keep interface * { @androidx.room.Delete <methods>; }

# === Retrofit ===
# 保留注解属性，Retrofit 通过反射读取 @GET、@POST 等注解
-keepattributes Signature, Exceptions, *Annotation*

# 保留服务接口及其被 retrofit2.http.* 注解标记的方法
-keep interface * { @retrofit2.http.* <methods>; }

# === Gson ===
# 保留模型类的无参构造器和字段名，Gson 通过反射完成 JSON 映射
-keep class com.example.news.model.** {
  <init>();
  <fields>;
}

# 保留 TypeToken 及其子类（如果使用泛型适配器）
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken { *; }

# === Parcelable ===
# 保留 CREATOR 字段和 Parcel 构造器，框架通过反射访问它们
-keepclassmembers class * implements android.os.Parcelable {
  public static final android.os.Parcelable$Creator CREATOR;
  public <init>(android.os.Parcel);
}

# === 行号信息：retrace 还原堆栈必需 ===
-keepattributes LineNumberTable, SourceFile

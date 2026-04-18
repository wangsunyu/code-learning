# 第五天 — ProGuard/R8 规则实战示例

# 1. Retrofit 接口：保留接口名和所有成员，防止动态代理或反射调用失败
-keep interface com.example.data.api.ApiService { *; }

# 2. DTO 包：Gson/Retrofit 通过反射实例化，类名和字段必须保留
-keep class com.example.data.dto.** { *; }

# 3. Gson 泛型模型：保留类结构和字段，确保反射解析不抛异常
-keep class com.example.data.model.BaseResponse { *; }
-keepclassmembers class com.example.data.model.BaseResponse {
    <fields>;
}

# 4. JNI native 方法：方法名必须与 so 符号一致，不能被混淆
-keepclasseswithmembernames class * {
    native <methods>;
}

# 5. 自定义 View：XML inflate 通过反射调用构造器，必须保留
-keep class com.example.ui.ChartView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# 6. Parcelable CREATOR：R8 通常自动保留，但显式声明更安全
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}

# 7. 枚举类：values() 和 valueOf(String) 可能被 R8 优化掉
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

package com.example.news;

import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Mock implementation of NewsApiService that returns static data.
 * Use this when you don't have a working API key or internet access.
 *
 * To use: in NewsRepository, replace 'retrofit.create(NewsApiService.class)'
 * with 'new MockNewsApiService()'.
 */
public class MockNewsApiService implements NewsApiService {

    @Override
    public Call<List<News>> getNews() {
        List<News> mockList = new ArrayList<>();

        mockList.add(new News(1,
                "Android 14正式发布",
                "Google发布最新Android系统，带来更强大的隐私保护和性能优化。",
                "Google正式发布了Android 14操作系统，新版本在隐私保护方面进行了重大升级，包括更精细的照片权限控制和增强的安全中心。性能方面，Android 14优化了后台管理，延长了电池续航时间。此外，新版本还改进了大屏幕设备的用户体验，为折叠屏和平板电脑提供了更好的支持。",
                "https://picsum.photos/seed/android14/400/300",
                "科技日报",
                "2024-01-15 09:30"
        ));

        mockList.add(new News(2,
                "全球智能手机市场回暖",
                "2024年第一季度全球智能手机出货量同比增长8%，市场呈现复苏迹象。",
                "根据最新市场研究报告，2024年第一季度全球智能手机出货量达到2.89亿部，同比增长8%。中国品牌的海外扩张和AI功能的普及是推动增长的主要因素。分析师预计，随着5G网络的进一步普及和折叠屏技术的成熟，全年出货量有望实现两位数增长。",
                "https://picsum.photos/seed/smartphone/400/300",
                "财经周刊",
                "2024-01-14 14:20"
        ));

        mockList.add(new News(3,
                "Kotlin成为Android开发首选",
                "Google宣布Kotlin为Android开发的首选语言，Java开发者应逐步迁移。",
                "Google在最新的开发者大会上再次强调Kotlin是Android开发的首选语言。虽然Java仍然得到完全支持，但新推出的Jetpack库和Compose UI框架都优先为Kotlin设计。对于初学者来说，直接学习Kotlin可以少走很多弯路，但对于已有Java基础的开发者，两种语言的互操作性使得迁移过程相对平滑。",
                "https://picsum.photos/seed/kotlin/400/300",
                "开发者社区",
                "2024-01-13 11:00"
        ));

        mockList.add(new News(4,
                "Room数据库最佳实践",
                "本文总结了使用Room进行本地数据存储的10个最佳实践。",
                "Room是Android官方推荐的本地数据库解决方案。最佳实践包括：1) 使用单例模式管理数据库实例；2) 在后台线程执行数据库操作；3) 使用LiveData或Flow观察数据变化；4) 合理设计实体关系；5) 使用迁移策略处理数据库版本升级；6) 预填充数据库以提高首次启动体验；7) 使用FTS4进行全文搜索；8) 利用Room的协程支持简化异步代码；9) 使用TypeConverter处理复杂类型；10) 启用查询日志进行调试。",
                "https://picsum.photos/seed/roomdb/400/300",
                "技术博客",
                "2024-01-12 16:45"
        ));

        mockList.add(new News(5,
                "Retrofit网络请求详解",
                "深入浅出讲解Retrofit的使用方法，从基础到高级技巧。",
                "Retrofit是Square公司开发的类型安全的HTTP客户端。本文从基础配置开始，逐步讲解GET/POST请求、路径参数、查询参数、请求头设置、表单提交、文件上传下载等常见场景。高级话题包括自定义Converter、Interceptor日志拦截、错误统一处理、与RxJava/Kotlin协程的集成等。掌握Retrofit可以大大简化Android应用中的网络层代码。",
                "https://picsum.photos/seed/retrofit/400/300",
                "编程之家",
                "2024-01-11 08:15"
        ));

        mockList.add(new News(6,
                "Glide图片加载库指南",
                "Glide 4.x版本核心功能介绍，助你高效加载和缓存图片。",
                "Glide是Android平台上最受欢迎的图片加载库之一。它支持GIF、WebP等多种格式，提供了强大的缓存机制和图片变换功能。本文介绍了Glide的基本用法、占位图和错误图设置、图片裁剪模式、缓存策略、预加载、缩略图、自定义Target等核心功能。对于需要处理大量图片的App，合理使用Glide可以显著提升性能和用户体验。",
                "https://picsum.photos/seed/glide/400/300",
                "移动开发",
                "2024-01-10 13:30"
        ));

        mockList.add(new News(7,
                "RecyclerView性能优化",
                "五个技巧让你的RecyclerView滑动如丝般顺滑。",
                "RecyclerView是Android开发中最常用的列表控件，但使用不当会导致卡顿。优化技巧包括：1) 使用DiffUtil高效更新列表；2) 设置固定高度避免重复测量；3) 合理使用ViewHolder缓存；4) 图片加载使用合适的尺寸；5) 避免在onBind中执行耗时操作。此外，还可以使用Paging库处理大数据集，使用ConcatAdapter实现多种类型的列表项。",
                "https://picsum.photos/seed/recyclerview/400/300",
                "性能优化专栏",
                "2024-01-09 10:00"
        ));

        mockList.add(new News(8,
                "SwipeRefreshLayout使用教程",
                "实现下拉刷新功能的最简单方式。",
                "SwipeRefreshLayout是Material Design组件库提供的下拉刷新控件。只需将RecyclerView包裹在SwipeRefreshLayout中，设置OnRefreshListener，在刷新完成后调用setRefreshing(false)即可。本文还介绍了自定义刷新指示器颜色、调整触发距离、处理嵌套滚动冲突等进阶用法。对于需要实时更新数据的新闻、社交类应用，下拉刷新是必备功能。",
                "https://picsum.photos/seed/swiperefresh/400/300",
                "UI设计",
                "2024-01-08 15:20"
        ));

        mockList.add(new News(9,
                "Android网络状态监听",
                "实时监测网络变化，提升应用健壮性。",
                "良好的网络状态处理是优质App的基础。Android提供了ConnectivityManager来检测网络状态，从Android 7.0开始推荐使用NetworkCallback进行实时监听。本文介绍了如何检测WiFi/移动数据状态、监听网络可用性变化、处理弱网环境、实现离线模式等。结合WorkManager，还可以在网络恢复时自动同步数据。",
                "https://picsum.photos/seed/network/400/300",
                "架构设计",
                "2024-01-07 09:45"
        ));

        mockList.add(new News(10,
                "Gson JSON解析实战",
                "使用Gson高效处理JSON数据，避免常见陷阱。",
                "Gson是Google提供的Java对象与JSON之间的转换库。本文讲解了基本序列化/反序列化、自定义字段命名、排除字段、处理泛型集合、自定义TypeAdapter等核心功能。常见问题包括：字段名不匹配导致的null值、日期格式解析错误、嵌套对象的处理等。结合Retrofit的converter-gson，可以无缝将API返回的JSON转换为Java对象。",
                "https://picsum.photos/seed/gson/400/300",
                "后端对接",
                "2024-01-06 11:30"
        ));

        return new MockCall<>(mockList);
    }

    /**
     * Simple mock Call implementation that delivers results on main thread.
     */
    private static class MockCall<T> implements Call<T> {
        private final T responseBody;

        MockCall(T responseBody) {
            this.responseBody = responseBody;
        }

        @Override
        public Response<T> execute() {
            return Response.success(responseBody);
        }

        @Override
        public void enqueue(final Callback<T> callback) {
            // Simulate network delay
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                callback.onResponse(MockCall.this, Response.success(responseBody));
            }, 800);
        }

        @Override
        public boolean isExecuted() {
            return false;
        }

        @Override
        public void cancel() {
        }

        @Override
        public boolean isCanceled() {
            return false;
        }

        @Override
        public Call<T> clone() {
            return new MockCall<>(responseBody);
        }

        @Override
        public okhttp3.Request request() {
            return new okhttp3.Request.Builder().url("http://mock.api/news").build();
        }

        @Override
        public okio.Timeout timeout() {
            return new okio.Timeout();
        }
    }
}

package com.example.day41;

import android.content.Context;
import com.alibaba.android.arouter.core.Warehouse;
import com.alibaba.android.arouter.facade.Postcard;
import com.alibaba.android.arouter.facade.annotation.Interceptor;
import com.alibaba.android.arouter.facade.callback.InterceptorCallback;
import com.alibaba.android.arouter.facade.template.IInterceptor;
import com.alibaba.android.arouter.facade.enums.RouteType;
import com.alibaba.android.arouter.facade.model.RouteMeta;
import com.alibaba.android.arouter.launcher.ARouter;
import com.example.day41.contract.IUserService;

/**
 * 基于注解的登录拦截器示例。
 *
 * 与 LoginInterceptor（基于 postcard.getExtra() 标记）不同，
 * 本拦截器通过反射读取目标 Activity 是否带有 @RequireLogin 注解来判断是否需要登录。
 */
@Interceptor(priority = 8, name = "annotation_login")
public class AnnotationLoginInterceptor implements IInterceptor {

    private Context context;

    @Override
    public void process(Postcard postcard, InterceptorCallback callback) {
        RouteMeta meta = Warehouse.routes.get(postcard.getPath());
        if (meta != null && meta.getType() == RouteType.ACTIVITY) {
            Class<?> destination = meta.getDestination();
            if (destination != null && destination.isAnnotationPresent(RequireLogin.class)) {
                IUserService userService = ARouter.getInstance().navigation(IUserService.class);
                if (userService == null || !userService.isLoggedIn()) {
                    callback.onInterrupt(new RuntimeException("该页面需要登录"));
                    ARouter.getInstance().build("/user/login").navigation(context);
                    return;
                }
            }
        }
        callback.onContinue(postcard);
    }

    @Override
    public void init(Context context) {
        this.context = context;
    }
}

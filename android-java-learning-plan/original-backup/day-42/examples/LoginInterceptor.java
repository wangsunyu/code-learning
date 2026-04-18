package com.example.day42;

import android.content.Context;
import com.alibaba.android.arouter.facade.Postcard;
import com.alibaba.android.arouter.facade.annotation.Interceptor;
import com.alibaba.android.arouter.facade.callback.InterceptorCallback;
import com.alibaba.android.arouter.facade.template.IInterceptor;
import com.alibaba.android.arouter.launcher.ARouter;

/**
 * 登录拦截器：拦截新闻详情页，若未登录则跳转登录页。
 *
 * 与 Day 41 的 FLAG 标记方式不同，本拦截器直接按路径匹配，
 * 适用于业务路径固定且数量较少的场景。
 */
@Interceptor(priority = 8, name = "login")
public class LoginInterceptor implements IInterceptor {

    @Override
    public void process(Postcard postcard, InterceptorCallback callback) {
        if ("/news/detail".equals(postcard.getPath())) {
            IUserService service = ARouter.getInstance().navigation(IUserService.class);
            if (service != null && !service.isLogin()) {
                // 携带原目标路径和参数，登录成功后自动跳转回来
                ARouter.getInstance()
                        .build("/user/login")
                        .withString("target_path", postcard.getPath())
                        .withBundle("target_bundle", postcard.getExtras())
                        .navigation();
                callback.onInterrupt(new RuntimeException("需要登录"));
                return;
            }
        }
        callback.onContinue(postcard);
    }

    @Override
    public void init(Context context) {
    }
}

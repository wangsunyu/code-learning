package com.example.day41;

import android.content.Context;
import com.alibaba.android.arouter.facade.Postcard;
import com.alibaba.android.arouter.facade.annotation.Interceptor;
import com.alibaba.android.arouter.facade.callback.InterceptorCallback;
import com.alibaba.android.arouter.facade.template.IInterceptor;
import com.alibaba.android.arouter.launcher.ARouter;
import com.example.day41.contract.IUserService;

/**
 * ARouter 全局登录拦截器。
 *
 * 职责：
 * 1. 拦截所有标记了 FLAG_REQUIRE_LOGIN 的路由请求。
 * 2. 通过 ARouter 服务发现获取 IUserService，检查登录状态。
 * 3. 若未登录，跳转至登录页并中断原导航；若已登录，放行。
 *
 * 线程模型：
 * - ARouter 的 doInterceptions() 将拦截器投递到后台线程池执行，
 *   因此 process() 内部若需更新 UI（如 Toast），必须切回主线程。
 * - 读取 SharedPreferences 判断登录状态是线程安全的，可直接在后台线程操作。
 */
@Interceptor(priority = 8, name = "login")
public class LoginInterceptor implements IInterceptor {

    public static final int FLAG_REQUIRE_LOGIN = 1;

    private Context context;

    @Override
    public void process(Postcard postcard, InterceptorCallback callback) {
        if (postcard.getExtra() == FLAG_REQUIRE_LOGIN) {
            IUserService userService = ARouter.getInstance().navigation(IUserService.class);
            if (userService == null || !userService.isLoggedIn()) {
                // 中断原导航
                callback.onInterrupt(new RuntimeException("Login required"));
                // 跳转登录页（navigation(context) 确保在新任务栈中启动 Activity）
                ARouter.getInstance().build("/user/login").navigation(context);
                return;
            }
        }
        callback.onContinue(postcard);
    }

    @Override
    public void init(Context context) {
        this.context = context;
    }
}

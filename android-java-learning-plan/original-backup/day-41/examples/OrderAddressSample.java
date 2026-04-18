package com.example.day41;

import com.alibaba.android.arouter.launcher.ARouter;
import com.example.day41.contract.IUserService;

/**
 * 订单模块消费 user-api 的示例代码。
 *
 * 关键约束：
 * 1. 本类位于 order-module 中。
 * 2. order-module 的 build.gradle 只能依赖 user-api，严禁依赖 user-module。
 * 3. 运行时由壳工程统一初始化 ARouter，ARouter 通过服务发现机制找到 user-module 中的 UserServiceImpl。
 */
public class OrderAddressSample {

    public String fetchDefaultAddress() {
        IUserService userService = ARouter.getInstance().navigation(IUserService.class);
        if (userService != null) {
            return userService.getDefaultAddress();
        }
        return "";
    }
}

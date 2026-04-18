package com.example.day42;

import com.alibaba.android.arouter.facade.template.IProvider;

/**
 * 用户模块对外暴露的服务契约接口，定义在 user-api（纯 Java Library）中。
 *
 * 设计约束：
 * 1. 所有消费用户模块能力的业务方，只能依赖 user-api，严禁依赖 user-module。
 * 2. 实现类 UserServiceImpl 位于 user-module 中，通过 ARouter @Route 注册。
 * 3. 运行时由壳工程统一初始化 ARouter，服务发现自动定位到实现类。
 */
public interface IUserService extends IProvider {

    /**
     * 返回当前用户是否已登录。
     * 拦截器和业务逻辑层可据此决定是否跳转登录页。
     */
    boolean isLogin();

    /**
     * 返回当前登录用户的唯一标识。
     */
    String getUserId();
}

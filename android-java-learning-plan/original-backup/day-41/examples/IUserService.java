package com.example.day41;

import android.content.Context;
import com.alibaba.android.arouter.facade.template.IProvider;

/**
 * 用户模块对外暴露的服务契约接口。
 *
 * 设计原则：
 * 1. 该接口定义在 user-api（纯 Java Library）中，供所有业务模块消费。
 * 2. 实现类 UserServiceImpl 位于 user-module 中，通过 ARouter @Route 注册。
 * 3. 消费方通过 ARouter.getInstance().navigation(IUserService.class) 获取实例，
 *    无需在 build.gradle 中依赖 user-module，从而实现编译隔离。
 */
public interface IUserService extends IProvider {

    /**
     * 返回当前登录用户的唯一标识。
     * 若未登录，建议返回空字符串或 null，调用方需做判空处理。
     */
    String getUserId();

    /**
     * 返回当前用户是否已登录。
     * 拦截器、业务逻辑层可据此决定是否跳转登录页或展示受限内容。
     */
    boolean isLoggedIn();

    /**
     * 返回当前用户的默认收货地址。
     * 适用于电商场景下订单确认页在提交前查询地址信息。
     */
    String getDefaultAddress();
}

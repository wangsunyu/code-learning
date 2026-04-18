package com.example.day41;

import android.content.Context;
import com.alibaba.android.arouter.facade.annotation.Route;
import com.example.day41.contract.IUserService;

/**
 * ARouter 服务提供者实现类，注册路径为 /user/service。
 *
 * 部署说明：
 * 1. 该类位于 user-module 中，仅 user-module 的 build.gradle 需要引入 arouter-compiler。
 * 2. 编译后会在 build/generated/source/apt 下生成 ARouter$$Providers$$user 索引类。
 * 3. 壳工程 Application 中执行 ARouter.init() 时，会自动扫描并加载该索引类。
 */
@Route(path = "/user/service")
public class UserServiceImpl implements IUserService {

    @Override
    public String getUserId() {
        // 生产环境应从 AccountManager、MMKV 或数据库读取
        return "u12345";
    }

    @Override
    public boolean isLoggedIn() {
        // 示例：默认返回未登录，便于拦截器演示跳转逻辑
        return false;
    }

    @Override
    public String getDefaultAddress() {
        return "北京市海淀区中关村大街1号";
    }

    @Override
    public void init(Context context) {
        // 可在此初始化 MMKV、Room 等用户模块内部依赖
    }
}

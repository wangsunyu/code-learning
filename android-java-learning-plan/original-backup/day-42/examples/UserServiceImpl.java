package com.example.day42;

import android.content.Context;
import com.alibaba.android.arouter.facade.annotation.Route;

/**
 * 用户服务实现类，部署在 user-module 中。
 *
 * 工程说明：
 * 1. user-module 的 build.gradle 必须引入 arouter-compiler 以生成索引类。
 * 2. 壳工程 Application 中执行 ARouter.init() 后，该服务即可被其他模块发现。
 */
@Route(path = "/user/service")
public class UserServiceImpl implements IUserService {

    @Override
    public boolean isLogin() {
        // 实际生产环境应从 AccountManager、DataStore 或 MMKV 读取
        return false;
    }

    @Override
    public String getUserId() {
        return "uid_123";
    }

    @Override
    public void init(Context context) {
        // 可在此初始化用户模块内部依赖（如数据库、缓存）
    }
}

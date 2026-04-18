package com.example.day50;

import android.content.Context;

/**
 * 跨模块导航接口，放置在 core:navigation 模块中。
 * 所有 feature 模块通过此接口发起跳转，避免直接依赖具体的 Activity/Fragment。
 * 具体实现由 app 模块提供（如通过 Jetpack Navigation 或显式 Intent）。
 */
public interface AppNavigator {

    void navigateToFeed(Context context);

    void navigateToDetail(Context context, String itemId);

    void navigateToSearch(Context context);

    void navigateToCollection(Context context);

    void navigateToUserCenter(Context context);
}

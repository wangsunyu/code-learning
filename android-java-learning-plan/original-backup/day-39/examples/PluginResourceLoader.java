package com.example.day39;

import android.content.Context;
import android.content.res.AssetManager;
import android.content.res.Resources;
import java.io.File;
import java.lang.reflect.Method;

/**
 * 插件资源加载器示例。
 * 通过反射调用 AssetManager.addAssetPath 加载插件 APK 的资源路径，
 * 然后创建独立的 Resources 对象供插件使用。
 */
public class PluginResourceLoader {

    public static Resources createPluginResources(Context hostContext, String pluginApkPath) throws Exception {
        AssetManager assetManager = AssetManager.class.newInstance();
        Method addAssetPath = AssetManager.class.getDeclaredMethod("addAssetPath", String.class);
        addAssetPath.setAccessible(true);
        addAssetPath.invoke(assetManager, hostContext.getApplicationInfo().sourceDir); // 宿主资源
        addAssetPath.invoke(assetManager, pluginApkPath); // 插件资源

        Resources hostResources = hostContext.getResources();
        return new Resources(
                assetManager,
                hostResources.getDisplayMetrics(),
                hostResources.getConfiguration()
        );
    }
}

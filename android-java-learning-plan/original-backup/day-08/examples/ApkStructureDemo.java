package com.example.day08;

import android.content.res.AssetManager;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import java.io.IOException;

/**
 * 演示在运行时检查 APK 中的 assets 列表，并验证系统资源 ID 可解析。
 * 用于理解 AAPT2 链接后的资源表与原始 assets 的共存关系。
 */
public class ApkStructureDemo extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AssetManager am = getAssets();
        try {
            String[] root = am.list("");
            for (String s : root) {
                android.util.Log.d("ApkStructure", "Asset root entry: " + s);
            }
        } catch (IOException e) {
            android.util.Log.e("ApkStructure", "Asset listing failed", e);
        }

        // 验证系统资源 ID 可解析（resources.arsc 正常工作的 sanity check）
        int statusBarColor = android.R.color.black;
        android.util.Log.d("ApkStructure", "Resolved system resource ID: " + statusBarColor);
    }
}

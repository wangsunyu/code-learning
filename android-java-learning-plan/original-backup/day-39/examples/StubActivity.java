package com.example.day39;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/**
 * 占坑 Activity，必须在宿主 AndroidManifest.xml 中声明。
 * 在完整的插件化框架中，ActivityThread 的回调或 Instrumentation
 * 会在实例化前将 Intent 恢复为原始的插件 Activity Intent。
 * 本简化版仅用于演示 Intent 的接收与日志输出。
 */
public class StubActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent target = getIntent().getParcelableExtra("target_intent");
        if (target != null) {
            android.util.Log.d("StubActivity", "Received wrapped intent: " + target);
        }
        finish();
    }
}

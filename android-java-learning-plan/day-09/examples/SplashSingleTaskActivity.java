package com.example.day09;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

/**
 * 防重复启动的 SplashActivity 示例。
 * singleTask 模式：从桌面启动正常显示闪屏；从最近任务切回直接恢复之前页面。
 */
public class SplashSingleTaskActivity extends Activity {
    private static final String TAG = "SplashSingleTask";
    private boolean hasNavigated = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if ((getIntent().getFlags() & Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT) != 0) {
            Log.d(TAG, "Brought to front from recents, skip splash");
            finish();
            return;
        }

        Log.d(TAG, "Normal cold start, show splash");
        // 实际项目中这里应 setContentView(R.layout.activity_splash);

        handler.postDelayed(() -> {
            if (!hasNavigated && !isFinishing() && !isDestroyed()) {
                hasNavigated = true;
                startActivity(new Intent(SplashSingleTaskActivity.this, MainActivity.class));
                finish();
            }
        }, 2000);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if ((intent.getFlags() & Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT) != 0) {
            Log.d(TAG, "onNewIntent: brought to front, finish splash");
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        hasNavigated = true;
    }

    // 占位 MainActivity
    public static class MainActivity extends Activity {
        @Override protected void onCreate(Bundle b) { super.onCreate(b); }
    }
}

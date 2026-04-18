package com.example.day53;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;

/**
 * 崩溃后的错误边界页面，提示用户发送报告或重启应用。
 */
public class ErrorBoundaryActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        new AlertDialog.Builder(this)
                .setTitle("应用遇到问题")
                .setMessage("我们已记录错误信息，您可以选择发送报告帮助我们改进，或重启应用。")
                .setPositiveButton("发送报告", (dialog, which) -> {
                    // 实际项目中可调用崩溃上报 SDK 或邮件发送
                    restartApp();
                })
                .setNegativeButton("重启应用", (dialog, which) -> restartApp())
                .setCancelable(false)
                .show();
    }

    private void restartApp() {
        Intent intent = getPackageManager().getLaunchIntentForPackage(getPackageName());
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        }
        finish();
        Runtime.getRuntime().exit(0);
    }
}

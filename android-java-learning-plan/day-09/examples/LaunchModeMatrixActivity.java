package com.example.day09;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;

/**
 * 启动模式矩阵实验：验证 standard / singleTop / singleTask / singleInstance
 * 与 FLAG_ACTIVITY_NEW_TASK / CLEAR_TOP / SINGLE_TOP 的组合行为。
 */
public class LaunchModeMatrixActivity extends Activity {
    private static final String TAG = "LaunchModeMatrix";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);

        logLifecycle("onCreate");

        Button btnStandard = new Button(this);
        btnStandard.setText("启动 StandardActivity");
        btnStandard.setOnClickListener(v -> startActivity(new Intent(this, StandardActivity.class)));

        Button btnSingleTop = new Button(this);
        btnSingleTop.setText("启动 SingleTopActivity");
        btnSingleTop.setOnClickListener(v -> startActivity(new Intent(this, SingleTopActivity.class)));

        Button btnSingleTask = new Button(this);
        btnSingleTask.setText("启动 SingleTaskActivity (NEW_TASK)");
        btnSingleTask.setOnClickListener(v -> {
            Intent intent = new Intent(this, SingleTaskActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });

        Button btnClearTop = new Button(this);
        btnClearTop.setText("启动 SingleTaskActivity (CLEAR_TOP|SINGLE_TOP)");
        btnClearTop.setOnClickListener(v -> {
            Intent intent = new Intent(this, SingleTaskActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        layout.addView(btnStandard);
        layout.addView(btnSingleTop);
        layout.addView(btnSingleTask);
        layout.addView(btnClearTop);
        setContentView(layout);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        logLifecycle("onNewIntent");
    }

    private void logLifecycle(String method) {
        Log.d(TAG, method + " | taskId=" + getTaskId() + " | hash=" + hashCode());
    }

    public static class StandardActivity extends Activity {
        @Override protected void onCreate(Bundle b) {
            super.onCreate(b);
            setContentView(new Button(this));
            Log.d(TAG, "StandardActivity onCreate | taskId=" + getTaskId() + " | hash=" + hashCode());
        }
    }

    public static class SingleTopActivity extends Activity {
        @Override protected void onCreate(Bundle b) {
            super.onCreate(b);
            setContentView(new Button(this));
            Log.d(TAG, "SingleTopActivity onCreate | taskId=" + getTaskId() + " | hash=" + hashCode());
        }
        @Override protected void onNewIntent(Intent intent) {
            super.onNewIntent(intent);
            Log.d(TAG, "SingleTopActivity onNewIntent | taskId=" + getTaskId() + " | hash=" + hashCode());
        }
    }

    public static class SingleTaskActivity extends Activity {
        @Override protected void onCreate(Bundle b) {
            super.onCreate(b);
            setContentView(new Button(this));
            Log.d(TAG, "SingleTaskActivity onCreate | taskId=" + getTaskId() + " | hash=" + hashCode());
        }
        @Override protected void onNewIntent(Intent intent) {
            super.onNewIntent(intent);
            Log.d(TAG, "SingleTaskActivity onNewIntent | taskId=" + getTaskId() + " | hash=" + hashCode());
        }
    }
}

package com.example.day09;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/**
 * A diagnostic activity for observing launch-mode and Intent-flag behavior.
 * Each subclass should set a different launchMode in AndroidManifest.xml.
 */
public class LaunchModeLabActivity extends AppCompatActivity {

    private static final String TAG = "LaunchModeLab";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        logLifecycle("onCreate");
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        logLifecycle("onNewIntent");
    }

    @Override
    protected void onResume() {
        super.onResume();
        logLifecycle("onResume");
    }

    @Override
    protected void onPause() {
        super.onPause();
        logLifecycle("onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        logLifecycle("onStop");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        logLifecycle("onDestroy");
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        logLifecycle("onSaveInstanceState");
    }

    private void logLifecycle(String callback) {
        Log.d(TAG, String.format(
            "%s | callback=%s | taskId=%d | instance=%s | hash=%d",
            getClass().getSimpleName(),
            callback,
            getTaskId(),
            toString(),
            hashCode()
        ));
    }
}

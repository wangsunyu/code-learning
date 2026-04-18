package com.example.day10;

import android.app.Activity;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

/**
 * 用于验证 ContentProvider 初始化顺序的 Activity。
 * 配合自定义 ContentProvider 使用，观察 onCreate 调用顺序。
 */
public class ProviderInitOrderActivity extends Activity {
    private static final String TAG = "ProviderInitOrder";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "Activity.onCreate");
        // 触发一次查询，验证 Provider 已可用
        Uri uri = Uri.parse("content://com.example.day10.demo_provider/items");
        try {
            Cursor cursor = getContentResolver().query(uri, null, null, null, null);
            if (cursor != null) {
                Log.d(TAG, "Provider query succeeded, count=" + cursor.getCount());
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Provider query failed", e);
        }
    }
}

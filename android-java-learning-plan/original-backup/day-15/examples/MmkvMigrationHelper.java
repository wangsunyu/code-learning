package com.example.day15;

import android.content.Context;
import android.content.SharedPreferences;

import com.tencent.mmkv.MMKV;

public class MmkvMigrationHelper {

    private static final String MIGRATION_FLAG = "mmkv_migration_done";

    public static void migrateIfNeeded(Context context) {
        SharedPreferences sp = context.getSharedPreferences("app_config", Context.MODE_PRIVATE);
        MMKV mmkv = MMKV.defaultMMKV();
        if (mmkv == null) {
            // MMKV 初始化失败，回退到 SP
            return;
        }
        if (mmkv.decodeBool(MIGRATION_FLAG, false)) {
            return;
        }
        for (String key : sp.getAll().keySet()) {
            Object value = sp.getAll().get(key);
            if (value instanceof String) {
                mmkv.encode(key, (String) value);
            } else if (value instanceof Boolean) {
                mmkv.encode(key, (Boolean) value);
            } else if (value instanceof Integer) {
                mmkv.encode(key, (Integer) value);
            } else if (value instanceof Long) {
                mmkv.encode(key, (Long) value);
            } else if (value instanceof Float) {
                mmkv.encode(key, (Float) value);
            }
        }
        mmkv.encode(MIGRATION_FLAG, true);
        // 可选：清除 SP
        // sp.edit().clear().apply();
    }
}

package com.example.day15;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.tencent.mmkv.MMKV;

/**
 * 带加密的 MMKV 封装类。
 * 支持自动初始化、加密实例创建、常用类型读写以及参数校验。
 */
public class EncryptedMMKVStorage {
    private final MMKV mmkv;

    public EncryptedMMKVStorage(@NonNull Context context, @NonNull String mmapID, @Nullable String cryptKey) {
        if (MMKV.getRootDir() == null) {
            MMKV.initialize(context.getApplicationContext());
        }
        if (cryptKey != null && !cryptKey.isEmpty()) {
            this.mmkv = MMKV.mmkvWithID(mmapID, MMKV.SINGLE_PROCESS_MODE, cryptKey);
        } else {
            this.mmkv = MMKV.mmkvWithID(mmapID, MMKV.SINGLE_PROCESS_MODE);
        }
    }

    public void putString(@NonNull String key, @Nullable String value) {
        if (key == null) throw new IllegalArgumentException("key must not be null");
        mmkv.encode(key, value);
    }

    @Nullable
    public String getString(@NonNull String key, @Nullable String defaultValue) {
        if (key == null) throw new IllegalArgumentException("key must not be null");
        return mmkv.decodeString(key, defaultValue);
    }

    public void putInt(@NonNull String key, int value) {
        if (key == null) throw new IllegalArgumentException("key must not be null");
        mmkv.encode(key, value);
    }

    public int getInt(@NonNull String key, int defaultValue) {
        if (key == null) throw new IllegalArgumentException("key must not be null");
        return mmkv.decodeInt(key, defaultValue);
    }

    public void putLong(@NonNull String key, long value) {
        if (key == null) throw new IllegalArgumentException("key must not be null");
        mmkv.encode(key, value);
    }

    public long getLong(@NonNull String key, long defaultValue) {
        if (key == null) throw new IllegalArgumentException("key must not be null");
        return mmkv.decodeLong(key, defaultValue);
    }

    public void putBoolean(@NonNull String key, boolean value) {
        if (key == null) throw new IllegalArgumentException("key must not be null");
        mmkv.encode(key, value);
    }

    public boolean getBoolean(@NonNull String key, boolean defaultValue) {
        if (key == null) throw new IllegalArgumentException("key must not be null");
        return mmkv.decodeBool(key, defaultValue);
    }

    public void remove(@NonNull String key) {
        if (key == null) throw new IllegalArgumentException("key must not be null");
        mmkv.removeValueForKey(key);
    }

    public void clear() {
        mmkv.clearAll();
    }
}

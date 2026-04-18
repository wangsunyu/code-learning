package com.example.day20;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 基于 LinkedHashMap 实现的最小化 LruCache。
 * 子类可重写 sizeOf() 以按自定义单位（如字节数）计算缓存大小。
 * 新增 evictAll() 支持清空缓存并触发 entryRemoved 回调。
 */
public class SimpleLruCache<K, V> {

    private final LinkedHashMap<K, V> map = new LinkedHashMap<>(0, 0.75f, true);
    private final int maxSize;

    public SimpleLruCache(int maxSize) {
        this.maxSize = maxSize;
    }

    public synchronized V get(K key) {
        return map.get(key);
    }

    public synchronized V put(K key, V value) {
        V previous = map.put(key, value);
        trimToSize(maxSize);
        return previous;
    }

    public synchronized V remove(K key) {
        V previous = map.remove(key);
        if (previous != null) {
            entryRemoved(false, key, previous, null);
        }
        return previous;
    }

    public synchronized void evictAll() {
        for (Map.Entry<K, V> entry : map.entrySet()) {
            entryRemoved(true, entry.getKey(), entry.getValue(), null);
        }
        map.clear();
    }

    private void trimToSize(int maxSize) {
        while (true) {
            int size = size();
            if (size <= maxSize || map.isEmpty()) {
                break;
            }
            Map.Entry<K, V> toEvict = map.entrySet().iterator().next();
            map.remove(toEvict.getKey());
            entryRemoved(true, toEvict.getKey(), toEvict.getValue(), null);
        }
    }

    /**
     * 子类可重写此方法，在条目被移除时执行清理（如 Bitmap.recycle）。
     */
    protected void entryRemoved(boolean evicted, K key, V oldValue, V newValue) {
    }

    /**
     * 子类可重写此方法，返回单个条目的大小。默认每个条目大小为 1。
     */
    protected int sizeOf(K key, V value) {
        return 1;
    }

    public synchronized int size() {
        int size = 0;
        for (Map.Entry<K, V> entry : map.entrySet()) {
            size += sizeOf(entry.getKey(), entry.getValue());
        }
        return size;
    }
}

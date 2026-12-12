package com.clj.fastble.utils;


import com.clj.fastble.bluetooth.BleBluetooth;

import java.util.LinkedHashMap;

/**
 * 带容量上限的 LRU Map，用于 MultipleBluetoothController 缓存已连接的设备（BleBluetooth）。
 * 当已连接设备数超过容量上限时，自动断开并淘汰最久未使用的连接，
 * 从而实现"最大同时连接数"的限制（对应 BleManager#setMaxConnectCount）。
 */
public class BleLruHashMap<K, V> extends LinkedHashMap<K, V> {

    private final int MAX_SIZE;

    /** 初始化按访问顺序维护的映射，并保存淘汰阈值。 */
    public BleLruHashMap(int saveSize) {
        // accessOrder=true：按访问顺序排序，配合 removeEldestEntry 实现 LRU 淘汰
        super((int) Math.ceil(saveSize / 0.75) + 1, 0.75f, true);
        MAX_SIZE = saveSize;
    }

    /**
     * 超出容量时自动断开并淘汰最久未访问的连接。
     */
    @Override
    protected boolean removeEldestEntry(java.util.Map.Entry eldest) {
        if (size() > MAX_SIZE && eldest.getValue() instanceof BleBluetooth) {
            ((BleBluetooth) eldest.getValue()).disconnect();
        }
        return size() > MAX_SIZE;
    }

    /** 按映射当前的迭代顺序输出键值对，供调试连接缓存。 */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (Entry<K, V> entry : entrySet()) {
            sb.append(String.format("%s:%s ", entry.getKey(), entry.getValue()));
        }
        return sb.toString();
    }

}

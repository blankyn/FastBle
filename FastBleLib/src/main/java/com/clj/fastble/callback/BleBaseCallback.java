package com.clj.fastble.callback;


import android.os.Handler;

/**
 * 所有特征值操作回调（notify/indicate/write/read/rssi/mtu）的基类。
 * key 是回调关注的特征值 UUID，用于在 BleBluetooth 的回调 Map 中按 UUID 路由结果；
 * handler 是回调所在的主线程 Handler，由 BleConnector 在发起操作时注入，
 * 用于把系统 GATT 回调（binder 线程）切回主线程再触发用户回调。
 */
public abstract class BleBaseCallback {

    private String key;
    private Handler handler;

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public Handler getHandler() {
        return handler;
    }

    public void setHandler(Handler handler) {
        this.handler = handler;
    }

}

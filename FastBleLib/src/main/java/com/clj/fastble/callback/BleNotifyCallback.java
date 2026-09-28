package com.clj.fastble.callback;


import com.clj.fastble.exception.BleException;

/**
 * 订阅通知（Notify）回调，用于 BleManager#notify(...)。
 */
public abstract class BleNotifyCallback extends BleBaseCallback {

    /** 订阅通知开启成功 */
    public abstract void onNotifySuccess();

    /** 订阅通知开启失败 */
    public abstract void onNotifyFailure(BleException exception);

    /** 订阅期间收到设备推送的特征值数据 */
    public abstract void onCharacteristicChanged(byte[] data);

}

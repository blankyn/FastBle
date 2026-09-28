package com.clj.fastble.callback;


import com.clj.fastble.exception.BleException;

/**
 * 订阅指示（Indicate）回调，用于 BleManager#indicate(...)。
 * 与 Notify 的区别在于底层描述符值不同（GATT 层面需要设备确认），接口语义一致。
 */
public abstract class BleIndicateCallback extends BleBaseCallback{

    /** 订阅指示开启成功 */
    public abstract void onIndicateSuccess();

    /** 订阅指示开启失败 */
    public abstract void onIndicateFailure(BleException exception);

    /** 订阅期间收到设备推送的特征值数据 */
    public abstract void onCharacteristicChanged(byte[] data);
}

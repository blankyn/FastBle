package com.clj.fastble.callback;


import com.clj.fastble.exception.BleException;

/**
 * 订阅指示（Indicate）回调，用于 BleManager#indicate(...)。
 * 订阅时写入启用 Indicate 的 CCCD 值。收到指示后由客户端协议栈在 ATT 层确认。
 */
public abstract class BleIndicateCallback extends BleBaseCallback{

    /** 订阅指示开启成功 */
    public abstract void onIndicateSuccess();

    /** 订阅指示开启失败 */
    public abstract void onIndicateFailure(BleException exception);

    /** 订阅期间收到设备推送的特征值数据 */
    public abstract void onCharacteristicChanged(byte[] data);
}

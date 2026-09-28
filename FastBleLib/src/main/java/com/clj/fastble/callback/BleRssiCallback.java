package com.clj.fastble.callback;


import com.clj.fastble.exception.BleException;

/**
 * 读取信号强度（RSSI）回调，用于 BleManager#readRssi(...)。设备必须已处于连接状态。
 */
public abstract class BleRssiCallback extends BleBaseCallback{

    /** 读取失败 */
    public abstract void onRssiFailure(BleException exception);

    /** 读取成功，rssi 单位为 dBm */
    public abstract void onRssiSuccess(int rssi);

}

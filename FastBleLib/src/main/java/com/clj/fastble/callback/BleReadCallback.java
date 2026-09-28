package com.clj.fastble.callback;


import com.clj.fastble.exception.BleException;

/**
 * 读特征值回调，用于 BleManager#read(...)。
 */
public abstract class BleReadCallback extends BleBaseCallback {

    /** 读取成功，data 为读到的特征值数据 */
    public abstract void onReadSuccess(byte[] data);

    /** 读取失败 */
    public abstract void onReadFailure(BleException exception);

}

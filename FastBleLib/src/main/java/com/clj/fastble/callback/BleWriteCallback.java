package com.clj.fastble.callback;


import com.clj.fastble.exception.BleException;

/**
 * 写特征值回调，用于 BleManager#write(...)。
 * 分包写入时，current 表示当前分包的位置，total 表示本次写入的分包总数。
 */
public abstract class BleWriteCallback extends BleBaseCallback{

    /** 单包写入成功。current/total 从 1 开始计数，justWrite 为本次实际写入的数据 */
    public abstract void onWriteSuccess(int current, int total, byte[] justWrite);

    /** 写入失败 */
    public abstract void onWriteFailure(BleException exception);

}

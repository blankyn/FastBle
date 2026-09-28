package com.clj.fastble.callback;


import com.clj.fastble.exception.BleException;

/**
 * 设置 MTU 回调，用于 BleManager#setMtu(...)。
 */
public abstract class BleMtuChangedCallback extends BleBaseCallback {

    /** 设置 MTU 失败 */
    public abstract void onSetMTUFailure(BleException exception);

    /** MTU 变更成功，mtu 为协商后实际生效的值 */
    public abstract void onMtuChanged(int mtu);

}

package com.clj.fastble.callback;


import com.clj.fastble.data.BleDevice;

/**
 * "扫描并自动连接"回调，用于 BleManager#scanAndConnect(...)。
 * 同时继承 BleGattCallback（复用连接生命周期回调）和实现 BleScanPresenterImp（扫描过程回调），
 * 扫描结束后 BleScanner 会自动对第一个匹配到的设备发起连接。
 */
public abstract class BleScanAndConnectCallback extends BleGattCallback implements BleScanPresenterImp {

    /**
     * 扫描结束。scanResult 为匹配到的设备（可能为 null 表示未扫描到任何符合规则的设备），
     * 非 null 时框架会紧接着自动发起连接，其结果通过继承自 BleGattCallback 的方法回调。
     */
    public abstract void onScanFinished(BleDevice scanResult);

    /** 在主线程收到原始扫描结果，尚未经过库的名称、MAC 过滤及去重。默认空实现，按需覆写。 */
    public void onLeScan(BleDevice bleDevice) {
    }

}

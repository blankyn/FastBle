package com.clj.fastble.callback;


import com.clj.fastble.data.BleDevice;

import java.util.List;

/**
 * 普通扫描回调，用于 BleManager#scan(...)。
 */
public abstract class BleScanCallback implements BleScanPresenterImp {

    /** 扫描结束（超时或手动调用 cancelScan），返回本次扫描期间匹配到的全部设备（已去重） */
    public abstract void onScanFinished(List<BleDevice> scanResultList);

    /** 在主线程收到原始扫描结果，尚未经过库的名称、MAC 过滤及去重。默认空实现，按需覆写。 */
    public void onLeScan(BleDevice bleDevice) {
    }
}

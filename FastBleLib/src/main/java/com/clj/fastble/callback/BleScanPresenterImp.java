package com.clj.fastble.callback;

import com.clj.fastble.data.BleDevice;

/**
 * 扫描过程回调接口，由 BleScanCallback / BleScanAndConnectCallback 共同实现，
 * BleScanPresenter 通过该接口统一通知扫描启动结果与匹配到的设备，
 * 屏蔽两种扫描模式（普通扫描 / 扫描并连接）在启动阶段的差异。
 */
public interface BleScanPresenterImp {

    /** 扫描是否成功启动（如蓝牙未开启则为 false） */
    void onScanStarted(boolean success);

    /** 扫描到一个符合过滤规则、且此前未出现过的设备 */
    void onScanning(BleDevice bleDevice);

}

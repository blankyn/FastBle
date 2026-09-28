package com.clj.fastble.scan;


import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;

import com.clj.fastble.BleManager;
import com.clj.fastble.callback.BleScanAndConnectCallback;
import com.clj.fastble.callback.BleScanCallback;
import com.clj.fastble.callback.BleScanPresenterImp;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.data.BleScanState;
import com.clj.fastble.utils.BleLog;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 扫描功能的单例入口，基于系统现代 API {@link BluetoothLeScanner} + {@link ScanCallback} 实现
 * （替代已废弃的 {@code BluetoothAdapter#startLeScan}）。
 * 同一时刻只允许一次扫描（{@link #mBleScanState} 作状态互斥），
 * 具体的过滤/去重/自动连接逻辑委托给 {@link BleScanPresenter}。
 */
public class BleScanner {

    public static BleScanner getInstance() {
        return BleScannerHolder.sBleScanner;
    }

    private static class BleScannerHolder {
        private static final BleScanner sBleScanner = new BleScanner();
    }

    private BleScanState mBleScanState = BleScanState.STATE_IDLE;
    private ScanCallback mScanCallback;

    /**
     * BleScanPresenter 的匿名实现：将其抽象回调统一转发给当前配置的用户回调
     * （BleScanCallback 或 BleScanAndConnectCallback，取决于 {@link BleScanPresenter#ismNeedConnect()}）。
     */
    private final BleScanPresenter mBleScanPresenter = new BleScanPresenter() {

        @Override
        public void onScanStarted(boolean success) {
            BleScanPresenterImp callback = mBleScanPresenter.getBleScanPresenterImp();
            if (callback != null) {
                callback.onScanStarted(success);
            }
        }

        @Override
        public void onLeScan(BleDevice bleDevice) {
            if (mBleScanPresenter.ismNeedConnect()) {
                BleScanAndConnectCallback callback = (BleScanAndConnectCallback)
                        mBleScanPresenter.getBleScanPresenterImp();
                if (callback != null) {
                    callback.onLeScan(bleDevice);
                }
            } else {
                BleScanCallback callback = (BleScanCallback) mBleScanPresenter.getBleScanPresenterImp();
                if (callback != null) {
                    callback.onLeScan(bleDevice);
                }
            }
        }

        @Override
        public void onScanning(BleDevice result) {
            BleScanPresenterImp callback = mBleScanPresenter.getBleScanPresenterImp();
            if (callback != null) {
                callback.onScanning(result);
            }
        }

        @Override
        public void onScanFinished(List<BleDevice> bleDeviceList) {
            if (mBleScanPresenter.ismNeedConnect()) {
                final BleScanAndConnectCallback callback = (BleScanAndConnectCallback)
                        mBleScanPresenter.getBleScanPresenterImp();
                if (bleDeviceList == null || bleDeviceList.size() < 1) {
                    if (callback != null) {
                        callback.onScanFinished(null);
                    }
                } else {
                    if (callback != null) {
                        callback.onScanFinished(bleDeviceList.get(0));
                    }
                    // 延时 100ms 再连接，给扫描停止的系统调用留出时间，避免扫描与连接冲突
                    final List<BleDevice> list = bleDeviceList;
                    new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            BleManager.getInstance().connect(list.get(0), callback);
                        }
                    }, 100);
                }
            } else {
                BleScanCallback callback = (BleScanCallback) mBleScanPresenter.getBleScanPresenterImp();
                if (callback != null) {
                    callback.onScanFinished(bleDeviceList);
                }
            }
        }
    };

    /**
     * 普通扫描：仅回调扫描结果，不自动连接。
     */
    public void scan(UUID[] serviceUuids, String[] names, String mac, boolean fuzzy,
                     long timeOut, final BleScanCallback callback) {

        startLeScan(serviceUuids, names, mac, fuzzy, false, timeOut, callback);
    }

    /**
     * 扫描并自动连接：扫到第一个匹配设备后立即停止扫描并发起连接。
     */
    public void scanAndConnect(UUID[] serviceUuids, String[] names, String mac, boolean fuzzy,
                               long timeOut, BleScanAndConnectCallback callback) {

        startLeScan(serviceUuids, names, mac, fuzzy, true, timeOut, callback);
    }

    /**
     * 实际发起系统扫描。若已有扫描在进行中则直接失败返回，
     * 避免重复调用系统 startScan 造成状态混乱。
     */
    @SuppressLint("MissingPermission")
    private synchronized void startLeScan(UUID[] serviceUuids, String[] names, String mac, boolean fuzzy,
                                          boolean needConnect, long timeOut, BleScanPresenterImp imp) {

        if (mBleScanState != BleScanState.STATE_IDLE) {
            BleLog.w("scan action already exists, complete the previous scan action first");
            if (imp != null) {
                imp.onScanStarted(false);
            }
            return;
        }

        mBleScanPresenter.prepare(names, mac, fuzzy, needConnect, timeOut, imp);

        BluetoothLeScanner scanner = BleManager.getInstance().getBluetoothAdapter().getBluetoothLeScanner();
        if (scanner == null) {
            mBleScanState = BleScanState.STATE_IDLE;
            mBleScanPresenter.notifyScanStarted(false);
            return;
        }

        mScanCallback = new ScanCallback() {
            @Override
            public void onScanResult(int callbackType, ScanResult result) {
                BluetoothDevice device = result.getDevice();
                byte[] scanRecord = null;
                if (result.getScanRecord() != null) {
                    scanRecord = result.getScanRecord().getBytes();
                }
                mBleScanPresenter.handleScanResult(device, result.getRssi(), scanRecord);
            }

            @Override
            public void onScanFailed(int errorCode) {
                BleLog.e("onScanFailed, errorCode: " + errorCode);
            }
        };

        // 仅按服务 UUID 构建系统层过滤器；设备名/MAC 过滤在 BleScanPresenter 中做二次过滤
        List<ScanFilter> filters = new ArrayList<>();
        if (serviceUuids != null && serviceUuids.length > 0) {
            for (UUID uuid : serviceUuids) {
                ScanFilter filter = new ScanFilter.Builder()
                        .setServiceUuid(new ParcelUuid(uuid))
                        .build();
                filters.add(filter);
            }
        }

        ScanSettings settings = new ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build();

        scanner.startScan(filters, settings, mScanCallback);
        mBleScanState = BleScanState.STATE_SCANNING;
        mBleScanPresenter.notifyScanStarted(true);
    }

    /**
     * 停止扫描，可手动调用（BleManager#cancelScan）或由超时/扫描到目标设备后自动触发。
     */
    @SuppressLint("MissingPermission")
    public synchronized void stopLeScan() {
        if (mScanCallback != null) {
            BluetoothLeScanner scanner = BleManager.getInstance().getBluetoothAdapter().getBluetoothLeScanner();
            if (scanner != null) {
                scanner.stopScan(mScanCallback);
            }
            mScanCallback = null;
        }
        mBleScanState = BleScanState.STATE_IDLE;
        mBleScanPresenter.notifyScanStopped();
    }

    public BleScanState getScanState() {
        return mBleScanState;
    }

}

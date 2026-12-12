package com.clj.fastble.scan;


import android.bluetooth.BluetoothDevice;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;

import com.clj.fastble.callback.BleScanPresenterImp;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.data.BleMsg;
import com.clj.fastble.utils.BleLog;
import com.clj.fastble.utils.HexUtil;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 扫描结果的过滤与去重逻辑承载者，被 BleScanner 以匿名内部类的方式实例化。
 * <p>
 * 平台扫描结果转交给独立的 {@link #mHandlerThread} 处理。
 * 原始结果及过滤、去重后的结果都通过 {@link #mMainHandler} 分发给调用方。
 */
public abstract class BleScanPresenter {

    /** 设备名过滤条件 */
    private String[] mDeviceNames;
    /** MAC 地址过滤条件 */
    private String mDeviceMac;
    /** 设备名是否模糊匹配 */
    private boolean mFuzzy;
    /** 是否为"扫描后自动连接"模式：命中一个设备后立即停止扫描并连接它 */
    private boolean mNeedConnect;
    private long mScanTimeout;
    private BleScanPresenterImp mBleScanPresenterImp;

    /** 本轮扫描已匹配到的设备列表（用于去重及作为最终扫描结果返回） */
    private final List<BleDevice> mBleDeviceList = new ArrayList<>();

    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private HandlerThread mHandlerThread;
    private Handler mHandler;
    /** 是否仍在处理扫描结果，扫描停止后置为 false，丢弃迟到的结果 */
    private boolean mHandling;

    /**
     * 处理扫描结果的子线程 Handler，持有 BleScanPresenter 的弱引用以避免内存泄漏
     * （HandlerThread 生命周期可能超出预期，弱引用可防止其间接持有外部大对象）。
     */
    private static final class ScanHandler extends Handler {

        private final WeakReference<BleScanPresenter> mBleScanPresenter;

        /** 绑定本轮扫描的工作 Looper，并以弱引用关联扫描结果处理器。 */
        ScanHandler(Looper looper, BleScanPresenter bleScanPresenter) {
            super(looper);
            mBleScanPresenter = new WeakReference<>(bleScanPresenter);
        }

        /** 从工作线程消息中提取扫描结果，处理器仍存在时才继续派发。 */
        @Override
        public void handleMessage(Message msg) {
            BleScanPresenter bleScanPresenter = mBleScanPresenter.get();
            if (bleScanPresenter != null) {
                if (msg.what == BleMsg.MSG_SCAN_DEVICE) {
                    final BleDevice bleDevice = (BleDevice) msg.obj;
                    if (bleDevice != null) {
                        bleScanPresenter.handleResult(bleDevice);
                    }
                }
            }
        }
    }

    /** 安排原始扫描结果回调，再执行本轮名称和 MAC 匹配及去重流程。 */
    private void handleResult(final BleDevice bleDevice) {
        mMainHandler.post(new Runnable() {
            /** 在主线程把原始结果交给扫描回调。 */
            @Override
            public void run() {
                onLeScan(bleDevice);
            }
        });
        checkDevice(bleDevice);
    }

    /**
     * 开始一轮扫描前的准备工作：记录过滤条件与回调，并启动子线程处理结果。
     */
    public void prepare(String[] names, String mac, boolean fuzzy, boolean needConnect,
                        long timeOut, BleScanPresenterImp bleScanPresenterImp) {
        mDeviceNames = names;
        mDeviceMac = mac;
        mFuzzy = fuzzy;
        mNeedConnect = needConnect;
        mScanTimeout = timeOut;
        mBleScanPresenterImp = bleScanPresenterImp;

        mHandlerThread = new HandlerThread(BleScanPresenter.class.getSimpleName());
        mHandlerThread.start();
        mHandler = new ScanHandler(mHandlerThread.getLooper(), this);
        mHandling = true;
    }

    /** 返回本轮是否要在找到匹配设备后停止扫描并连接。 */
    public boolean ismNeedConnect() {
        return mNeedConnect;
    }

    /** 返回本轮扫描开始时登记的回调对象。 */
    public BleScanPresenterImp getBleScanPresenterImp() {
        return mBleScanPresenterImp;
    }

    /**
     * 由 BleScanner 的系统 ScanCallback 调用，把原始扫描结果封装并投递到子线程处理。
     * 扫描已停止（mHandling=false）时直接丢弃，避免处理迟到的结果。
     */
    public void handleScanResult(BluetoothDevice device, int rssi, byte[] scanRecord) {
        if (device == null)
            return;

        if (!mHandling)
            return;

        Message message = mHandler.obtainMessage();
        message.what = BleMsg.MSG_SCAN_DEVICE;
        message.obj = new BleDevice(device, rssi, scanRecord, System.currentTimeMillis());
        mHandler.sendMessage(message);
    }

    /**
     * 按 mac / 设备名过滤条件校验设备是否匹配；均未设置过滤条件时视为匹配。
     */
    private void checkDevice(BleDevice bleDevice) {
        if (TextUtils.isEmpty(mDeviceMac) && (mDeviceNames == null || mDeviceNames.length < 1)) {
            correctDeviceAndNextStep(bleDevice);
            return;
        }

        if (!TextUtils.isEmpty(mDeviceMac)) {
            if (!mDeviceMac.equalsIgnoreCase(bleDevice.getMac()))
                return;
        }

        if (mDeviceNames != null && mDeviceNames.length > 0) {
            AtomicBoolean equal = new AtomicBoolean(false);
            for (String name : mDeviceNames) {
                String remoteName = bleDevice.getName();
                if (remoteName == null)
                    remoteName = "";
                if (mFuzzy ? remoteName.contains(name) : remoteName.equals(name)) {
                    equal.set(true);
                }
            }
            if (!equal.get()) {
                return;
            }
        }

        correctDeviceAndNextStep(bleDevice);
    }


    /**
     * 设备通过过滤条件后的处理：
     * - 若为"扫描后自动连接"模式，命中即记录并立即停止扫描（后续由 BleScanner 触发连接）；
     * - 否则去重后加入结果列表，并回调 onScanning 通知上层扫到了新设备。
     */
    private void correctDeviceAndNextStep(final BleDevice bleDevice) {
        if (mNeedConnect) {
            BleLog.i("devices detected  ------"
                    + "  name:" + bleDevice.getName()
                    + "  mac:" + bleDevice.getMac()
                    + "  Rssi:" + bleDevice.getRssi()
                    + "  scanRecord:" + HexUtil.formatHexString(bleDevice.getScanRecord()));

            mBleDeviceList.add(bleDevice);
            mMainHandler.post(new Runnable() {
                /** 扫描并连接模式匹配到设备后，在主线程请求停止扫描。 */
                @Override
                public void run() {
                    BleScanner.getInstance().stopLeScan();
                }
            });

        } else {
            AtomicBoolean hasFound = new AtomicBoolean(false);
            for (BleDevice result : mBleDeviceList) {
                if (result.getDevice().equals(bleDevice.getDevice())) {
                    hasFound.set(true);
                }
            }
            if (!hasFound.get()) {
                BleLog.i("device detected  ------"
                        + "  name: " + bleDevice.getName()
                        + "  mac: " + bleDevice.getMac()
                        + "  Rssi: " + bleDevice.getRssi()
                        + "  scanRecord: " + HexUtil.formatHexString(bleDevice.getScanRecord(), true));

                mBleDeviceList.add(bleDevice);
                mMainHandler.post(new Runnable() {
                    /** 把通过规则且首次出现的设备交给主线程回调。 */
                    @Override
                    public void run() {
                        onScanning(bleDevice);
                    }
                });
            }
        }
    }

    /**
     * 扫描启动结果通知：清空上一轮的结果缓存，若启动成功且设置了超时时间，
     * 则安排一个延时任务在超时后自动停止扫描。
     */
    public final void notifyScanStarted(final boolean success) {
        mBleDeviceList.clear();

        removeHandlerMsg();

        if (success && mScanTimeout > 0) {
            mMainHandler.postDelayed(new Runnable() {
                /** 扫描超过配置的时限时请求停止。 */
                @Override
                public void run() {
                    BleScanner.getInstance().stopLeScan();
                }
            }, mScanTimeout);
        }

        mMainHandler.post(new Runnable() {
            /** 把本轮扫描启动结果交给主线程回调。 */
            @Override
            public void run() {
                onScanStarted(success);
            }
        });
    }

    /**
     * 扫描停止后的收尾：标记停止处理新结果、退出子线程，并回调最终的扫描结果列表。
     */
    public final void notifyScanStopped() {
        mHandling = false;
        mHandlerThread.quit();
        removeHandlerMsg();
        mMainHandler.post(new Runnable() {
            /** 在主线程交付本轮扫描最终结果列表。 */
            @Override
            public void run() {
                onScanFinished(mBleDeviceList);
            }
        });
    }

    /** 清除扫描工作线程和主线程 Handler 的待处理任务。 */
    public final void removeHandlerMsg() {
        mMainHandler.removeCallbacksAndMessages(null);
        mHandler.removeCallbacksAndMessages(null);
    }

    /** 接收扫描启动结果，由扫描器的实现转发给调用方。 */
    public abstract void onScanStarted(boolean success);

    /** 接收过滤及去重前的本轮原始扫描结果。 */
    public abstract void onLeScan(BleDevice bleDevice);

    /** 接收普通扫描中通过筛选且首次出现的设备。 */
    public abstract void onScanning(BleDevice bleDevice);

    /** 接收停止扫描时的最终匹配结果列表。 */
    public abstract void onScanFinished(List<BleDevice> bleDeviceList);
}

package com.clj.fastble.bluetooth;


import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;

import com.clj.fastble.BleManager;
import com.clj.fastble.callback.BleWriteCallback;
import com.clj.fastble.data.BleMsg;
import com.clj.fastble.exception.BleException;
import com.clj.fastble.exception.OtherException;
import com.clj.fastble.utils.BleLog;

import java.util.LinkedList;
import java.util.Queue;

/**
 * 大数据分包写入器：当自动分包启用且数据长度超过配置的分包大小（默认 20 字节）时，
 * 将数据切分为多个数据包，依次调用 {@link BleConnector#writeCharacteristic} 写入。
 * <p>
 * 实例构造时启动一个 {@link HandlerThread}，用于安排下一包写入。
 * 队列处理完毕后通过 {@link #release()} 退出线程。
 */
public class SplitWriter {

    private HandlerThread mHandlerThread;
    private Handler mHandler;

    private BleBluetooth mBleBluetooth;
    private String mUuid_service;
    private String mUuid_write;
    /** 待写入的完整数据 */
    private byte[] mData;
    /** 每包大小（对应 BleManager#getSplitWriteNum） */
    private int mCount;
    /** 是否等待上一包写入成功后才发送下一包；为 false 时按固定间隔连续发送，不等待结果 */
    private boolean mSendNextWhenLastSuccess;
    /** 两包之间的发送间隔（毫秒） */
    private long mIntervalBetweenTwoPackage;
    private BleWriteCallback mCallback;
    /** 分包后的数据队列，每次 write() 从队首取出一包发送 */
    private Queue<byte[]> mDataQueue;
    /** 分包总数，用于回调时告知调用方当前进度 */
    private int mTotalNum;

    /** 启动用于调度后续分包写入的工作线程和消息处理器。 */
    public SplitWriter() {
        mHandlerThread = new HandlerThread("splitWriter");
        mHandlerThread.start();

        mHandler = new Handler(mHandlerThread.getLooper()) {
            /** 收到下一包消息时从队列继续写入。 */
            @Override
            public void handleMessage(Message msg) {
                super.handleMessage(msg);
                if (msg.what == BleMsg.MSG_SPLIT_WRITE_NEXT) {
                    write();
                }
            }
        };
    }

    /**
     * 发起一次分包写入，参数与 {@code BleManager#write(...)} 一一对应。
     */
    public void splitWrite(BleBluetooth bleBluetooth,
                           String uuid_service,
                           String uuid_write,
                           byte[] data,
                           boolean sendNextWhenLastSuccess,
                           long intervalBetweenTwoPackage,
                           BleWriteCallback callback) {
        mBleBluetooth = bleBluetooth;
        mUuid_service = uuid_service;
        mUuid_write = uuid_write;
        mData = data;
        mSendNextWhenLastSuccess = sendNextWhenLastSuccess;
        mIntervalBetweenTwoPackage = intervalBetweenTwoPackage;
        mCount = BleManager.getInstance().getSplitWriteNum();
        mCallback = callback;

        splitWrite();
    }

    /** 按配置的字节数切分数据，记录总包数并启动首包写入。 */
    private void splitWrite() {
        if (mData == null) {
            throw new IllegalArgumentException("data is Null!");
        }
        if (mCount < 1) {
            throw new IllegalArgumentException("split count should higher than 0!");
        }
        mDataQueue = splitByte(mData, mCount);
        mTotalNum = mDataQueue.size();
        write();
    }

    /**
     * 从队列取出一包并写入。数据队列已空时说明全部包已处理完毕，释放子线程资源。
     * <p>
     * 是否发送下一包的时机由 {@link #mSendNextWhenLastSuccess} 决定：
     * 为 true 时在写入回调（成功或失败）中才触发下一包；
     * 为 false 时不等待回调，立即安排延时发送下一包（适合不关心每包写入结果、只求快速发完的场景）。
     */
    private void write() {
        if (mDataQueue.peek() == null) {
            release();
            return;
        }

        byte[] data = mDataQueue.poll();
        mBleBluetooth.newBleConnector()
                .withUUIDString(mUuid_service, mUuid_write)
                .writeCharacteristic(
                        data,
                        new BleWriteCallback() {
                            /** 向调用方报告本包进度，并在等待回调的模式下安排下一包。 */
                            @Override
                            public void onWriteSuccess(int current, int total, byte[] justWrite) {
                                int position = mTotalNum - mDataQueue.size();
                                if (mCallback != null) {
                                    mCallback.onWriteSuccess(position, mTotalNum, justWrite);
                                }
                                if (mSendNextWhenLastSuccess) {
                                    Message message = mHandler.obtainMessage(BleMsg.MSG_SPLIT_WRITE_NEXT);
                                    mHandler.sendMessageDelayed(message, mIntervalBetweenTwoPackage);
                                }
                            }

                            /** 报告本包失败，并在等待回调的模式下继续安排剩余分包。 */
                            @Override
                            public void onWriteFailure(BleException exception) {
                                if (mCallback != null) {
                                    mCallback.onWriteFailure(new OtherException("exception occur while writing: " + exception.getDescription()));
                                }
                                if (mSendNextWhenLastSuccess) {
                                    Message message = mHandler.obtainMessage(BleMsg.MSG_SPLIT_WRITE_NEXT);
                                    mHandler.sendMessageDelayed(message, mIntervalBetweenTwoPackage);
                                }
                            }
                        },
                        mUuid_write);

        if (!mSendNextWhenLastSuccess) {
            Message message = mHandler.obtainMessage(BleMsg.MSG_SPLIT_WRITE_NEXT);
            mHandler.sendMessageDelayed(message, mIntervalBetweenTwoPackage);
        }
    }

    /**
     * 全部分包处理完毕后释放子线程，避免每次分包写入都残留一个 HandlerThread。
     */
    private void release() {
        mHandler.removeCallbacksAndMessages(null);
        mHandlerThread.quit();
    }

    /**
     * 按指定包大小切分字节数组，最后一包长度为余数（不足一包时按实际长度截断）。
     */
    private static Queue<byte[]> splitByte(byte[] data, int count) {
        if (count > 20) {
            BleLog.w("Be careful: split count beyond 20! Ensure MTU higher than 23!");
        }
        Queue<byte[]> byteQueue = new LinkedList<>();
        int pkgCount = (data.length + count - 1) / count;

        if (pkgCount > 0) {
            for (int i = 0; i < pkgCount; i++) {
                byte[] dataPkg;
                int j;
                if (pkgCount == 1 || i == pkgCount - 1) {
                    j = data.length % count == 0 ? count : data.length % count;
                    System.arraycopy(data, i * count, dataPkg = new byte[j], 0, j);
                } else {
                    System.arraycopy(data, i * count, dataPkg = new byte[count], 0, count);
                }
                byteQueue.offer(dataPkg);
            }
        }

        return byteQueue;
    }


}

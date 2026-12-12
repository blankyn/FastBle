package com.clj.fastble.data;


import android.bluetooth.BluetoothDevice;
import android.os.Build;
import android.os.Parcel;
import android.os.Parcelable;


/**
 * 对系统 {@link BluetoothDevice} 的包装，附加扫描时的元数据（RSSI、扫描记录、时间戳）。
 * {@link #getKey()} 返回"设备名+MAC地址"，是库内各处连接缓存（如 MultipleBluetoothController）
 * 用来标识一个设备的唯一 key。
 */
public class BleDevice implements Parcelable {

    private BluetoothDevice mDevice;
    private byte[] mScanRecord;
    private int mRssi;
    private long mTimestampNanos;

    /** 包装平台蓝牙设备，扫描元数据保留默认值。 */
    public BleDevice(BluetoothDevice device) {
        mDevice = device;
    }

    /** 从平台设备、信号强度、原始记录和时间戳创建扫描结果对象。 */
    public BleDevice(BluetoothDevice device, int rssi, byte[] scanRecord, long timestampNanos) {
        mDevice = device;
        mScanRecord = scanRecord;
        mRssi = rssi;
        mTimestampNanos = timestampNanos;
    }

    /** 按写入顺序读取设备和扫描数据，并按 Android 版本选择 Parcelable 读取方式。 */
    protected BleDevice(Parcel in) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            mDevice = in.readParcelable(BluetoothDevice.class.getClassLoader(), BluetoothDevice.class);
        } else {
            mDevice = in.readParcelable(BluetoothDevice.class.getClassLoader());
        }
        mScanRecord = in.createByteArray();
        mRssi = in.readInt();
        mTimestampNanos = in.readLong();
    }

    /** 按约定顺序写入设备、原始记录、信号强度和时间戳，供另一页面读取。 */
    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeParcelable(mDevice, flags);
        dest.writeByteArray(mScanRecord);
        dest.writeInt(mRssi);
        dest.writeLong(mTimestampNanos);
    }

    /** 声明该 Parcelable 不包含文件描述符。 */
    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<BleDevice> CREATOR = new Creator<BleDevice>() {
        /** 从 Parcel 还原设备和扫描元数据。 */
        @Override
        public BleDevice createFromParcel(Parcel in) {
            return new BleDevice(in);
        }

        /** 为 Android Parcelable 框架创建指定长度的设备数组。 */
        @Override
        public BleDevice[] newArray(int size) {
            return new BleDevice[size];
        }
    };

    /** 读取平台设备名，名称不可用或没有设备对象时返回 null。 */
    public String getName() {
        if (mDevice != null) {
            return mDevice.getName();
        }
        return null;
    }

    /** 读取平台设备地址，没有设备对象时返回 null。 */
    public String getMac() {
        if (mDevice != null) {
            return mDevice.getAddress();
        }
        return null;
    }

    /**
     * 设备唯一标识：设备名 + MAC 地址。
     * 名称可能为空（部分设备广播不带名称），因此不能仅用 MAC 作为 key，
     * 这里沿用与广播包一致的拼接方式，避免同 MAC 不同名称时的歧义。
     */
    public String getKey() {
        if (mDevice != null) {
            String name = mDevice.getName();
            return (name != null ? name : "") + mDevice.getAddress();
        }
        return "";
    }

    /** 返回 FastBle 用于调用底层 API 的平台蓝牙设备。 */
    public BluetoothDevice getDevice() {
        return mDevice;
    }

    /** 替换平台设备对象，设备名、地址和派生的设备键也会随之变化。 */
    public void setDevice(BluetoothDevice device) {
        this.mDevice = device;
    }

    /** 返回原始扫描记录引用，平台未提供记录时可为 null。 */
    public byte[] getScanRecord() {
        return mScanRecord;
    }

    /** 保存原始扫描记录引用。 */
    public void setScanRecord(byte[] scanRecord) {
        this.mScanRecord = scanRecord;
    }

    /** 返回设备包装对象中记录的 RSSI，单位为 dBm。 */
    public int getRssi() {
        return mRssi;
    }

    /** 更新包装对象中记录的 RSSI，单位为 dBm。 */
    public void setRssi(int rssi) {
        this.mRssi = rssi;
    }

    /** 返回扫描结果的纳秒时间戳。 */
    public long getTimestampNanos() {
        return mTimestampNanos;
    }

    /** 更新扫描结果的纳秒时间戳。 */
    public void setTimestampNanos(long timestampNanos) {
        this.mTimestampNanos = timestampNanos;
    }

}

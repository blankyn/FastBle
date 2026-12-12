package com.clj.fastble.exception;


/**
 * 系统 GATT 回调返回非成功状态码时交给操作失败回调的错误对象，保留原始状态码。
 */
public class GattException extends BleException {

    /** 系统 BluetoothGattCallback 返回的原始状态码 */
    private int gattStatus;

    /** 用平台 GATT 状态码构造一次操作失败的错误对象。 */
    public GattException(int gattStatus) {
        super(ERROR_CODE_GATT, "Gatt Exception Occurred! ");
        this.gattStatus = gattStatus;
    }

    /** 返回操作失败时 Android 回报的原始 GATT 状态码。 */
    public int getGattStatus() {
        return gattStatus;
    }

    /** 更新错误对象保存的原始 GATT 状态码。 */
    public GattException setGattStatus(int gattStatus) {
        this.gattStatus = gattStatus;
        return this;
    }

    /** 在基础错误描述之外输出平台 GATT 状态码。 */
    @Override
    public String toString() {
        return "GattException{" +
               "gattStatus=" + gattStatus +
               "} " + super.toString();
    }
}

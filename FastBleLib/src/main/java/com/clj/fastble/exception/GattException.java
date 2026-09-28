package com.clj.fastble.exception;


/**
 * 系统 GATT 回调返回非成功状态码时抛出的异常，携带原始 gattStatus 供上层排查。
 */
public class GattException extends BleException {

    /** 系统 BluetoothGattCallback 返回的原始状态码 */
    private int gattStatus;

    public GattException(int gattStatus) {
        super(ERROR_CODE_GATT, "Gatt Exception Occurred! ");
        this.gattStatus = gattStatus;
    }

    public int getGattStatus() {
        return gattStatus;
    }

    public GattException setGattStatus(int gattStatus) {
        this.gattStatus = gattStatus;
        return this;
    }

    @Override
    public String toString() {
        return "GattException{" +
               "gattStatus=" + gattStatus +
               "} " + super.toString();
    }
}

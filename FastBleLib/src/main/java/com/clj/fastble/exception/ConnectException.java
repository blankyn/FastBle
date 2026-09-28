package com.clj.fastble.exception;

import android.bluetooth.BluetoothGatt;


/**
 * 连接过程中失败抛出的异常，比 GattException 多携带一个 BluetoothGatt 引用，
 * 方便上层在连接失败时仍能拿到 gatt 对象做进一步处理（如手动 close）。
 */
public class ConnectException extends BleException {

    private BluetoothGatt bluetoothGatt;
    /** 系统 BluetoothGattCallback 返回的原始状态码 */
    private int gattStatus;

    public ConnectException(BluetoothGatt bluetoothGatt, int gattStatus) {
        super(ERROR_CODE_GATT, "Gatt Exception Occurred! ");
        this.bluetoothGatt = bluetoothGatt;
        this.gattStatus = gattStatus;
    }

    public int getGattStatus() {
        return gattStatus;
    }

    public ConnectException setGattStatus(int gattStatus) {
        this.gattStatus = gattStatus;
        return this;
    }

    public BluetoothGatt getBluetoothGatt() {
        return bluetoothGatt;
    }

    public ConnectException setBluetoothGatt(BluetoothGatt bluetoothGatt) {
        this.bluetoothGatt = bluetoothGatt;
        return this;
    }

    @Override
    public String toString() {
        return "ConnectException{" +
               "gattStatus=" + gattStatus +
               ", bluetoothGatt=" + bluetoothGatt +
               "} " + super.toString();
    }
}

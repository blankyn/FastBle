package com.clj.fastble.exception;

import android.bluetooth.BluetoothGatt;


/**
 * 连接失败回调中的错误对象，保留系统的 GATT 状态码和连接对象引用。
 * 连接失败的清理由库负责，引用可能为空，也可能指向已关闭的连接。
 */
public class ConnectException extends BleException {

    private BluetoothGatt bluetoothGatt;
    /** 系统 BluetoothGattCallback 返回的原始状态码 */
    private int gattStatus;

    /** 构造连接错误对象，同时保留平台 GATT 状态和连接引用。 */
    public ConnectException(BluetoothGatt bluetoothGatt, int gattStatus) {
        super(ERROR_CODE_GATT, "Gatt Exception Occurred! ");
        this.bluetoothGatt = bluetoothGatt;
        this.gattStatus = gattStatus;
    }

    /** 取得连接失败时保存的平台 GATT 状态码。 */
    public int getGattStatus() {
        return gattStatus;
    }

    /** 更新记录的平台 GATT 状态码。 */
    public ConnectException setGattStatus(int gattStatus) {
        this.gattStatus = gattStatus;
        return this;
    }

    /** 取得失败事件中保存的 GATT 引用，该引用可能已被关闭。 */
    public BluetoothGatt getBluetoothGatt() {
        return bluetoothGatt;
    }

    /** 替换错误对象中记录的 GATT 引用。 */
    public ConnectException setBluetoothGatt(BluetoothGatt bluetoothGatt) {
        this.bluetoothGatt = bluetoothGatt;
        return this;
    }

    /** 格式化连接失败的状态码、GATT 引用及基础错误信息。 */
    @Override
    public String toString() {
        return "ConnectException{" +
               "gattStatus=" + gattStatus +
               ", bluetoothGatt=" + bluetoothGatt +
               "} " + super.toString();
    }
}


package com.clj.fastble.callback;

import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;

import com.clj.fastble.data.BleDevice;
import com.clj.fastble.exception.BleException;


/**
 * 连接生命周期回调，用于 BleManager#connect(...)。
 * 继承系统 {@link BluetoothGattCallback} 只是为了类型上的便利（实际未使用其父类方法），
 * 真正的连接状态流转（连接中→已连接/失败→断开）由 BleBluetooth 内部状态机驱动，
 * 并通过这里的四个抽象方法通知调用方。建议在主线程发起连接，因为连接开始和部分
 * 参数校验或连接发起失败的回调会在调用线程直接执行。
 */
public abstract class BleGattCallback extends BluetoothGattCallback {

    /** 开始发起连接（GATT connectGatt 调用后立即触发） */
    public abstract void onStartConnect();

    /** 连接失败（包括连接超时、发现服务失败、重试次数用尽等） */
    public abstract void onConnectFail(BleDevice bleDevice, BleException exception);

    /** 连接成功（已完成 discoverServices，服务发现成功后才算真正连接完成） */
    public abstract void onConnectSuccess(BleDevice bleDevice, BluetoothGatt gatt, int status);

    /** 连接断开，isActiveDisConnected 区分是本地主动断开还是设备侧/异常断开 */
    public abstract void onDisConnected(boolean isActiveDisConnected, BleDevice device, BluetoothGatt gatt, int status);

}

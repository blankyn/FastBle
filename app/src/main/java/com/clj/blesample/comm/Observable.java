package com.clj.blesample.comm;


import com.clj.fastble.data.BleDevice;

/**
 * 管理设备断开事件的订阅者，并将事件转发给已注册的观察者。
 */
public interface Observable {

    /** 登记一个接收设备断开事件的观察者。 */
    void addObserver(Observer obj);

    /** 解除指定观察者的断开事件订阅。 */
    void deleteObserver(Observer obj);

    /** 将指定设备的断开事件转发给已登记的观察者。 */
    void notifyObserver(BleDevice bleDevice);
}

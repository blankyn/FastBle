package com.clj.blesample.comm;


import com.clj.fastble.data.BleDevice;

/**
 * 接收 Demo 内部转发的设备断开事件，页面可按设备键判断是否与自身有关。
 */
public interface Observer {

    /** 接收指定设备的断开事件。 */
    void disConnected(BleDevice bleDevice);
}

package com.clj.fastble.data;


/**
 * 连接状态变化时通过 Handler Message.obj 传递的参数：GATT 状态码 + 是否为主动断开。
 * 用于 BleBluetooth 内部在 MSG_CONNECT_FAIL / MSG_DISCONNECTED 等消息间传递上下文，
 * 避免 Handler 消息本身承载过多字段。
 */
public class BleConnectStateParameter {

    /** 触发本次状态变化时的 GATT 状态码 */
    private int status;
    /** 是否由本地主动断开连接（区分主动断开与设备侧断开/异常断开） */
    private boolean isActive;

    /** 用平台返回的状态码构造连接事件参数。 */
    public BleConnectStateParameter(int status) {
        this.status = status;
    }

    /** 返回消息携带的平台 GATT 状态码。 */
    public int getStatus() {
        return status;
    }

    /** 更新消息携带的平台 GATT 状态码。 */
    public void setStatus(int status) {
        this.status = status;
    }

    /** 返回此事件是否由应用主动断开触发。 */
    public boolean isActive() {
        return isActive;
    }

    /** 在向主线程投递断开消息之前记录主动断开标志。 */
    public void setActive(boolean active) {
        isActive = active;
    }

}

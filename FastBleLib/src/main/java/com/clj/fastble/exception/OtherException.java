package com.clj.fastble.exception;


/**
 * 除超时、GATT 状态异常之外的其他错误，例如参数非法、设备未连接、
 * 特征值不支持该操作、系统 API 调用返回 false 等，均使用该类型并附带具体描述。
 */
public class OtherException extends BleException {

    /** 用具体原因构造其他类 BLE 错误。 */
    public OtherException(String description) {
        super(ERROR_CODE_OTHER, description);
    }

}

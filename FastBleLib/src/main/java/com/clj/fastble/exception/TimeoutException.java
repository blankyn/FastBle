package com.clj.fastble.exception;


/**
 * 操作超时异常：在 BleManager 配置的超时时间内未收到系统 GATT 回调。
 */
public class TimeoutException extends BleException {

    public TimeoutException() {
        super(ERROR_CODE_TIMEOUT, "Timeout Exception Occurred!");
    }

}

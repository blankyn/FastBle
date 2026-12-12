package com.clj.fastble.exception;


/**
 * 连接或 GATT 操作在各自的超时时间内未完成时，由相应的失败回调返回。
 */
public class TimeoutException extends BleException {

    /** 构造用于连接或操作未在规定时间内完成的错误对象。 */
    public TimeoutException() {
        super(ERROR_CODE_TIMEOUT, "Timeout Exception Occurred!");
    }

}

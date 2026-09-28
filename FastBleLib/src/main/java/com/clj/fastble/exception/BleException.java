package com.clj.fastble.exception;

import java.io.Serializable;


/**
 * 所有 BLE 异常的基类，携带一个错误码分类（超时/GATT/其他）与描述信息。
 * 各类失败回调（BleWriteCallback#onWriteFailure 等）统一以此为参数类型。
 */
public abstract class BleException implements Serializable {

    private static final long serialVersionUID = 8004414918500865564L;

    /** 操作超时（未在 operateTimeout / connectOverTime 内收到系统回调） */
    public static final int ERROR_CODE_TIMEOUT = 100;
    /** 系统 GATT 回调返回了非成功状态码 */
    public static final int ERROR_CODE_GATT = 101;
    /** 其他错误（参数非法、设备未连接、特征值不支持该操作等） */
    public static final int ERROR_CODE_OTHER = 102;

    private int code;
    private String description;

    public BleException(int code, String description) {
        this.code = code;
        this.description = description;
    }

    public int getCode() {
        return code;
    }

    public BleException setCode(int code) {
        this.code = code;
        return this;
    }

    public String getDescription() {
        return description;
    }

    public BleException setDescription(String description) {
        this.description = description;
        return this;
    }

    @Override
    public String toString() {
        return "BleException { " +
               "code=" + code +
               ", description='" + description + '\'' +
               '}';
    }
}

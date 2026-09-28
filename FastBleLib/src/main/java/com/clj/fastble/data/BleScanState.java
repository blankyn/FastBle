package com.clj.fastble.data;


/**
 * 扫描状态，用于防止重复发起扫描（BleScanner 同一时刻只允许一次扫描）。
 */
public enum BleScanState {

    /** 空闲，未在扫描 */
    STATE_IDLE(-1),
    /** 扫描中 */
    STATE_SCANNING(0X01);

    private int code;

    BleScanState(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}

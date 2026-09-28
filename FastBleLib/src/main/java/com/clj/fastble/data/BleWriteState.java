package com.clj.fastble.data;



/**
 * 写操作状态常量。
 */
public class BleWriteState {

    /** 单包写入（未分包时，current/total 均为该值，表示"仅一包"） */
    public static final int DATA_WRITE_SINGLE = 1;
}

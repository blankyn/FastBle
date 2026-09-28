package com.clj.fastble.utils;


import android.util.Log;

/**
 * 库内部统一日志封装，固定 tag 为 "FastBle"。
 * 是否输出由 {@link #isPrint} 控制，对应 BleManager#enableLog(boolean) 的开关。
 */
public final class BleLog {

    public static boolean isPrint = true;
    private static final String defaultTag = "FastBle";

    public static void d(String msg) {
        if (isPrint && msg != null)
            Log.d(defaultTag, msg);
    }

    public static void i(String msg) {
        if (isPrint && msg != null)
            Log.i(defaultTag, msg);
    }

    public static void w(String msg) {
        if (isPrint && msg != null)
            Log.w(defaultTag, msg);
    }

    public static void e(String msg) {
        if (isPrint && msg != null)
            Log.e(defaultTag, msg);
    }

}

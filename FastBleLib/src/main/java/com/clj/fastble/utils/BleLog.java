package com.clj.fastble.utils;


import android.util.Log;

/**
 * 库内部统一日志封装，固定 tag 为 "FastBle"。
 * 是否输出由 {@link #isPrint} 控制，对应 BleManager#enableLog(boolean) 的开关。
 */
public final class BleLog {

    public static boolean isPrint = true;
    private static final String defaultTag = "FastBle";

    /** 在库日志启用时输出 Debug 级别信息。 */
    public static void d(String msg) {
        if (isPrint && msg != null)
            Log.d(defaultTag, msg);
    }

    /** 在库日志启用时输出 Info 级别信息。 */
    public static void i(String msg) {
        if (isPrint && msg != null)
            Log.i(defaultTag, msg);
    }

    /** 在库日志启用时输出 Warning 级别信息。 */
    public static void w(String msg) {
        if (isPrint && msg != null)
            Log.w(defaultTag, msg);
    }

    /** 在库日志启用时输出 Error 级别信息。 */
    public static void e(String msg) {
        if (isPrint && msg != null)
            Log.e(defaultTag, msg);
    }

}

package com.clj.fastble.utils;

/**
 * 十六进制字符串与字节数组之间的转换工具，主要用于日志打印（如打印扫描记录/读写数据）
 * 以及库内部对 byte[] 数据的调试展示。
 */
public class HexUtil {

    private static final char[] DIGITS_LOWER = {'0', '1', '2', '3', '4', '5',
            '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'};

    private static final char[] DIGITS_UPPER = {'0', '1', '2', '3', '4', '5',
            '6', '7', '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'};

    /** 以小写形式将每个字节编码为两个十六进制字符，返回字符数组。 */
    public static char[] encodeHex(byte[] data) {
        return encodeHex(data, true);
    }

    /** 按指定的大小写编码字节数组，返回十六进制字符数组。 */
    public static char[] encodeHex(byte[] data, boolean toLowerCase) {
        return encodeHex(data, toLowerCase ? DIGITS_LOWER : DIGITS_UPPER);
    }

    /** 用给定字符表分别编码字节的高四位和低四位，输入为 null 时返回 null。 */
    protected static char[] encodeHex(byte[] data, char[] toDigits) {
        if (data == null)
            return null;
        int l = data.length;
        char[] out = new char[l << 1];
        for (int i = 0, j = 0; i < l; i++) {
            out[j++] = toDigits[(0xF0 & data[i]) >>> 4];
            out[j++] = toDigits[0x0F & data[i]];
        }
        return out;
    }


    /** 将字节数组编码成连续的小写十六进制字符串。 */
    public static String encodeHexStr(byte[] data) {
        return encodeHexStr(data, true);
    }

    /** 按指定的大小写将字节数组编码成连续的十六进制字符串。 */
    public static String encodeHexStr(byte[] data, boolean toLowerCase) {
        return encodeHexStr(data, toLowerCase ? DIGITS_LOWER : DIGITS_UPPER);
    }


    /** 用给定字符表生成十六进制字符串，调用方需要提供非 null 的字节数组。 */
    protected static String encodeHexStr(byte[] data, char[] toDigits) {
        return new String(encodeHex(data, toDigits));
    }

    /** 将字节数组格式化为不带空格的小写十六进制字符串，无数据时返回 null。 */
    public static String formatHexString(byte[] data) {
        return formatHexString(data, false);
    }

    /**
     * 将字节数组格式化为十六进制字符串，主要用于日志输出。
     *
     * @param addSpace 是否在每个字节之间插入空格分隔，便于阅读
     */
    public static String formatHexString(byte[] data, boolean addSpace) {
        if (data == null || data.length < 1)
            return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < data.length; i++) {
            String hex = Integer.toHexString(data[i] & 0xFF);
            if (hex.length() == 1) {
                hex = '0' + hex;
            }
            sb.append(hex);
            if (addSpace)
                sb.append(" ");
        }
        return sb.toString().trim();
    }

    /** 严格解码十六进制字符对，字符个数为奇数或存在非法字符时抛出异常。 */
    public static byte[] decodeHex(char[] data) {
        int len = data.length;

        if ((len & 0x01) != 0) {
            throw new RuntimeException("Odd number of characters.");
        }

        byte[] out = new byte[len >> 1];

        // 两个字符组成一个字节
        for (int i = 0, j = 0; j < len; i++) {
            int f = toDigit(data[j], j) << 4;
            j++;
            f = f | toDigit(data[j], j);
            j++;
            out[i] = (byte) (f & 0xFF);
        }

        return out;
    }


    /** 解码单个十六进制字符，非法字符的异常信息包含原始位置。 */
    protected static int toDigit(char ch, int index) {
        int digit = Character.digit(ch, 16);
        if (digit == -1) {
            throw new RuntimeException("Illegal hexadecimal character " + ch
                    + " at index " + index);
        }
        return digit;
    }


    /** 去掉首尾空白后按字符对解码，剩余的单个字符会被忽略。 */
    public static byte[] hexStringToBytes(String hexString) {
        if (hexString == null || hexString.equals("")) {
            return null;
        }
        hexString = hexString.trim();
        hexString = hexString.toUpperCase();
        int length = hexString.length() / 2;
        char[] hexChars = hexString.toCharArray();
        byte[] d = new byte[length];
        for (int i = 0; i < length; i++) {
            int pos = i * 2;
            d[i] = (byte) (charToByte(hexChars[pos]) << 4 | charToByte(hexChars[pos + 1]));
        }
        return d;
    }

    /** 查找大写十六进制字符的数值，字符不在表中时返回 -1。 */
    public static byte charToByte(char c) {
        return (byte) "0123456789ABCDEF".indexOf(c);
    }

    /**
     * 取出 data 中指定位置的单个字节，并格式化为两位十六进制字符串。
     */
    public static String extractData(byte[] data, int position) {
        return HexUtil.formatHexString(new byte[]{data[position]});
    }

}

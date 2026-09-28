package com.clj.fastble.data;



/**
 * 内部 Handler 消息码与 Bundle key 常量集合。
 * BleBluetooth、BleConnector、BleScanPresenter、SplitWriter 之间通过这些常量传递状态，
 * 修改时需要保证发送方与接收方（各自的 Handler.handleMessage）同步更新。
 */
public class BleMsg {

    // 扫描相关
    /** 扫描到一个设备（在 ScanHandler 中流转） */
    public static final int MSG_SCAN_DEVICE = 0X00;

    // 连接相关
    /** 连接失败，可能触发重连 */
    public static final int MSG_CONNECT_FAIL = 0x01;
    /** 连接已断开 */
    public static final int MSG_DISCONNECTED = 0x02;
    /** 触发重新连接 */
    public static final int MSG_RECONNECT = 0x03;
    /** 触发发现服务（discoverServices） */
    public static final int MSG_DISCOVER_SERVICES = 0x04;
    /** 发现服务失败 */
    public static final int MSG_DISCOVER_FAIL = 0x05;
    /** 发现服务成功，即认为连接完全建立 */
    public static final int MSG_DISCOVER_SUCCESS = 0x06;
    /** 连接超时 */
    public static final int MSG_CONNECT_OVER_TIME = 0x07;

    // 订阅通知（Notify）相关
    /** 订阅通知操作的超时哨兵消息 */
    public static final int MSG_CHA_NOTIFY_START = 0x11;
    /** 订阅通知的开启/关闭结果（写描述符的结果） */
    public static final int MSG_CHA_NOTIFY_RESULT = 0x12;
    /** 订阅期间特征值发生变化（收到设备推送的数据） */
    public static final int MSG_CHA_NOTIFY_DATA_CHANGE = 0x13;
    public static final String KEY_NOTIFY_BUNDLE_STATUS = "notify_status";
    public static final String KEY_NOTIFY_BUNDLE_VALUE = "notify_value";

    // 指示（Indicate）相关，语义与 Notify 一致，仅描述符值不同
    /** 订阅指示操作的超时哨兵消息 */
    public static final int MSG_CHA_INDICATE_START = 0x21;
    /** 订阅指示的开启/关闭结果 */
    public static final int MSG_CHA_INDICATE_RESULT = 0x22;
    /** 订阅期间特征值发生变化 */
    public static final int MSG_CHA_INDICATE_DATA_CHANGE = 0x23;
    public static final String KEY_INDICATE_BUNDLE_STATUS = "indicate_status";
    public static final String KEY_INDICATE_BUNDLE_VALUE = "indicate_value";

    // 写特征值相关
    /** 写操作的超时哨兵消息 */
    public static final int MSG_CHA_WRITE_START = 0x31;
    /** 单包写入结果 */
    public static final int MSG_CHA_WRITE_RESULT = 0x32;
    /** SplitWriter 分包写入时，触发下一包发送 */
    public static final int MSG_SPLIT_WRITE_NEXT = 0x33;
    public static final String KEY_WRITE_BUNDLE_STATUS = "write_status";
    public static final String KEY_WRITE_BUNDLE_VALUE = "write_value";

    // 读特征值相关
    /** 读操作的超时哨兵消息 */
    public static final int MSG_CHA_READ_START = 0x41;
    /** 读操作结果 */
    public static final int MSG_CHA_READ_RESULT = 0x42;
    public static final String KEY_READ_BUNDLE_STATUS = "read_status";
    public static final String KEY_READ_BUNDLE_VALUE = "read_value";

    // 读取信号强度（Rssi）相关
    /** 读 RSSI 操作的超时哨兵消息 */
    public static final int MSG_READ_RSSI_START = 0x51;
    /** 读 RSSI 操作结果 */
    public static final int MSG_READ_RSSI_RESULT = 0x52;
    public static final String KEY_READ_RSSI_BUNDLE_STATUS = "rssi_status";
    public static final String KEY_READ_RSSI_BUNDLE_VALUE = "rssi_value";

    // 设置 MTU 相关
    /** 设置 MTU 操作的超时哨兵消息 */
    public static final int MSG_SET_MTU_START = 0x61;
    /** 设置 MTU 操作结果 */
    public static final int MSG_SET_MTU_RESULT = 0x62;
    public static final String KEY_SET_MTU_BUNDLE_STATUS = "mtu_status";
    public static final String KEY_SET_MTU_BUNDLE_VALUE = "mtu_value";



}

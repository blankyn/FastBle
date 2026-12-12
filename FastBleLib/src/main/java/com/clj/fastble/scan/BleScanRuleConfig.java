package com.clj.fastble.scan;


import com.clj.fastble.BleManager;

import java.util.UUID;

/**
 * 扫描过滤规则配置，通过内部 {@link Builder} 构建后传入 BleManager#initScanRule(...)。
 * 各过滤条件（服务 UUID / 设备名 / MAC）之间为"与"关系，全部满足才算匹配。
 */
public class BleScanRuleConfig {

    /** 按服务 UUID 过滤，为空则不过滤 */
    private UUID[] mServiceUuids = null;
    /** 按设备名过滤，为空则不过滤 */
    private String[] mDeviceNames = null;
    /** 按 MAC 地址过滤，为空则不过滤 */
    private String mDeviceMac = null;
    /** 扫描到匹配设备后是否自动发起连接（用于 scanAndConnect） */
    private boolean mAutoConnect = false;
    /** 设备名匹配是否使用模糊匹配（contains），否则要求全等 */
    private boolean mFuzzy = false;
    /** 扫描超时时间，超过该时长自动停止扫描 */
    private long mScanTimeOut = BleManager.DEFAULT_SCAN_TIME;

    /** 返回用于平台扫描筛选的服务 UUID 列表。 */
    public UUID[] getServiceUuids() {
        return mServiceUuids;
    }

    /** 返回用于扫描匹配的候选设备名称。 */
    public String[] getDeviceNames() {
        return mDeviceNames;
    }

    /** 返回要匹配的设备地址。 */
    public String getDeviceMac() {
        return mDeviceMac;
    }

    /** 返回后续 GATT 连接使用的 autoConnect 参数。 */
    public boolean isAutoConnect() {
        return mAutoConnect;
    }

    /** 返回设备名称是否采用包含匹配。 */
    public boolean isFuzzy() {
        return mFuzzy;
    }

    /** 返回扫描超时毫秒数，非正值表示不安排自动停止。 */
    public long getScanTimeOut() {
        return mScanTimeOut;
    }

    /**
     * 集中配置扫描匹配条件、超时以及后续连接使用的 autoConnect 参数。
     */
    public static class Builder {

        private UUID[] mServiceUuids = null;
        private String[] mDeviceNames = null;
        private String mDeviceMac = null;
        private boolean mAutoConnect = false;
        private boolean mFuzzy = false;
        private long mTimeOut = BleManager.DEFAULT_SCAN_TIME;

        /** 设置可用于平台扫描筛选的服务 UUID。 */
        public Builder setServiceUuids(UUID[] uuids) {
            this.mServiceUuids = uuids;
            return this;
        }

        /**
         * 设置设备名过滤条件，支持传入多个候选名称（命中其一即算匹配）。
         *
         * @param fuzzy 是否模糊匹配（设备广播名包含 name 即可），否则要求完全相等
         */
        public Builder setDeviceName(boolean fuzzy, String... name) {
            this.mFuzzy = fuzzy;
            this.mDeviceNames = name;
            return this;
        }

        /** 设置扫描时需要匹配的设备地址。 */
        public Builder setDeviceMac(String mac) {
            this.mDeviceMac = mac;
            return this;
        }

        /** 指定后续发起 GATT 连接时传入的 autoConnect 参数。 */
        public Builder setAutoConnect(boolean autoConnect) {
            this.mAutoConnect = autoConnect;
            return this;
        }

        /** 设置本轮扫描的超时毫秒数，传入非正值可关闭定时停止。 */
        public Builder setScanTimeOut(long timeOut) {
            this.mTimeOut = timeOut;
            return this;
        }

        /** 把构建器保存的筛选条件、连接参数和超时复制到配置对象。 */
        void applyConfig(BleScanRuleConfig config) {
            config.mServiceUuids = this.mServiceUuids;
            config.mDeviceNames = this.mDeviceNames;
            config.mDeviceMac = this.mDeviceMac;
            config.mAutoConnect = this.mAutoConnect;
            config.mFuzzy = this.mFuzzy;
            config.mScanTimeOut = this.mTimeOut;
        }

        /** 构建可传给 BleManager 的扫描规则。 */
        public BleScanRuleConfig build() {
            BleScanRuleConfig config = new BleScanRuleConfig();
            applyConfig(config);
            return config;
        }

    }


}

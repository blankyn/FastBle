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

    public UUID[] getServiceUuids() {
        return mServiceUuids;
    }

    public String[] getDeviceNames() {
        return mDeviceNames;
    }

    public String getDeviceMac() {
        return mDeviceMac;
    }

    public boolean isAutoConnect() {
        return mAutoConnect;
    }

    public boolean isFuzzy() {
        return mFuzzy;
    }

    public long getScanTimeOut() {
        return mScanTimeOut;
    }

    public static class Builder {

        private UUID[] mServiceUuids = null;
        private String[] mDeviceNames = null;
        private String mDeviceMac = null;
        private boolean mAutoConnect = false;
        private boolean mFuzzy = false;
        private long mTimeOut = BleManager.DEFAULT_SCAN_TIME;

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

        public Builder setDeviceMac(String mac) {
            this.mDeviceMac = mac;
            return this;
        }

        public Builder setAutoConnect(boolean autoConnect) {
            this.mAutoConnect = autoConnect;
            return this;
        }

        public Builder setScanTimeOut(long timeOut) {
            this.mTimeOut = timeOut;
            return this;
        }

        void applyConfig(BleScanRuleConfig config) {
            config.mServiceUuids = this.mServiceUuids;
            config.mDeviceNames = this.mDeviceNames;
            config.mDeviceMac = this.mDeviceMac;
            config.mAutoConnect = this.mAutoConnect;
            config.mFuzzy = this.mFuzzy;
            config.mScanTimeOut = this.mTimeOut;
        }

        public BleScanRuleConfig build() {
            BleScanRuleConfig config = new BleScanRuleConfig();
            applyConfig(config);
            return config;
        }

    }


}

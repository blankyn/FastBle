package com.clj.fastble.bluetooth;


import android.bluetooth.BluetoothDevice;

import com.clj.fastble.BleManager;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.utils.BleLruHashMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 多设备连接管理器，是 FastBle 支持"同时连接多个设备"的核心。
 * <p>
 * 维护两张表：
 * - {@link #bleTempHashMap}：连接建立过程中的临时表，从 {@code connect()} 调用开始到连接成功/失败结束；
 * - {@link #bleLruHashMap}：已成功建立连接的设备缓存，容量受 {@code BleManager#getMaxConnectCount()} 限制，
 *   超出容量时会按 LRU 策略自动断开并淘汰最久未使用的连接。
 * <p>
 * 两张表按设备 key（名称+MAC）区分不同设备，各自内部由 BleBluetooth 负责实际的连接与状态维护。
 */
public class MultipleBluetoothController {

    private final BleLruHashMap<String, BleBluetooth> bleLruHashMap;
    private final HashMap<String, BleBluetooth> bleTempHashMap;

    /** 按全局连接上限初始化 LRU 缓存，并创建连接中的临时表。 */
    public MultipleBluetoothController() {
        bleLruHashMap = new BleLruHashMap<>(BleManager.getInstance().getMaxConnectCount());
        bleTempHashMap = new HashMap<>();
    }

    /**
     * 为本次连接请求创建 BleBluetooth 实例。设备键尚未登记时，将实例放入临时表。
     * 服务发现成功后由连接状态机更新临时表和已连接缓存。
     */
    public synchronized BleBluetooth buildConnectingBle(BleDevice bleDevice) {
        BleBluetooth bleBluetooth = new BleBluetooth(bleDevice);
        if (!bleTempHashMap.containsKey(bleBluetooth.getDeviceKey())) {
            bleTempHashMap.put(bleBluetooth.getDeviceKey(), bleBluetooth);
        }
        return bleBluetooth;
    }

    /**
     * 从临时表中移除，通常在连接成功（转入正式表）或连接失败（放弃）时调用。
     */
    public synchronized void removeConnectingBle(BleBluetooth bleBluetooth) {
        if (bleBluetooth == null) {
            return;
        }
        if (bleTempHashMap.containsKey(bleBluetooth.getDeviceKey())) {
            bleTempHashMap.remove(bleBluetooth.getDeviceKey());
        }
    }

    /**
     * 连接成功后调用，将 BleBluetooth 转入正式的已连接缓存。
     */
    public synchronized void addBleBluetooth(BleBluetooth bleBluetooth) {
        if (bleBluetooth == null) {
            return;
        }
        if (!bleLruHashMap.containsKey(bleBluetooth.getDeviceKey())) {
            bleLruHashMap.put(bleBluetooth.getDeviceKey(), bleBluetooth);
        }
    }

    /**
     * 从已连接缓存中移除（连接断开时调用），不会主动触发断开动作。
     */
    public synchronized void removeBleBluetooth(BleBluetooth bleBluetooth) {
        if (bleBluetooth == null) {
            return;
        }
        if (bleLruHashMap.containsKey(bleBluetooth.getDeviceKey())) {
            bleLruHashMap.remove(bleBluetooth.getDeviceKey());
        }
    }

    /** 检查指定 BLE 设备是否已登记在已连接缓存中。 */
    public synchronized boolean isContainDevice(BleDevice bleDevice) {
        return bleDevice != null && bleLruHashMap.containsKey(bleDevice.getKey());
    }

    /** 用平台设备的名称和地址生成键，检查它是否已登记在已连接缓存中。 */
    public synchronized boolean isContainDevice(BluetoothDevice bluetoothDevice) {
        if (bluetoothDevice == null) return false;
        String name = bluetoothDevice.getName();
        return bleLruHashMap.containsKey((name != null ? name : "") + bluetoothDevice.getAddress());
    }

    /** 从已连接缓存取得设备的连接封装，未找到时返回 null。 */
    public synchronized BleBluetooth getBleBluetooth(BleDevice bleDevice) {
        if (bleDevice != null) {
            if (bleLruHashMap.containsKey(bleDevice.getKey())) {
                return bleLruHashMap.get(bleDevice.getKey());
            }
        }
        return null;
    }

    /** 只有目标设备存在于已连接缓存时，才请求该连接主动断开。 */
    public synchronized void disconnect(BleDevice bleDevice) {
        if (isContainDevice(bleDevice)) {
            getBleBluetooth(bleDevice).disconnect();
        }
    }

    /**
     * 断开所有已连接设备并清空缓存。
     */
    public synchronized void disconnectAllDevice() {
        for (Map.Entry<String, BleBluetooth> stringBleBluetoothEntry : bleLruHashMap.entrySet()) {
            stringBleBluetoothEntry.getValue().disconnect();
        }
        bleLruHashMap.clear();
    }

    /**
     * 释放全部资源：断开并销毁所有已连接设备，同时清理连接中的临时表。
     * 用于 BleManager#destroy()，通常在应用退出或不再需要 BLE 功能时调用。
     */
    public synchronized void destroy() {
        for (Map.Entry<String, BleBluetooth> stringBleBluetoothEntry : bleLruHashMap.entrySet()) {
            stringBleBluetoothEntry.getValue().destroy();
        }
        bleLruHashMap.clear();
        for (Map.Entry<String, BleBluetooth> stringBleBluetoothEntry : bleTempHashMap.entrySet()) {
            stringBleBluetoothEntry.getValue().destroy();
        }
        bleTempHashMap.clear();
    }

    /**
     * 获取已连接设备列表，按设备 key 排序，保证多次调用顺序稳定。
     */
    public synchronized List<BleBluetooth> getBleBluetoothList() {
        List<BleBluetooth> bleBluetoothList = new ArrayList<>(bleLruHashMap.values());
        Collections.sort(bleBluetoothList, new Comparator<BleBluetooth>() {
            /** 忽略大小写比较两个设备键，使返回的连接列表按键排序。 */
            @Override
            public int compare(BleBluetooth lhs, BleBluetooth rhs) {
                return lhs.getDeviceKey().compareToIgnoreCase(rhs.getDeviceKey());
            }
        });
        return bleBluetoothList;
    }

    /** 先清理失效的连接缓存，再返回按设备键排序的设备列表。 */
    public synchronized List<BleDevice> getDeviceList() {
        refreshConnectedDevice();
        List<BleDevice> deviceList = new ArrayList<>();
        for (BleBluetooth BleBluetooth : getBleBluetoothList()) {
            if (BleBluetooth != null) {
                deviceList.add(BleBluetooth.getDevice());
            }
        }
        return deviceList;
    }

    /**
     * 校验缓存中的设备是否仍处于真实连接状态（以系统 BluetoothManager 的状态为准），
     * 清理掉已经不再连接、但因某种原因未走正常断开流程而残留在缓存中的记录。
     */
    public void refreshConnectedDevice() {
        List<BleBluetooth> bluetoothList = getBleBluetoothList();
        for (int i = 0; bluetoothList != null && i < bluetoothList.size(); i++) {
            BleBluetooth bleBluetooth = bluetoothList.get(i);
            if (!BleManager.getInstance().isConnected(bleBluetooth.getDevice())) {
                removeBleBluetooth(bleBluetooth);
            }
        }
    }


}

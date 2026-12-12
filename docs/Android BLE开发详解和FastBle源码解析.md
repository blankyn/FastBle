# Android BLE 开发详解和 FastBle 源码解析

因为自己的项目中有用到了蓝牙相关的功能，所以之前也断断续续地针对蓝牙通信尤其是BLE通信进行了一番探索，整理出了一个开源框架FastBle与各位分享经验。
源码地址：

<https://github.com/Jasonchenlijian/FastBle>

随着对FastBle框架关注的人越来越多，与我讨论问题的小伙伴也多起来，所以整理了一篇文章，详细介绍一下框架的用法，一些坑，还有我对Android BLE开发实践方面的理解。

文章分为3个部分：

1. FastBle的使用
2. BLE开发实践方面的理解
3. FastBle源码解析

## 1. FastBle的使用

### 1.1 声明权限

当前项目的 `minSdk` 为 21，`compileSdk` 和 `targetSdk` 均为 35。FastBleLib 已声明下列权限，应用依赖该库后会通过 Manifest 合并获得这些声明。[项目 SDK 配置](../config.gradle) · [库 Manifest](../FastBleLib/src/main/AndroidManifest.xml)

```xml
<!-- Android 11 及以下 -->
<uses-permission android:name="android.permission.BLUETOOTH"
    android:maxSdkVersion="30" />
<uses-permission android:name="android.permission.BLUETOOTH_ADMIN"
    android:maxSdkVersion="30" />

<!-- Android 12+ -->
<uses-permission android:name="android.permission.BLUETOOTH_SCAN" />
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />

<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
```

- Android 11 及以下使用 `BLUETOOTH` 和 `BLUETOOTH_ADMIN`，项目将这两个声明的 `maxSdkVersion` 设为 30。
- Android 12 及以上，按项目的用法，在扫描及连接前申请 `BLUETOOTH_SCAN` 和 `BLUETOOTH_CONNECT`。其中 `BLUETOOTH_CONNECT` 也用于读取蓝牙状态和请求开启蓝牙。
- Demo 在 Android 6.0 及以上还检查 `ACCESS_FINE_LOCATION`，Android 6.0 至 11 上会额外检查系统定位开关。[Demo 权限检查](../app/src/main/java/com/clj/blesample/MainActivity.java)

### 1.2 初始化及配置

```java
@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_main);

    BleManager.getInstance().init(getApplication());
    BleManager.getInstance()
        .enableLog(true)
        .setReConnectCount(1, 5000)
        .setOperateTimeout(5000);
}
```

在使用之前，需要事先调用初始化init(Application app)方法。此外，可以进行一些自定义的配置，比如是否显示框架内部日志，重连次数和重连时间间隔，以及操作超时时间。

### 1.3 扫描外围设备

APP作为中心设备，想要与外围硬件设备建立蓝牙通信的前提是首先得到设备对象，途径是扫描。在调用扫描方法之前，你首先应该先处理下面的准备工作。

#### 检查 BLE 支持、运行时权限和蓝牙开关

在 `AppCompatActivity` 中，可使用下面的流程。点击扫描时调用 `prepareScan()`，并将 `scanDevices()` 接到下方的扫描示例。权限检查沿用项目 Demo 的要求，在 Android 12 及以上申请精确位置时同时提交粗略位置权限。[Android 运行时位置权限](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime)

```java
private final ActivityResultLauncher<String[]> scanPermissionLauncher =
        registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    if (missingScanPermissions().isEmpty()) {
                        requestBluetoothOrScan();
                    }
                });

private final ActivityResultLauncher<Intent> enableBluetoothLauncher =
        registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK
                            && missingScanPermissions().isEmpty()) {
                        requestBluetoothOrScan();
                    }
                });

private void prepareScan() {
    if (!BleManager.getInstance().isSupportBle()) {
        return;
    }

    List<String> missing = missingScanPermissions();
    if (missing.isEmpty()) {
        requestBluetoothOrScan();
    } else {
        scanPermissionLauncher.launch(missing.toArray(new String[0]));
    }
}

private List<String> missingScanPermissions() {
    List<String> missing = new ArrayList<>();

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        addIfMissing(missing, Manifest.permission.BLUETOOTH_SCAN);
        addIfMissing(missing, Manifest.permission.BLUETOOTH_CONNECT);
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
            && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            missing.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
        missing.add(Manifest.permission.ACCESS_FINE_LOCATION);
    }
    return missing;
}

private void addIfMissing(List<String> missing, String permission) {
    if (ContextCompat.checkSelfPermission(this, permission)
            != PackageManager.PERMISSION_GRANTED) {
        missing.add(permission);
    }
}

private void requestBluetoothOrScan() {
    if (!BleManager.getInstance().isBlueEnable()) {
        enableBluetoothLauncher.launch(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE));
        return;
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
            && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        LocationManager location = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (location == null || !location.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
            return;
        }
    }

    scanDevices();
}
```

用户开启系统定位后，可再次点击扫描。Android 13 及以上，面向 API 33 及以上的普通应用应通过 `ACTION_REQUEST_ENABLE` 让用户开启蓝牙。FastBle 的 `enableBluetooth()` 仍封装旧版 `BluetoothAdapter.enable()`，该系统 API 在上述条件下会返回失败。[Android 蓝牙适配器 API](https://developer.android.com/reference/android/bluetooth/BluetoothAdapter#enable())

#### 配置扫描规则

扫描规则可以配置1个或多个，也可以不配置使用默认（扫描10秒）。扫描的时候，会根据配置的过滤选项，对扫描到的设备进行过滤，结果返回过滤后的设备。扫描时间配置为小于等于0，会实现无限扫描，直至调用`BleManager.getInstance().cancelScan()`来中止扫描。

```java
BleScanRuleConfig scanRuleConfig = new BleScanRuleConfig.Builder()
        .setServiceUuids(serviceUuids)      // 只扫描指定的服务的设备，可选
        .setDeviceName(true, names)         // 只扫描指定广播名的设备，可选
        .setDeviceMac(mac)                  // 只扫描指定mac的设备，可选
        .setAutoConnect(isAutoConnect)      // 连接时的autoConnect参数，可选，默认false
        .setScanTimeOut(10000)              // 扫描超时时间，可选，默认10秒
        .build();
BleManager.getInstance().initScanRule(scanRuleConfig);
```

以上准备工作完成后，就可以开始进行扫描。这里的 `scanDevices()` 由上面的 Activity 在权限和系统开关就绪后调用。

```java
private void scanDevices() {
    BleManager.getInstance().scan(new BleScanCallback() {
        @Override
        public void onScanStarted(boolean success) {
        }

        @Override
        public void onLeScan(BleDevice bleDevice) {
        }

        @Override
        public void onScanning(BleDevice bleDevice) {
        }

        @Override
        public void onScanFinished(List<BleDevice> scanResultList) {
        }
    });
}
```

- `onScanStarted(boolean success)` 表示 FastBle 是否发起本次扫描。蓝牙未开启或已有扫描时会报告失败。建议在主线程调用 `scan()`，因为部分失败分支直接在调用线程回调。
- `onLeScan(BleDevice bleDevice)` 在主线程交付原始扫描结果，早于 FastBle 按名称、MAC 地址过滤和去重。同一设备可能多次出现，每次的 RSSI 等信息可能不同。系统层的 Service UUID 过滤仍然适用。
- `onScanning(BleDevice bleDevice)` 在主线程交付通过过滤、按设备去重的结果。普通扫描中每个设备最多回调一次。
- `onScanFinished(List<BleDevice> scanResultList)` 在主线程交付本轮过滤并去重后的结果列表。

### 1.4 设备信息

扫描得到的BLE外围设备，会以BleDevice对象的形式，作为后续操作的最小单元对象。它本身含有这些信息：

- `String getName()`：蓝牙广播名
- `String getMac()`：蓝牙Mac地址
- `byte[] getScanRecord()`：被扫描到时候携带的广播数据
- `int getRssi()`：被扫描到时候的信号强度

后续进行设备连接、断开、判断设备状态，读写操作等时候，都会用到这个对象。可以把它理解为外围蓝牙设备的载体，所有对外围蓝牙设备的操作，都通过这个对象来传导。

### 1.5 连接、断连、监控连接状态

拿到设备对象之后，可以进行连接操作。

```java
BleManager.getInstance().connect(bleDevice, new BleGattCallback() {
    @Override
    public void onStartConnect() {
    }

    @Override
    public void onConnectFail(BleDevice bleDevice, BleException exception) {
    }

    @Override
    public void onConnectSuccess(BleDevice bleDevice, BluetoothGatt gatt, int status) {
    }

    @Override
    public void onDisConnected(boolean isActiveDisConnected, BleDevice bleDevice, BluetoothGatt gatt, int status) {
    }
});
```

- `onStartConnect()`：开始进行连接。
- `onConnectFail(BleDevice bleDevice, BleException exception)` 表示连接失败，并提供对应设备和异常。
- `onConnectSuccess(BleDevice bleDevice, BluetoothGatt gatt, int status)`：连接成功并发现服务。
- `onDisConnected(boolean isActiveDisConnected, BleDevice bleDevice, BluetoothGatt gatt, int status)`：连接断开，特指连接后再断开的情况。在这里可以监控设备的连接状态，一旦连接断开，可以根据自身情况考虑对BleDevice对象进行重连操作。需要注意的是，断开和重连之间最好间隔一段时间，否则可能会出现长时间连接不上的情况。此外，如果通过调用disconnect(BleDevice bleDevice)方法，主动断开蓝牙连接的结果也会在这个方法中回调，此时isActiveDisConnected将会是true。

### 1.6 GATT协议

FastBle 通过 BLE 连接与外设进行 GATT 通信。GATT（Generic Attribute Profile）用服务、特征和描述符组织数据，ATT（Attribute Protocol）负责访问这些结构对应的属性。应用通常在服务发现成功后按 UUID 选择目标服务和特征。[GATT 规范](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core_v7.0/out/en/host/genericattribute-profile-gatt--specification.html)

`connect(bleDevice, callback)` 的返回值是发起连接时取得的 `BluetoothGatt`，可能为 `null`。在 `onConnectSuccess` 中可以直接使用回调参数 `gatt`。在已连接期间，也可以通过 `getBluetoothGatt(bleDevice)` 查询，再遍历已发现的服务和特征。

```java
BluetoothGatt gatt = BleManager.getInstance().getBluetoothGatt(bleDevice);
if (gatt != null) {
    for (BluetoothGattService service : gatt.getServices()) {
        UUID serviceUuid = service.getUuid();

        for (BluetoothGattCharacteristic characteristic : service.getCharacteristics()) {
            UUID characteristicUuid = characteristic.getUuid();
        }
    }
}
```

### 1.7 协议通信

APP与设备建立了连接，并且知道了Service和Characteristic（需要与硬件协议沟通确认）之后，我们就可以通过BLE协议进行通信了。通信的桥梁，主要就是是通过 标准的或者自定义的Characteristic，中文我们称之为“特征”。我们可以从 Characteristic 读数据和写数据。这样就实现了双向的通信。站在APP作为中心设备的角度，常用于数据交互的通信方式主要有3种：接收通知、写、读，此外还有设置最大传输单元，获取实时信号强度等通信操作。

#### 接收通知

外设可以用 Notify 或 Indicate 主动发送特征值，具体方式由特征的属性和外设协议决定。Notify 在 ATT 层无需确认。Indicate 要求对端协议栈确认，连接中断时仍可能交付失败。业务若需要确认应用已经收到并处理数据，应在应用协议中定义应答。[ATT 规范](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-62/out/en/host/attribute-protocol--att-.html)

**打开notify**

```java
BleManager.getInstance().notify(
        bleDevice,
        uuid_service,
        uuid_characteristic_notify,
        new BleNotifyCallback() {
            @Override
            public void onNotifySuccess() {
                // 打开通知操作成功
            }

            @Override
            public void onNotifyFailure(BleException exception) {
                // 打开通知操作失败
            }

            @Override
            public void onCharacteristicChanged(byte[] data) {
                // 打开通知后，设备发过来的数据将在这里出现
            }
        });
```

**关闭notify**

```java
BleManager.getInstance().stopNotify(bleDevice, uuid_service, uuid_characteristic_notify);
```

**打开indicate**

```java
BleManager.getInstance().indicate(
        bleDevice,
        uuid_service,
        uuid_characteristic_indicate,
        new BleIndicateCallback() {
            @Override
            public void onIndicateSuccess() {
                // 打开通知操作成功
            }

            @Override
            public void onIndicateFailure(BleException exception) {
                // 打开通知操作失败
            }

            @Override
            public void onCharacteristicChanged(byte[] data) {
                // 打开通知后，设备发过来的数据将在这里出现
            }
        });
```

**关闭indicate**

```java
BleManager.getInstance().stopIndicate(bleDevice, uuid_service, uuid_characteristic_indicate);
```

订阅和取消订阅都用 `bleDevice` 定位连接，并通过 Service UUID 和 Characteristic UUID 定位特征。UUID 参数使用字符串，大小写均可。

#### 读写

```java
BleManager.getInstance().read(
        bleDevice,
        uuid_service,
        uuid_characteristic_read,
        new BleReadCallback() {
            @Override
            public void onReadSuccess(byte[] data) {
                // 读特征值数据成功
            }

            @Override
            public void onReadFailure(BleException exception) {
                // 读特征值数据失败
            }
        });
```

```java
BleManager.getInstance().write(
        bleDevice,
        uuid_service,
        uuid_characteristic_write,
        data,
        new BleWriteCallback() {
            @Override
            public void onWriteSuccess(int current, int total, byte[] justWrite) {
                // 发送数据到设备成功（分包发送的情况下，可以通过方法中返回的参数可以查看发送进度）
            }

            @Override
            public void onWriteFailure(BleException exception) {
                // 发送数据到设备失败
            }
        });
```

`write()` 默认启用自动分包。数据长度超过 `getSplitWriteNum()` 时，FastBle 交给 `SplitWriter` 按设定的大小分包，默认每包 20 字节。可以用 `setSplitWriteNum(int)` 修改全局分包大小，参数应与该连接协商的 MTU 及外设协议匹配。`onWriteSuccess(current, total, justWrite)` 可用于显示分包进度。

如需让本次写入跳过自动分包，可以调用带 `split` 参数的重载。应用需按实际协商的 MTU 和外设协议控制写入长度。

```java
BleManager.getInstance().write(
        bleDevice, uuid_service, uuid_characteristic_write, data, false, writeCallback);
```

#### 设置最大传输单元MTU

连接成功后可调用 `setMtu()`。当前 FastBle 接受 23 至 512 的请求值。用 `onMtuChanged(int mtu)` 返回的实际 MTU 来计算后续写入长度，并按需要另行配置分包大小。

```java
BleManager.getInstance().setMtu(bleDevice, mtu, new BleMtuChangedCallback() {
    @Override
    public void onSetMTUFailure(BleException exception) {
        // 设置MTU失败
    }

    @Override
    public void onMtuChanged(int mtu) {
        // 设置MTU成功，并获得当前设备传输支持的MTU值
    }
});
```

#### 获取设备的实时信号强度Rssi

```java
BleManager.getInstance().readRssi(
        bleDevice,
        new BleRssiCallback() {

            @Override
            public void onRssiFailure(BleException exception) {
                // 读取设备的信号强度失败
            }

            @Override
            public void onRssiSuccess(int rssi) {
                // 读取设备的信号强度成功
            }
        });
```

BLE 操作通常是异步的。用回调串联有依赖的操作，例如在 `onConnectSuccess()` 后订阅，在 `onNotifySuccess()` 后发送依赖该订阅的指令。外设协议要求额外等待时，再按该设备的约定添加延时。连接断开时，可在 `onDisConnected()` 中更新界面、清理待处理操作，并按业务需要决定是否重连。

## 2. BLE开发实践方面的理解

### 2.1 蓝牙简介

Bluetooth Classic（BR/EDR）和 Bluetooth Low Energy（BLE 或 LE）是不同的蓝牙无线传输技术。BLE 适用于需要控制功耗的场景，例如传感器数据上报和设备控制。实际通信距离受 PHY、发射功率、天线和环境影响。连接间隔、数据包大小和协议开销都会影响应用吞吐量。[Bluetooth LE Primer](https://www.bluetooth.com/bluetooth-le-primer/)

### 2.2 蓝牙技术的版本演进

- Bluetooth 4.0 引入 BLE，Bluetooth 4.2 增加 LE 数据包长度扩展和 LE Secure Connections。
- Bluetooth 5.0 增加 LE 2M PHY、LE Coded PHY 和扩展广播。LE 2M 的标称速率为 2 Mbit/s。LE Coded 通过编码提高接收灵敏度，并以较低的有效速率换取更大的覆盖潜力。
- Bluetooth 5.2 增加 Enhanced ATT（EATT）和 LE 等时信道。开发时应根据应用所需的具体功能检查系统 API、控制器及对端的支持情况。[Bluetooth Core 变更历史](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core_v6.3/out/en/architecture%2C-change-history%2C-and-conventions/core-specification-change-history.html)

### 2.3 Android上BLE功能的逐步演进

- Android 4.3（API 18）加入中心设备相关 BLE API，应用可以扫描、建立连接并访问对端 GATT 服务。[Android 4.3 平台说明](https://developer.android.com/about/versions/jelly-bean)
- Android 5.0（API 21）提供 `BluetoothLeScanner`、`ScanRecord` 和 `BluetoothLeAdvertiser`。两台 Android 设备可以分别作为中心设备和外设通信。外设端设备要支持 LE 广播，应用还要提供可连接广播及相应的 GATT 服务。[Android 广播 API](https://developer.android.com/reference/android/bluetooth/le/BluetoothLeAdvertiser) · [Android BLE 概览](https://developer.android.com/develop/connectivity/bluetooth/ble/ble-overview)
- Android 8.0（API 26）提供扩展广播相关 API，实际使用取决于设备能力。Android 的扫描设置默认只返回传统广播，当前 FastBle 沿用该默认设置。[Android 扫描设置](https://developer.android.com/reference/android/bluetooth/le/ScanSettings.Builder#setLegacy(boolean)) · [FastBle 扫描实现](../FastBleLib/src/main/java/com/clj/fastble/scan/BleScanner.java)

### 2.4 蓝牙的广播和扫描

GAP（Generic Access Profile）定义设备发现、广播和连接等过程。广播可以承载设备名、服务 UUID、Service Data 和厂商自定义数据，具体包含哪些字段取决于广播方式和业务协议。[Bluetooth LE Primer](https://www.bluetooth.com/bluetooth-le-primer/)

传统广播的 AdvData 最多 31 字节。支持扫描请求的传统广播可向主动扫描方返回额外的 Scan Response Data，最多也是 31 字节。被动扫描只监听广播。扩展广播支持更大的数据量，实际能力取决于广播配置及相关设备。[Bluetooth LE Primer](https://www.bluetooth.com/bluetooth-le-primer/)

Android 的 `ScanResult.getScanRecord()` 返回由实际收到的广播和扫描回复组成的记录，也可能返回 `null`。`ScanRecord.getBytes()` 返回原始字节，长度随实际数据变化。读取设备名、服务 UUID 或厂商数据时，可以使用 `ScanRecord` 的解析方法。FastBle 将原始字节存入 `BleDevice`，可通过 `getScanRecord()` 访问。[ScanResult](https://developer.android.com/reference/android/bluetooth/le/ScanResult#getScanRecord()) · [ScanRecord](https://developer.android.com/reference/android/bluetooth/le/ScanRecord) · [FastBle 扫描实现](../FastBleLib/src/main/java/com/clj/fastble/scan/BleScanner.java)

#### 完全基于广播的方式

Broadcaster 可以通过非连接广播向多个 Observer 发布数据，例如 Beacon 周期性发送标识。广播没有接收方确认。对持续发送的传统广播，在扫描设置相同的条件下，增大发送间隔通常有利于降低广播方功耗，也可能延长发现时间。[Bluetooth LE Primer](https://www.bluetooth.com/bluetooth-le-primer/)

Android 扫描权限取决于系统版本和应用用途。Android 12 及以上，应用在从不利用扫描结果推导物理位置的前提下，可以为 `BLUETOOTH_SCAN` 声明 `neverForLocation`，但系统可能因此过滤部分 BLE Beacon。当前 FastBle 项目的权限配置见第 1.1 节。[Android 蓝牙权限](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions)

#### 基于GATT连接的方式

中心设备（Central）发现可连接广播后发起连接，外设（Peripheral）接受连接。规范允许支持相应状态组合的外设同时维持与多个中心设备的连接，也允许设备在连接期间继续广播。实际连接数和广播行为由控制器、系统及外设固件决定。[Bluetooth LE 链路层规范](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core_v6.3/out/en/low-energy-controller/link-layer-specification.html)

Central 和 Peripheral 描述连接角色，GATT Client 和 Server 描述属性访问角色。手机作为 Central 和 GATT Client、传感器作为 Peripheral 和 GATT Server 是常见组合。同一设备也可以同时承担 GATT Client 和 Server。Client 可以发起读写，Server 可以通过 Notify 或 Indicate 主动上报已订阅的特征值。[GATT 规范](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core_v7.0/out/en/host/genericattribute-profile-gatt--specification.html)

### 2.5 BLE通信基础

#### ATT

ATT（Attribute Protocol）定义客户端和服务端之间对属性的访问方式。每个属性有一个 16 位 Handle、用 UUID 表示的属性类型、属性值和访问权限。Handle 用来定位服务端属性表的具体条目，UUID 表示属性类型。访问有时还要求链路加密或认证。[ATT 规范](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-62/out/en/host/attribute-protocol--att-.html)

#### GATT

GATT（Generic Attribute Profile）在 ATT 之上定义服务、特征和描述符的组织方式，以及发现、读写、通知和指示等过程。订阅支持 Notify 或 Indicate 的特征时，客户端通过 Client Characteristic Configuration Descriptor（CCCD，UUID `0x2902`）配置服务端上报方式。Notify 无需 ATT 确认，Indicate 要求对端协议栈确认。[GATT 规范](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core_v7.0/out/en/host/genericattribute-profile-gatt--specification.html)

#### GATT 层级

GATT 服务端把属性组织为服务、特征和描述符。应用 Profile 定义特定场景中的角色、服务及交互规则。[GATT 规范](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core_v7.0/out/en/host/genericattribute-profile-gatt--specification.html)

- **Service** 将相关数据与功能组织在一起，可以包含特征或引用其他服务。
- **Characteristic** 包括特征声明、特征值和零个或多个描述符。声明中的 Properties 表示特征支持的操作，例如 Read、Write、Notify 或 Indicate。
- **Descriptor** 提供格式、说明或配置等补充信息，例如 CCCD。[GATT 规范](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core_v7.0/out/en/host/genericattribute-profile-gatt--specification.html)

例如 Heart Rate Service 使用 `0x180D`。Heart Rate Measurement 是必需特征，Body Sensor Location 是可选特征，支持 Energy Expended 时必须实现 Heart Rate Control Point。[Bluetooth SIG Assigned Numbers](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Assigned_Numbers/out/en/index-en.html) · [Heart Rate Service 规范](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/HRS_v1.0/out/en/index-en.html)

#### UUID

服务、特征和描述符用 UUID 表示类型。同类型的多个实例可以具有相同 UUID，ATT Handle 则定位单个属性条目。FastBle 接收完整的 128 位 UUID 字符串。[ATT 规范](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-62/out/en/host/attribute-protocol--att-.html)

Bluetooth SIG 分配的 16 位和 32 位短 UUID 是 Bluetooth Base UUID 范围内的别名。16 位 `0x180D` 展开为 `0000180d-0000-1000-8000-00805f9b34fb`。自定义服务或特征可以生成自己的 128 位 UUID，避开 Bluetooth SIG 分配的范围。[Bluetooth Base UUID](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Core-61/out/en/host/service-discovery-protocol--sdp--specification.html) · [Bluetooth SIG Assigned Numbers](https://www.bluetooth.com/wp-content/uploads/Files/Specification/HTML/Assigned_Numbers/out/en/index-en.html)

## 3. FastBle源码解析

### 3.1 从 BleManager 发起连接

应用通过 `BleManager.connect()` 发起连接。入口检查回调、蓝牙状态和设备，再由 `MultipleBluetoothController.buildConnectingBle()` 构建本次请求使用的 `BleBluetooth`。下面摘自 [BleManager.java](../FastBleLib/src/main/java/com/clj/fastble/BleManager.java)。

```java
public BluetoothGatt connect(BleDevice bleDevice, BleGattCallback bleGattCallback) {
    if (bleGattCallback == null) {
        throw new IllegalArgumentException("BleGattCallback can not be Null!");
    }

    if (!isBlueEnable()) {
        BleLog.e("Bluetooth not enable!");
        bleGattCallback.onConnectFail(bleDevice, new OtherException("Bluetooth not enable!"));
        return null;
    }

    if (Looper.myLooper() == null || Looper.myLooper() != Looper.getMainLooper()) {
        BleLog.w("Be careful: currentThread is not MainThread!");
    }

    if (bleDevice == null || bleDevice.getDevice() == null) {
        bleGattCallback.onConnectFail(bleDevice, new OtherException("Not Found Device Exception Occurred!"));
    } else {
        BleBluetooth bleBluetooth = multipleBluetoothController.buildConnectingBle(bleDevice);
        boolean autoConnect = bleScanRuleConfig.isAutoConnect();
        return bleBluetooth.connect(bleDevice, autoConnect, bleGattCallback);
    }

    return null;
}
```

连接请求对应的 `BleBluetooth` 按 `BleDevice.getKey()` 在临时表中登记。控制器另外维护已连接设备的 LRU 缓存，`BleManager` 从该缓存取得连接以执行读写等操作。下面摘自 [MultipleBluetoothController.java](../FastBleLib/src/main/java/com/clj/fastble/bluetooth/MultipleBluetoothController.java)。

```java
public synchronized BleBluetooth buildConnectingBle(BleDevice bleDevice) {
    BleBluetooth bleBluetooth = new BleBluetooth(bleDevice);
    if (!bleTempHashMap.containsKey(bleBluetooth.getDeviceKey())) {
        bleTempHashMap.put(bleBluetooth.getDeviceKey(), bleBluetooth);
    }
    return bleBluetooth;
}
```

### 3.2 GATT 回调和连接状态

`BleBluetooth.connect()` 将状态置为 `CONNECT_CONNECTING`，然后调用系统的 `connectGatt()`。取得 GATT 对象后触发 `onStartConnect()`，并向主线程 `MainHandler` 投递延时的 `MSG_CONNECT_OVER_TIME`。若 `connectGatt()` 立即返回 `null`，则直接清理并回调连接失败。

系统回调 `onConnectionStateChange()` 会取消连接超时消息。系统报告连接建立时，它延迟 500 毫秒投递 `MSG_DISCOVER_SERVICES`，由 `MainHandler` 调用 `discoverServices()`。断开时按当前连接状态投递连接失败或已连接后断开的消息。下面摘自 [BleBluetooth.java](../FastBleLib/src/main/java/com/clj/fastble/bluetooth/BleBluetooth.java)。

```java
@Override
public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
    super.onConnectionStateChange(gatt, status, newState);
    BleLog.i("BluetoothGattCallback：onConnectionStateChange "
            + '\n' + "status: " + status
            + '\n' + "newState: " + newState
            + '\n' + "currentThread: " + Thread.currentThread().getId());

    bluetoothGatt = gatt;

    mainHandler.removeMessages(BleMsg.MSG_CONNECT_OVER_TIME);

    if (newState == BluetoothProfile.STATE_CONNECTED) {
        // 延时 500ms 再发现服务：部分设备在刚连接成功时立即 discoverServices 容易失败
        Message message = mainHandler.obtainMessage();
        message.what = BleMsg.MSG_DISCOVER_SERVICES;
        mainHandler.sendMessageDelayed(message, 500);

    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
        // 根据断开前所处的状态，区分是"连接阶段失败"还是"已连接后断开"
        if (lastState == LastState.CONNECT_CONNECTING) {
            Message message = mainHandler.obtainMessage();
            message.what = BleMsg.MSG_CONNECT_FAIL;
            message.obj = new BleConnectStateParameter(status);
            mainHandler.sendMessage(message);

        } else if (lastState == LastState.CONNECT_CONNECTED) {
            Message message = mainHandler.obtainMessage();
            message.what = BleMsg.MSG_DISCONNECTED;
            BleConnectStateParameter para = new BleConnectStateParameter(status);
            para.setActive(isActiveDisconnect);
            message.obj = para;
            mainHandler.sendMessage(message);
        }
    }
}

@Override
public void onServicesDiscovered(BluetoothGatt gatt, int status) {
    super.onServicesDiscovered(gatt, status);
    BleLog.i("BluetoothGattCallback：onServicesDiscovered "
            + '\n' + "status: " + status
            + '\n' + "currentThread: " + Thread.currentThread().getId());

    bluetoothGatt = gatt;

    if (status == BluetoothGatt.GATT_SUCCESS) {
        Message message = mainHandler.obtainMessage();
        message.what = BleMsg.MSG_DISCOVER_SUCCESS;
        message.obj = new BleConnectStateParameter(status);
        mainHandler.sendMessage(message);

    } else {
        Message message = mainHandler.obtainMessage();
        message.what = BleMsg.MSG_DISCOVER_FAIL;
        mainHandler.sendMessage(message);
    }
}
```

服务发现成功后，`MainHandler` 将状态改为 `CONNECT_CONNECTED`，从临时表移除该连接、加入已连接缓存，再触发 `onConnectSuccess()`。

```java
case BleMsg.MSG_DISCOVER_SUCCESS: {
    // 服务发现成功才算真正建立完整连接：转入已连接缓存，回调 onConnectSuccess
    lastState = LastState.CONNECT_CONNECTED;
    isActiveDisconnect = false;
    BleManager.getInstance().getMultipleBluetoothController().removeConnectingBle(BleBluetooth.this);
    BleManager.getInstance().getMultipleBluetoothController().addBleBluetooth(BleBluetooth.this);

    BleConnectStateParameter para = (BleConnectStateParameter) msg.obj;
    int status = para.getStatus();
    if (bleGattCallback != null)
        bleGattCallback.onConnectSuccess(bleDevice, bluetoothGatt, status);
}
break;
```

- 连接阶段收到断开事件时，`MSG_CONNECT_FAIL` 先清理 GATT，再按 `setReConnectCount()` 的次数和间隔安排重试。次数耗尽后回调 `onConnectFail()`。
- 连接超时或发现服务失败分别走 `MSG_CONNECT_OVER_TIME`、`MSG_DISCOVER_FAIL`，清理临时记录后回调 `onConnectFail()`。
- 已连接后断开由 `MSG_DISCONNECTED` 处理。它从已连接缓存移除设备并清理 GATT 和操作回调，再调用 `onDisConnected()`。`isActiveDisConnected` 来自断开事件中记录的主动断开标记。

### 3.3 特征值回调的登记、路由与超时

每个 `BleBluetooth` 按特征 UUID 保存当前连接的 notify、indicate、read 和 write 回调，RSSI 和 MTU 分别保存各自的回调。以写入为例，`BleConnector` 把 UUID 和自己的主线程 Handler 写入回调对象，将回调登记到 `BleBluetooth`，再用 `MSG_CHA_WRITE_START` 安排超时。下面摘自 [BleConnector.java](../FastBleLib/src/main/java/com/clj/fastble/bluetooth/BleConnector.java)。

```java
private void handleCharacteristicWriteCallback(BleWriteCallback bleWriteCallback,
                                               String uuid_write) {
    if (bleWriteCallback != null) {
        writeMsgInit();
        bleWriteCallback.setKey(uuid_write);
        bleWriteCallback.setHandler(mHandler);
        mBleBluetooth.addWriteCallback(uuid_write, bleWriteCallback);
        mHandler.sendMessageDelayed(
                mHandler.obtainMessage(BleMsg.MSG_CHA_WRITE_START, bleWriteCallback),
                BleManager.getInstance().getOperateTimeout());
    }
}
```

系统回调 `onCharacteristicWrite()` 按特征 UUID 找到写入回调，把 GATT 状态和值打包成 `MSG_CHA_WRITE_RESULT` 投递给该回调的 Handler。下面摘自 [BleBluetooth.java](../FastBleLib/src/main/java/com/clj/fastble/bluetooth/BleBluetooth.java)。

```java
@Override
public void onCharacteristicWrite(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic, int status) {
    super.onCharacteristicWrite(gatt, characteristic, status);

    for (Map.Entry<String, BleWriteCallback> entry : bleWriteCallbackHashMap.entrySet()) {
        BleWriteCallback bleWriteCallback = entry.getValue();
        if (characteristic.getUuid().toString().equalsIgnoreCase(bleWriteCallback.getKey())) {
            Handler handler = bleWriteCallback.getHandler();
            if (handler != null) {
                Message message = handler.obtainMessage();
                message.what = BleMsg.MSG_CHA_WRITE_RESULT;
                message.obj = bleWriteCallback;
                Bundle bundle = new Bundle();
                bundle.putInt(BleMsg.KEY_WRITE_BUNDLE_STATUS, status);
                bundle.putByteArray(BleMsg.KEY_WRITE_BUNDLE_VALUE, characteristic.getValue());
                message.setData(bundle);
                handler.sendMessage(message);
            }
        }
    }
}
```

`BleConnector` 收到 `MSG_CHA_WRITE_RESULT` 后取消超时消息，并根据 GATT 状态回调成功或 `GattException`。若超时消息先执行，则回调 `TimeoutException`。分包时，`SplitWriter` 逐包调用写入接口，并负责汇报整体进度。[SplitWriter.java](../FastBleLib/src/main/java/com/clj/fastble/bluetooth/SplitWriter.java)

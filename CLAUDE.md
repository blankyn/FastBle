# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

FastBle is an Android BLE (Bluetooth Low Energy) fast-development framework. The repo is a standard two-module Android Gradle project:

- `FastBleLib/` — the library module (`com.clj.fastble`), publishable as an AAR. No external dependencies.
- `app/` — a demo application (`com.clj.blesample`) that consumes `FastBleLib` via `implementation project(':FastBleLib')`.

## Build commands

```bash
./gradlew assembleDebug      # build debug APK
./gradlew assembleRelease    # build release APK
./gradlew assemble           # build everything
./gradlew clean              # clean build outputs

# Build the library AAR (output: FastBleLib/build/aarFloder/FastBLE-{version}.aar)
./gradlew :FastBleLib:makeAAR
```

There are no unit/instrumented tests configured beyond the default JUnit/AndroidX test dependencies in `app/build.gradle`.

## Version and SDK config

All SDK versions and the library version number are centralized in `config.gradle` at the repo root (`versionControl.versionCode`/`versonName`, `android.minSdk`/`targetSdk`/`compileSdk`). Both modules pull these values via `rootProject.ext`. When bumping the library version, update `config.gradle` only — it propagates everywhere, including the AAR output filename.

Requires JDK 17 (`sourceCompatibility`/`targetCompatibility` = `VERSION_17` in both modules). minSdk 21, compileSdk/targetSdk 35.

Repositories are declared once in `settings.gradle` (`dependencyResolutionManagement`, `FAIL_ON_PROJECT_REPOS`) — do not add `repositories {}` blocks to individual module build files.

`android.nonTransitiveRClass=true` is set in `gradle.properties`, so `R` fields in `app` are not compile-time constants — cannot be used in `switch`/`case`; use `if`/`else` instead.

## Core architecture (FastBleLib)

Everything funnels through a small set of singletons/classes in `com.clj.fastble`:

- **`BleManager`** — the public API surface and single entry point (`BleManager.getInstance()`). Holds global config (scan rules, timeouts, retry count/interval, MTU, split-write size) and dispatches every public operation (`scan`, `connect`, `notify`, `indicate`, `read`, `write`, `readRssi`, `setMtu`, `disconnect*`) by looking up the right `BleBluetooth` and delegating to it.
- **`bluetooth.MultipleBluetoothController`** — owns two maps: `bleTempHashMap` (in-flight connections, keyed while `BleBluetooth.connect()` is pending) and `bleLruHashMap` (an LRU cache of confirmed connections, bounded by `BleManager.maxConnectCount`, default 7). Devices are keyed by `name + mac` (see `BleDevice.getKey()`). This is what makes multi-device connections possible.
- **`bluetooth.BleBluetooth`** — wraps one `BluetoothGatt` connection and its full lifecycle state machine (`LastState`: CONNECT_IDLE/CONNECTING/CONNECTED/FAILURE/DISCONNECT). Contains the single `BluetoothGattCallback` (`coreGattCallback`) registered with the OS, an internal `MainHandler` that sequences connect → discover services → connected/failed via `BleMsg` message codes, and auto-reconnect logic driven by `BleManager.reConnectCount`/`reConnectInterval`. Also holds per-characteristic-UUID callback maps (`ConcurrentHashMap<String, BleXxxCallback>`) for notify/indicate/read/write, since a single GATT connection can have many characteristics in flight simultaneously.
- **`bluetooth.BleConnector`** — the per-operation worker created via `bleBluetooth.newBleConnector()`. Resolves a `BluetoothGattService`/`BluetoothGattCharacteristic` from UUID strings (`withUUIDString`), issues the actual GATT call (write/read/notify descriptor writes/RSSI/MTU), and has its own `Handler` that times out a pending operation after `BleManager.operateTimeout` if the GATT callback never fires. This timeout-then-callback pattern (`handleXxxCallback` schedules a `MSG_..._START` timeout message, the real GATT callback in `BleBluetooth` cancels it via `xxxMsgInit()`) is repeated for every operation type (notify/indicate/write/read/rssi/mtu) — when adding a new GATT operation, follow the same pattern rather than inventing a new one.
- **`bluetooth.SplitWriter`** — chunks writes larger than `BleManager.splitWriteNum` (default 20 bytes) into sequential packets, used automatically by `BleManager.write(...)` unless `split=false` is passed.
- **`scan.BleScanner`** — singleton wrapping `BluetoothLeScanner`/`ScanCallback`. Coordinates through `scan.BleScanPresenter`/`callback.BleScanPresenterImp` to dispatch to either a plain `BleScanCallback` or a `BleScanAndConnectCallback` (which auto-connects to the first match after scan finishes). `scan.BleScanRuleConfig` (built via its `Builder`) carries the filter rules (service UUIDs, name/MAC filters, fuzzy matching, auto-connect, timeout) and is installed globally via `BleManager.initScanRule()`.
- **`data.BleDevice`** — immutable wrapper around `BluetoothDevice` + scan metadata (RSSI, scan record bytes, timestamp). `getKey()` (name+mac) is the identity used throughout the connection maps.
- **`data.BleMsg`** — the full catalog of internal `Handler` message codes (`MSG_CONNECT_*`, `MSG_DISCOVER_*`, `MSG_CHA_*`, `MSG_READ_RSSI_*`, `MSG_SET_MTU_*`) and `Bundle` key constants shared between `BleBluetooth` and `BleConnector`. Treat this as the vocabulary connecting the two classes' handlers.
- **`callback/`** — one callback interface per operation (`BleGattCallback`, `BleNotifyCallback`, `BleWriteCallback`, etc.), all extending `BleBaseCallback` which carries a `Handler` and a characteristic-UUID `key` used for routing in the `ConcurrentHashMap`s above.
- **`exception/`** — `BleException` subclasses (`ConnectException`, `GattException`, `TimeoutException`, `OtherException`) surfaced through failure callbacks; `GattException`/`ConnectException` carry the raw GATT status code.

### Threading model

GATT callbacks from the OS arrive on a binder thread; `BleBluetooth` re-dispatches everything through its own main-thread `Handler` (`MainHandler`) before touching state or invoking user callbacks, and `BleConnector` does the same for the operation-specific timeout/result handling. When touching this code, preserve the "hop to the Handler, then mutate state" pattern — don't call back into user code or mutate shared maps directly from `coreGattCallback`.

### Public API entry point

Consumers only ever touch `BleManager.getInstance()` (initialized once via `BleManager.getInstance().init(application)`), `BleScanRuleConfig`, `BleDevice`, and the `callback/` interfaces — everything under `bluetooth/` and `scan/` (aside from `BleScanRuleConfig`) is internal plumbing not meant to be constructed directly by library consumers.

## Permissions

FastBleLib declares all Bluetooth/location permissions in its own manifest; consuming apps don't redeclare them, but must request the runtime permissions (`BLUETOOTH_SCAN`/`BLUETOOTH_CONNECT` on Android 12+, `ACCESS_FINE_LOCATION` on all versions) before scanning — see the README for the exact check.

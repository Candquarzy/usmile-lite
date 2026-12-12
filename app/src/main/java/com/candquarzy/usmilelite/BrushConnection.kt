package com.candquarzy.usmilelite

import android.Manifest.permission.*
import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

val permissions = if (Build.VERSION.SDK_INT >= 31) {
    arrayOf(BLUETOOTH_SCAN, BLUETOOTH_CONNECT)
} else arrayOf(ACCESS_FINE_LOCATION)

// All state transitions, including callbacks from the Bluetooth stack, run on main.
@SuppressLint("MissingPermission")
class BrushConnection(private val app: Application) : AndroidViewModel(app) {
    private val adapter get() = app.getSystemService(BluetoothManager::class.java)?.adapter
    private val main = Handler(Looper.getMainLooper())
    private val mutable = MutableStateFlow(Screen())
    val screen = mutable.asStateFlow()
    private var current by mutable::value
    private var scanCallback: ScanCallback? = null
    private var scanner: BluetoothLeScanner? = null
    private var gatt: BluetoothGatt? = null
    private var link: P20Link? = null
    private val pending = ArrayDeque<BluetoothGattCharacteristic>()
    private var timeout: Runnable? = null

    private fun deadline(seconds: Long, action: () -> Unit) {
        cancelDeadline()
        timeout = Runnable(action).also { main.postDelayed(it, seconds * 1000) }
    }

    private fun cancelDeadline() {
        timeout?.let { main.removeCallbacks(it) }
        timeout = null
    }

    fun permitted() = permissions.all { app.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    private fun guarded(block: () -> Unit) {
        try {
            if (permitted()) block() else reset("请在应用设置中允许蓝牙扫描和连接。")
        } catch (_: SecurityException) {
            reset("蓝牙权限已失效，请重新授权。")
        } catch (_: IllegalStateException) {
            reset("蓝牙暂不可用，请确认蓝牙已开启。")
        }
    }

    fun scan() {
        reset()
        guarded {
            val radio = adapter ?: return@guarded reset("本机不支持蓝牙。")
            val le = radio.bluetoothLeScanner ?: return@guarded reset("请开启手机蓝牙后重试。")
            if (Build.VERSION.SDK_INT in 28..30 &&
                app.getSystemService(LocationManager::class.java)?.isLocationEnabled == false
            ) return@guarded reset("此版本 Android 需要开启定位服务才能扫描蓝牙。")
            // A connected brush may stop advertising. Use the platform list, then
            // let the user select it before opening our own GATT client.
            val connected = app.getSystemService(BluetoothManager::class.java)
                .getConnectedDevices(BluetoothProfile.GATT)
                .map { Nearby(it.name ?: "未命名设备", it.address, null) }
                .filter { it.suggested }
            current = Screen(phase = Phase.Scanning, devices = connected)
            val callback = object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    main.post {
                        if (scanCallback !== this || !result.isConnectable) return@post
                        guarded {
                            val name = result.scanRecord?.deviceName ?: result.device.name ?: "未命名设备"
                            val item = Nearby(name, result.device.address, result.rssi)
                            val index = current.devices.indexOfFirst { it.address == item.address }
                            if (index >= 0 && current.devices[index].signal == null) return@guarded
                            val list = current.devices.toMutableList()
                            if (index < 0) list.add(item) else list[index] = item
                            current = current.copy(devices = list.sortedByDescending { it.suggested })
                        }
                    }
                }

                override fun onScanFailed(errorCode: Int) {
                    main.post {
                        if (scanCallback === this) reset("扫描失败（$errorCode），请稍后再试。")
                    }
                }
            }
            scanner = le
            scanCallback = callback
            le.startScan(null, ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), callback)
            deadline(12) { finishScan() }
        }
    }

    private fun stopScan() {
        val callback = scanCallback ?: return
        scanCallback = null
        runCatching { scanner?.stopScan(callback) }
        scanner = null
        cancelDeadline()
    }

    fun finishScan() {
        stopScan()
        if (current.devices.isEmpty()) reset("未发现设备，请唤醒牙刷并关闭官方 App 后重试。")
        else current = current.copy(phase = Phase.Selection)
    }

    fun connect(item: Nearby) = guarded {
        if (current.devices.none { it.address == item.address }) return@guarded
        stopScan()
        current = Screen(phase = Phase.Connecting, selected = item)
        gatt = adapter?.getRemoteDevice(item.address)
            ?.connectGatt(app, false, callbacks, BluetoothDevice.TRANSPORT_LE)
            ?: return@guarded reset("无法连接，请检查手机蓝牙。")
        deadline(15) { reset("连接超时，请靠近牙刷并断开其他 App。") }
    }

    private fun event(client: BluetoothGatt, block: () -> Unit) {
        main.post { if (client === gatt) guarded(block) }
    }

    private val callbacks = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(client: BluetoothGatt, status: Int, newState: Int) =
            event(client) {
                when {
                    status != BluetoothGatt.GATT_SUCCESS -> reset("连接异常（$status），请重新连接。")
                    newState == BluetoothProfile.STATE_DISCONNECTED -> reset("设备已断开。")
                    newState == BluetoothProfile.STATE_CONNECTED -> {
                        current = current.copy(phase = Phase.Reading)
                        if (!client.discoverServices()) reset("无法获取蓝牙服务。")
                        else deadline(10) { reset("读取服务超时，请重新连接。") }
                    }
                }
            }

        override fun onMtuChanged(client: BluetoothGatt, mtu: Int, status: Int) = event(client) {
            val p20 = link ?: return@event
            if (current.phase != Phase.Reading) return@event
            cancelDeadline()
            if (status != BluetoothGatt.GATT_SUCCESS || mtu < 64) return@event unavailable("蓝牙传输长度不足。")
            p20.subscribe { readDevice() }
        }

        override fun onServicesDiscovered(client: BluetoothGatt, status: Int) = event(client) {
            if (status != BluetoothGatt.GATT_SUCCESS) return@event reset("读取服务失败（$status）。")
            val services = client.services.joinToString("\n") { service ->
                "服务 ${service.uuid.displayId()}" + service.characteristics.joinToString("") {
                    "\n  ${it.uuid.displayId()}  属性 0x${it.properties.toString(16)}"
                }
            }
            pending.clear()
            val fields = standardReads.associate { (service, field) ->
                val ch = client.getService(service)?.getCharacteristic(field)
                field to when {
                    ch == null -> ReadStatus.Missing
                    ch.properties and BluetoothGattCharacteristic.PROPERTY_READ == 0 -> ReadStatus.Unreadable
                    else -> {
                        pending.add(ch)
                        ReadStatus.Pending
                    }
                }
            }
            current = current.copy(services = services, fields = fields)
            readNext(client)
        }

        override fun onDescriptorWrite(client: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) =
            event(client) { link?.subscribed(descriptor, status) }

        override fun onCharacteristicWrite(client: BluetoothGatt, ch: BluetoothGattCharacteristic, status: Int) =
            event(client) { link?.written(ch, status) }

        @Deprecated("Compatibility callback for Android 8–12")
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(client: BluetoothGatt, ch: BluetoothGattCharacteristic) {
            if (Build.VERSION.SDK_INT < 33) {
                val bytes = ch.value?.clone() ?: return
                event(client) { link?.notified(ch, bytes) }
            }
        }

        override fun onCharacteristicChanged(client: BluetoothGatt, ch: BluetoothGattCharacteristic, value: ByteArray) =
            event(client) { link?.notified(ch, value) }

        @Deprecated("Compatibility callback for Android 8–12")
        @Suppress("DEPRECATION")
        override fun onCharacteristicRead(client: BluetoothGatt, ch: BluetoothGattCharacteristic, status: Int) {
            if (Build.VERSION.SDK_INT < 33) onCharacteristicRead(client, ch, ch.value?.clone() ?: byteArrayOf(), status)
        }

        override fun onCharacteristicRead(
            client: BluetoothGatt, ch: BluetoothGattCharacteristic, value: ByteArray, status: Int,
        ) = event(client) {
            if (pending.firstOrNull() !== ch) return@event
            pending.removeFirst()
            if (status == BluetoothGatt.GATT_SUCCESS) current = current.copy(info = current.info.decode(ch.uuid, value))
            readNext(client)
        }
    }

    private fun readNext(client: BluetoothGatt) {
        cancelDeadline()
        while (pending.isNotEmpty()) {
            if (client.readCharacteristic(pending.first())) {
                deadline(6) {
                    pending.clear()
                    completeReads("部分设备信息读取超时。")
                }
                return
            }
            pending.removeFirst()
        }
        completeReads()
    }

    private fun completeReads(note: String? = null) {
        val fields = current.fields.filterNot { (field, _) ->
            when (field) {
                LEVEL -> current.info.battery != null
                FIRMWARE -> current.info.firmware != null
                MODEL -> current.info.model != null
                else -> false
            }
        }.mapValues { (_, status) -> if (status == ReadStatus.Pending) ReadStatus.Failed else status }
        current = current.copy(fields = fields, note = note)
        val client = gatt ?: return
        val p20 = if (note == null) {
            P20Link.find(client, current.selected?.name.orEmpty(), ::unavailable)
        } else null
        if (p20 == null) {
            current = current.copy(phase = Phase.Connected)
            return
        }
        link = p20
        // The device sends a complete 61-byte tuning response in one notification.
        deadline(6) { unavailable("蓝牙协商超时，请重新连接。") }
        if (!client.requestMtu(247)) unavailable("无法协商蓝牙传输长度。")
    }

    private fun unavailable(reason: String) {
        cancelDeadline()
        link?.close()
        link = null
        current = current.copy(phase = Phase.Connected, note = reason, actual = null, syncing = false)
    }

    private fun readDevice(verify: ((BrushSettings) -> Boolean)? = null) {
        link?.exchange(P20Protocol.readSettings) { response ->
            val settings = BrushSettings.parse(response)
            if (settings == null) unavailable("设备设置的格式暂不支持。")
            else link?.exchange(P20Protocol.readStatus) { reply ->
                link?.exchange(BrushCommands.readTravel) { travel ->
                    val basic = settings.copy(
                        left = BrushSettings.parseHand(reply),
                        travel = BrushSettings.parseTravel(travel),
                    )
                    link?.exchange(DeviceTuning.request(settings.mode)) { powers ->
                        publish(basic.copy(tuning = DeviceTuning.parse(settings.mode, powers)), verify)
                    }
                }
            }
        }
    }

    private fun publish(settings: BrushSettings, verify: ((BrushSettings) -> Boolean)?) {
        val note = when {
            verify == null -> null
            verify(settings) -> "设置已同步"
            else -> "牙刷返回的设置与请求不同，已显示实际值。"
        }
        current = current.copy(phase = Phase.Connected, actual = settings, syncing = false, note = note)
    }

    fun refresh() = guarded {
        if (current.actual == null || current.syncing || link == null) return@guarded
        current = current.copy(syncing = true, note = null)
        readDevice()
    }

    private fun applySetting(message: ByteArray, verify: (BrushSettings) -> Boolean) = guarded {
        val active = link ?: return@guarded
        if (current.phase != Phase.Connected || current.actual == null || current.syncing) return@guarded
        current = current.copy(syncing = true, note = null)
        active.exchange(message) { receipt ->
            if (!receipt.contentEquals(message)) unavailable("设备未确认此次设置，请重新连接检查。")
            else readDevice(verify)
        }
    }

    fun setPower(mode: Mode, side: Side, power: DevicePower) {
        val before = current.actual ?: return
        if (before.mode != mode) return
        val expected = Calibration.adjusted(before.tuning ?: return, side, power) ?: return
        applySetting(DeviceTuning.encode(mode, side, power)) {
            it.mode == mode && it.tuning == expected
        }
    }

    fun setTravel(enabled: Boolean) {
        if (current.actual?.travel == !enabled) {
            applySetting(BrushCommands.travel(enabled)) { it.travel == enabled }
        }
    }

    fun setHand(left: Boolean) {
        if (current.actual?.left == !left) applySetting(BrushCommands.hand(left)) { it.left == left }
    }

    fun setDuration(seconds: Int) {
        if (seconds in durations && current.actual?.duration != seconds) {
            applySetting(BrushCommands.duration(seconds)) { it.duration == seconds }
        }
    }

    fun selectMode(mode: Mode) {
        if (current.actual?.mode != mode) {
            applySetting(BrushCommands.mode(mode)) { it.mode == mode }
        }
    }

    fun reset(note: String? = null) {
        stopScan()
        cancelDeadline()
        pending.clear()
        link?.close()
        link = null
        val previous = gatt
        gatt = null
        runCatching { previous?.disconnect() }
        runCatching { previous?.close() }
        current = Screen(note = note)
    }

    override fun onCleared() = reset()
}

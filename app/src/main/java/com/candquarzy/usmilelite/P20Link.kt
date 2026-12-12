package com.candquarzy.usmilelite

import android.annotation.SuppressLint
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.UUID

// A single transaction owns the pipe until both the last Android write callback
// and a valid device notification arrive. Neither callback implies the other.
@SuppressLint("MissingPermission")
internal class P20Link(
    private val gatt: BluetoothGatt,
    private val pipe: BluetoothGattCharacteristic,
    private val fail: (String) -> Unit,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val assembler = P20Protocol.Assembler()
    private var enabled = false
    private var ready: (() -> Unit)? = null
    private var response: ((ByteArray) -> Unit)? = null
    private var command = -1
    private var frames = ArrayDeque<ByteArray>()
    private var writing = false
    private var received: ByteArray? = null
    private var closed = false

    companion object {
        private fun uuid(id: String) = UUID.fromString("0000$id-0000-1000-8000-00805f9b34fb")
        private val notifyConfig = uuid("2902")
        fun find(gatt: BluetoothGatt, name: String, fail: (String) -> Unit): P20Link? {
            if (!P20Protocol.matches(name)) return null
            val ch = gatt.getService(uuid("1828"))?.getCharacteristic(uuid("2aca")) ?: return null
            val needed = BluetoothGattCharacteristic.PROPERTY_NOTIFY or
                BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE
            if (ch.properties and needed != needed || ch.getDescriptor(notifyConfig) == null) return null
            return P20Link(gatt, ch, fail)
        }
    }

    private fun timeout(message: String) {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ stop(message) }, 5000)
    }

    @Suppress("DEPRECATION")
    fun subscribe(onReady: () -> Unit) {
        if (enabled || ready != null || closed) return
        val config = pipe.getDescriptor(notifyConfig)
        ready = onReady
        timeout("未能开启牙刷通知，请重新连接。")
        if (!gatt.setCharacteristicNotification(pipe, true)) return stop("无法接收设备通知。")
        val value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        val started = if (Build.VERSION.SDK_INT >= 33) {
            gatt.writeDescriptor(config, value) == BluetoothStatusCodes.SUCCESS
        } else {
            config.value = value
            gatt.writeDescriptor(config)
        }
        if (!started) stop("无法订阅牙刷通知。")
    }

    fun subscribed(descriptor: BluetoothGattDescriptor, status: Int) {
        if (closed || descriptor.characteristic !== pipe || descriptor.uuid != notifyConfig) return
        val action = ready ?: return
        ready = null
        if (status != BluetoothGatt.GATT_SUCCESS) return stop("牙刷通知订阅失败（$status）。")
        enabled = true
        handler.removeCallbacksAndMessages(null)
        action()
    }

    fun exchange(data: ByteArray, callback: (ByteArray) -> Unit) {
        check(!closed && enabled && response == null)
        assembler.clear()
        frames = ArrayDeque(P20Protocol.packets(data))
        command = data[1].toInt()
        response = callback
        timeout("牙刷未返回有效响应，设置结果未知，请重新连接。")
        send()
    }

    @Suppress("DEPRECATION")
    private fun send() {
        if (closed) return
        val frame = frames.removeFirst()
        writing = true
        val type = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        try {
            val started = if (Build.VERSION.SDK_INT >= 33) {
                gatt.writeCharacteristic(pipe, frame, type) == BluetoothStatusCodes.SUCCESS
            } else {
                pipe.writeType = type
                pipe.value = frame
                gatt.writeCharacteristic(pipe)
            }
            if (!started) stop("蓝牙忙，未确认设置，请重新连接。")
        } catch (_: SecurityException) {
            stop("蓝牙权限已失效。")
        } catch (_: IllegalStateException) {
            stop("连接已失效，请重新连接。")
        }
    }

    fun written(ch: BluetoothGattCharacteristic, status: Int) {
        if (closed || ch !== pipe || !writing) return
        writing = false
        if (status != BluetoothGatt.GATT_SUCCESS) return stop("蓝牙传输失败（$status）。")
        if (frames.isNotEmpty()) handler.postDelayed({ send() }, 100)
        else deliver()
    }

    fun notified(ch: BluetoothGattCharacteristic, data: ByteArray) {
        if (closed || ch !== pipe || response == null || frames.isNotEmpty()) return
        val reply = assembler.accept(data) ?: return
        if (reply[1].toInt() != command) return
        received = reply
        deliver()
    }

    private fun deliver() {
        if (writing) return
        val reply = received ?: return
        val callback = response ?: return
        received = null
        response = null
        handler.removeCallbacksAndMessages(null)
        callback(reply)
    }

    private fun stop(reason: String) {
        close()
        fail(reason)
    }

    fun close() {
        closed = true
        handler.removeCallbacksAndMessages(null)
        ready = null
        response = null
        frames.clear()
        assembler.clear()
    }
}

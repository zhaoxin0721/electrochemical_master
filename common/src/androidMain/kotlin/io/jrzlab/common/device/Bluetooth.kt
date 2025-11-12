package io.jrzlab.common.device

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothDevice
import android.os.ParcelUuid
import io.jrzlab.common.device.impl.Connector
import io.jrzlab.common.device.impl.OnConnectionStatus
import io.jrzlab.common.device.impl.OnNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

val SERVICE_UUID = ParcelUuid.fromString("0000faca-0000-1000-8000-00805f9b34fb")
val CHARACTERISTIC_UUID_FAC1 = ParcelUuid.fromString("0000fac1-0000-1000-8000-00805f9b34fb")
val CHARACTERISTIC_UUID_FAC2 = ParcelUuid.fromString("0000fac2-0000-1000-8000-00805f9b34fb")
val CHARACTERISTIC_UUID_FAC3 = ParcelUuid.fromString("0000fac3-0000-1000-8000-00805f9b34fb")
private const val TIMEOUT = 3000 // ms

/**
 * Bluetooth Low Energy Connection/Services.
 *
 * Service: FACA, Characteristics: FAC1, FAC2, FAC3
 */
actual class Bluetooth actual constructor(peripheral: Any?) {
    val device = peripheral as BluetoothDevice?
    actual val name: String
        @SuppressLint("MissingPermission")
        get() = if (device != null && device.name != null && device.name.isNotEmpty()) device.name else "Unknown"
    actual val mac: String
        get() = if (device != null) device.address else "00:00:00:00:00:00"

    lateinit var connector: Connector

    fun setContext(context: Application) {
        connector = Connector(context)
    }

    private var scope = CoroutineScope(Dispatchers.IO)
    private var RequestId = 0x00
    private val requests = HashMap<Int, (ByteArray) -> Unit>()
    private fun postConnection() {
        // scheduler: FAC2 reading.
        if (scope.isActive) {
            scope.cancel()
            scope = CoroutineScope(Dispatchers.IO) // new scope
        }
        scope.launch {
            connector.requestMtu(500)
            connector.notify(
                service = SERVICE_UUID,
                character = CHARACTERISTIC_UUID_FAC2,
                onNotify = object : OnNotification {
                    override fun invoke(data: ByteArray) {
                        // parse data
                        var requestId = (data[0].toInt() shl 8) or (data[1].toInt())
                        val func = requests[requestId] ?: return
                        val resp = ByteArray(data.size - 2)
                        System.arraycopy(data, 2, resp, 0, resp.size)
                        func(resp)
                    }
                })
        }
    }

    actual suspend fun connect(): Boolean {
        return suspendCoroutine {
            var resumed = false
            val success = connector.connect(mac, object : OnConnectionStatus {
                override fun invoke(status: OnConnectionStatus.Status) {
                    if (status == OnConnectionStatus.Status.connected) {
                        if (resumed) return
                        postConnection()
                        it.resume(true)
                        resumed = true
                    }
                }
            })
            if (!success) {
                if (resumed) return@suspendCoroutine
                it.resume(false)
                resumed = true
            }
        }
    }

    actual fun disconnect(): Boolean {
        if (device == null) return false
        connector.disconnect()
        return true
    }

    actual fun isConnected(): Boolean {
        return connector.isConnected()
    }

    actual suspend fun request(payload: Request): Response {
        if (device == null) return Response(false, 0, null)
        // copy data
        val requestId = genRequestId()
        val data = ByteArray(payload.data.size + 2)
        System.arraycopy(payload.data, 0, data, 2, payload.data.size)
        data[0] = (requestId shr 8 and 0xFF).toByte()
        data[1] = (requestId and 0xFF).toByte()
        val success = connector.write(SERVICE_UUID, CHARACTERISTIC_UUID_FAC1, data, true)
//        val success = connector.write(SERVICE_UUID, CHARACTERISTIC_UUID_FAC1, data, false)
        if (!success) return Response(false, 0, null)
        // waiting loop...
        var resp: ByteArray? = null
        requests[requestId] = {
            resp = it
        }
        var timeout = TIMEOUT // 3 seconds
        while (resp == null) {
            timeout--
            if (timeout <= 0) break
            delay(1)
        }
        requests.remove(requestId)
        return Response(timeout > 0, 0, resp)
    }

    private fun genRequestId(): Int {
        RequestId++
        if (RequestId > 60000) {
            RequestId %= 60000
        }
        return RequestId
    }


    actual fun setDataStreamCallback(callback: (data: ByteArray) -> Unit) {
        if (device == null) return
        var scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            connector.notify(
                SERVICE_UUID,
                CHARACTERISTIC_UUID_FAC3,
                onNotify = object : OnNotification {
                    override fun invoke(data: ByteArray) {
                        callback(data)
                    }
                })
        }
    }

}
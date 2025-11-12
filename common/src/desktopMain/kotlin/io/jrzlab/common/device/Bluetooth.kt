package io.jrzlab.common.device

import io.javablex.BlexPeripheral
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

val SERVICE_UUID = BlexPeripheral.BlexUUID("0000faca-0000-1000-8000-00805f9b34fb")
val CHARACTERISTIC_UUID_FAC1 = BlexPeripheral.BlexUUID("0000fac1-0000-1000-8000-00805f9b34fb")
val CHARACTERISTIC_UUID_FAC2 = BlexPeripheral.BlexUUID("0000fac2-0000-1000-8000-00805f9b34fb")
val CHARACTERISTIC_UUID_FAC3 = BlexPeripheral.BlexUUID("0000fac3-0000-1000-8000-00805f9b34fb")
private const val TIMEOUT = 3000 // ms

/**
 * Bluetooth Low Energy Connection/Services.
 *
 * Service: FACA, Characteristics: FAC1, FAC2, FAC3
 */
actual class Bluetooth actual constructor(peripheral: Any?) {
    val device = peripheral as BlexPeripheral?
    actual val name: String
        get() = if (device != null && device.identifier != null && device.identifier.isNotEmpty())
            device.identifier
        else "Unknown"

    actual val mac: String
        get() = if (device != null) device.address else "00:00:00:00:00:00"

    private var scope = CoroutineScope(Dispatchers.IO)
    private var RequestId = 0x00
    private val requests = HashMap<Int, (ByteArray) -> Unit>()

    actual suspend fun connect(): Boolean {
        if (device == null) return false
        val success = device.connect()
        if (success) {
            // scheduler: FAC2 reading.
            if (scope.isActive) {
                scope.cancel()
                scope = CoroutineScope(Dispatchers.IO) // new scope
            }
            scope.launch {
                device.indicate(SERVICE_UUID, CHARACTERISTIC_UUID_FAC2,
                    BlexPeripheral.NotifyCallback { service, characteristic, data, isIndication ->
                        if (data == null) return@NotifyCallback
                        // parse data
                        var requestId = (data[0].toInt() shl 8) or (data[1].toInt())
                        val func = requests[requestId] ?: return@NotifyCallback
                        val resp = ByteArray(data.size - 2)
                        System.arraycopy(data, 2, resp, 0, resp.size)
                        func(resp)
                    })
//                while (true) {
//                    // timeout?
//                }
            }
        }
        return success
    }

    actual fun disconnect(): Boolean {
        if (device == null) return false
        return device.disconnect()
    }

    actual fun isConnected(): Boolean {
        if (device == null) return false
        return device.isConnected
    }

    actual suspend fun request(payload: Request): Response {
        if (device == null) return Response(false, 0, null)
        // copy data
        val requestId = genRequestId()
        val data = ByteArray(payload.data.size + 2)
        System.arraycopy(payload.data, 0, data, 2, payload.data.size)
        data[0] = (requestId shr 8 and 0xFF).toByte()
        data[1] = (requestId and 0xFF).toByte()
        val success =
            device.writeCommand(SERVICE_UUID, CHARACTERISTIC_UUID_FAC1, data, data.size.toLong())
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
        device.indicate(
            SERVICE_UUID,
            CHARACTERISTIC_UUID_FAC3,
            BlexPeripheral.NotifyCallback { service, characteristic, data, isIndication ->
                if (data == null) return@NotifyCallback
                callback(data)
            })
    }

}
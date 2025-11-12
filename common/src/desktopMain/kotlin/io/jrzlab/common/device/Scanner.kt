package io.jrzlab.common.device

import io.javablex.BlexAdapter
import io.javablex.BlexPeripheral

actual class Scanner {
    val TIMEOUT: Int = 6000
    private val adapter = BlexAdapter.getAdapter(0)
    private val devices = HashMap<String, BlexPeripheral?>()
    private val uuid = BlexPeripheral.BlexUUID(SERVICE_UUID.toString())
    private var callback_: ScanCallback? = null
    actual suspend fun scan(callback: ScanCallback): Boolean {
        if (adapter.isScanActive) return false
        callback_ = callback
        val cb = object : BlexAdapter.AdapterScanCallback {
            override fun onScanStart(adapter: BlexAdapter?) {
//                callback.onStart()
            }

            override fun onScanStop(adapter: BlexAdapter?) {
//                callback.onStop()
            }

            override fun onDeviceUpdate(adapter: BlexAdapter?, peripheral: BlexPeripheral?) {
//                callback.onUpdated(peripheral)
            }

            override fun onDeviceFound(adapter: BlexAdapter?, peripheral: BlexPeripheral?) {
                // 去重
                val id = peripheral?.address
                val p = devices[id]
                if (p == null && id != null) {
                    devices[id] = peripheral
                    // service match?
                    if (peripheral.servicesCount <= 0) return
                    val service = peripheral.getServices(uuid)
                    if (service != null) {
                        println("[BLE] found device: ${service.uuid}")
                        callback.onFound(
                            Bluetooth(peripheral = peripheral)
                        )
                    }
                }
            }
        }
        println("[DeviceSearch] .........start........")
        callback.onStart()
        adapter.setCallbackOnScan(cb)
        adapter.startScan()
        adapter.setScanTimeout(TIMEOUT)
        println("[DeviceSearch] .........stop........")
        callback.onStop() // force stop
        adapter.stopScan()
        devices.clear()
        return true
    }

    actual fun stop(): Boolean {
        callback_?.onStop()
        return adapter.stopScan()
    }
}

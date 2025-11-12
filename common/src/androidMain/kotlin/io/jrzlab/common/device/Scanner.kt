package io.jrzlab.common.device

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.util.Log
import kotlinx.coroutines.delay
import java.util.ArrayList
import java.util.HashMap

actual class Scanner actual constructor() {

    var adapter: BluetoothAdapter? = null
    var context: Application? = null

    constructor(context: Application) : this() {
        this.context = context
        val bluetoothManager =
            context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        adapter = bluetoothManager.adapter
    }

    private var scanning = false

    @SuppressLint("MissingPermission")
    actual suspend fun scan(callback: ScanCallback): Boolean {
        if (scanning) return false
        scanning = true
        val repeatedAddresses = HashMap<String, Boolean>()
        val setting = ScanSettings.Builder().build()
        val filters = ArrayList<ScanFilter>(1)
        filters.add(ScanFilter.Builder().setServiceUuid(SERVICE_UUID).build())
        callback.onStart()
        Log.i("BLE", "ble start")
        adapter?.bluetoothLeScanner?.startScan(
            filters,
            setting,
            object : android.bluetooth.le.ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult?) {
                    if (result != null && result.device != null) {
                        val device = result.device
                        val address = device.address
                        // 去重
                        if (repeatedAddresses[address] == true) {
                            return
                        }
                        repeatedAddresses[address] = true
                        val ble = Bluetooth(peripheral = result.device)
                        ble.setContext(context = context!!)
                        callback.onFound(ble)
                    }
                }

                override fun onBatchScanResults(results: List<ScanResult?>?) {
                    Log.i("BCI", "ble found list")
                }

                override fun onScanFailed(errorCode: Int) {
                    Log.i("BCI", "ble fail")
                    callback.onStop()
                }
            })
        // run a timer to stop scan
        var timeout = 8
        while (timeout > 0) {
            delay(1000)
            timeout--
        }
        scanning = false
        stop()
        callback.onStop()
        return true
    }

    @SuppressLint("MissingPermission")
    actual fun stop(): Boolean {
        adapter?.bluetoothLeScanner?.stopScan(object : android.bluetooth.le.ScanCallback() {})
        return true
    }

}
package io.jrzlab.common.device

expect class Scanner() {
    suspend fun scan(callback: ScanCallback): Boolean
    fun stop(): Boolean
}

interface ScanCallback {
    fun onFound(device: Bluetooth)

    fun onStart()

    fun onStop()
}
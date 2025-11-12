package io.jrzlab.common.device.impl

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.*
import android.os.ParcelUuid
import android.util.Log
import com.clj.fastble.BleManager
import com.clj.fastble.callback.BleGattCallback
import com.clj.fastble.callback.BleMtuChangedCallback
import com.clj.fastble.callback.BleNotifyCallback
import com.clj.fastble.callback.BleReadCallback
import com.clj.fastble.callback.BleWriteCallback
import com.clj.fastble.data.BleDevice
import com.clj.fastble.exception.BleException
import java.util.*
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

private const val ENABLE_DEBUG = false
private const val TAG = "BCI Gatt"

class Connector {
    private var context: Application
    private var device: BleDevice? = null
    private var connected = false

    constructor(context: Application) {
        this.context = context
        BleManager.getInstance().init(context)
    }

    @SuppressLint("MissingPermission")
    fun connect(mac: String, onConnectionStatus: OnConnectionStatus): Boolean {
        BleManager.getInstance().connect(mac, object : BleGattCallback() {
            override fun onStartConnect() {
                if (ENABLE_DEBUG) Log.i(TAG, "#onStartConnect")
                onConnectionStatus.invoke(OnConnectionStatus.Status.connecting)
            }

            override fun onConnectFail(bleDevice: BleDevice?, exception: BleException?) {
                if (ENABLE_DEBUG) Log.i(TAG, "#onConnectFail")
                onConnectionStatus.invoke(OnConnectionStatus.Status.disconnected)
            }

            override fun onConnectSuccess(
                bleDevice: BleDevice?,
                gatt: BluetoothGatt?,
                status: Int
            ) {
                if (ENABLE_DEBUG) Log.i(TAG, "#onConnectSuccess")
                this@Connector.device = bleDevice
                connected = true
                // mtu
                BleManager.getInstance().setMtu(bleDevice, 502, object : BleMtuChangedCallback() {
                    override fun onSetMTUFailure(exception: BleException?) {
                        if (ENABLE_DEBUG) Log.i(TAG, "#onSetMTUFailure")
                        onConnectionStatus.invoke(OnConnectionStatus.Status.connected)
                    }

                    override fun onMtuChanged(mtu: Int) {
                        if (ENABLE_DEBUG) Log.i(TAG, "#onMtuChanged")
                        onConnectionStatus.invoke(OnConnectionStatus.Status.connected)
                    }
                })
//                onConnectionStatus.invoke(OnConnectionStatus.Status.connected)
            }

            override fun onDisConnected(
                isActiveDisConnected: Boolean,
                device: BleDevice?,
                gatt: BluetoothGatt?,
                status: Int
            ) {
                if (ENABLE_DEBUG) Log.i(TAG, "#onDisConnected")
                connected = false
                onConnectionStatus.invoke(OnConnectionStatus.Status.disconnected)
            }

        })
        return true
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        if (device != null && connected) {
            BleManager.getInstance().disconnect(device)
            connected = false
        }
    }

    fun isConnected(): Boolean {
        return connected
    }


    suspend fun requestMtu(mtu: Int): Boolean {
        return suspendCoroutine<Boolean> { cor ->
            var resumed = false
            if (device == null) {
                if (ENABLE_DEBUG) Log.i(TAG, "Device is null")
                if (resumed) return@suspendCoroutine
                resumed = true
                cor.resume(false)
                return@suspendCoroutine
            }
            BleManager.getInstance().setMtu(device, mtu, object : BleMtuChangedCallback() {
                override fun onSetMTUFailure(exception: BleException?) {
                    if (resumed) return
                    resumed = true
                    cor.resume(false)
                }

                override fun onMtuChanged(mtu: Int) {
                    if (resumed) return
                    resumed = true
                    cor.resume(true)
                }
            })
        }
    }


    @SuppressLint("MissingPermission")
    suspend fun write(
        service: ParcelUuid,
        character: ParcelUuid,
        data: ByteArray,
        needResp: Boolean
    ): Boolean {
        return suspendCoroutine<Boolean> { cor ->
            if (device == null) {
                if (ENABLE_DEBUG) Log.i(TAG, "Device is null")
                cor.resume(false)
                return@suspendCoroutine
            }
            var resumned = false
            BleManager.getInstance()
                .write(
                    device,
                    service.uuid.toString(),
                    character.uuid.toString(),
                    data,
                    false,
                    object : BleWriteCallback() {
                        override fun onWriteSuccess(
                            current: Int,
                            total: Int,
                            justWrite: ByteArray?
                        ) {
                            if (ENABLE_DEBUG) Log.i(
                                TAG,
                                "write success, $current / $total,\t${Arrays.toString(justWrite)}"
                            )
                            if (resumned) return
                            resumned = true
                            cor.resume(true)
                        }

                        override fun onWriteFailure(exception: BleException?) {
                            if (ENABLE_DEBUG) Log.i(
                                TAG,
                                "write fail, exception: ${exception.toString()}"
                            )
                            if (resumned) return
                            resumned = true
                            cor.resume(false)
                        }
                    })
        }
    }


    @SuppressLint("MissingPermission")
    suspend fun read(service: ParcelUuid, character: ParcelUuid): ByteArray? {
        return suspendCoroutine<ByteArray?> { cor ->
            if (device == null) {
                if (ENABLE_DEBUG) Log.i(TAG, "Device is null")
                cor.resume(null)
                return@suspendCoroutine
            }
            var resumned = false
            BleManager.getInstance()
                .read(
                    device,
                    service.uuid.toString(),
                    character.uuid.toString(),
                    object : BleReadCallback() {
                        override fun onReadSuccess(data: ByteArray?) {
                            if (ENABLE_DEBUG) Log.i(TAG, "read success")
                            if (resumned) return
                            resumned = true
                            cor.resume(data)
                        }

                        override fun onReadFailure(exception: BleException?) {
                            if (ENABLE_DEBUG) Log.i(TAG, "read fail")
                            if (resumned) return
                            resumned = true
                            cor.resume(null)
                        }
                    })
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun notify(
        service: ParcelUuid,
        character: ParcelUuid,
        onNotify: OnNotification
    ): Boolean {
        return suspendCoroutine { cor ->
            if (device == null) {
                if (ENABLE_DEBUG) Log.i(TAG, "Device is null")
                cor.resume(false)
                return@suspendCoroutine
            }
            var resumned = false
            BleManager.getInstance()
                .notify(
                    device,
                    service.uuid.toString(),
                    character.uuid.toString(),
                    object : BleNotifyCallback() {
                        override fun onNotifySuccess() {
                            if (ENABLE_DEBUG) Log.i(TAG, "notify success")
                            if (resumned) return
                            resumned = true
                            cor.resume(true)
                        }

                        override fun onNotifyFailure(exception: BleException?) {
                            if (ENABLE_DEBUG) Log.i(TAG, "notify fail")
                            if (resumned) return
                            resumned = true
                            cor.resume(false)
                        }

                        override fun onCharacteristicChanged(data: ByteArray?) {
                            if (ENABLE_DEBUG) Log.i(TAG, "notify changed: data-size: ${data?.size}")
                            if (data != null)
                                onNotify.invoke(data)
                        }

                    })
        }
    }

    @SuppressLint("MissingPermission")
    fun unsubscribe(service: ParcelUuid, character: ParcelUuid): Boolean {
        if (device == null) {
            if (ENABLE_DEBUG) Log.i(TAG, "Device is null")
            return false
        }
        return BleManager.getInstance()
            .stopNotify(device, service.uuid.toString(), character.uuid.toString())
    }
}

interface OnConnectionStatus {
    enum class Status {
        connected, disconnected, connecting, services_discovering, disconnecting
    }

    fun invoke(status: Status)
}

interface OnNotification {
    fun invoke(value: ByteArray)
}

abstract class XGattCallback {
    val gattCallback = object : BluetoothGattCallback() {

        override fun onPhyUpdate(gatt: BluetoothGatt?, txPhy: Int, rxPhy: Int, status: Int) {
            super.onPhyUpdate(gatt, txPhy, rxPhy, status)
            if (gatt != null)
                this@XGattCallback.onPhyUpdate(gatt, txPhy, rxPhy, status)
        }

        override fun onPhyRead(gatt: BluetoothGatt?, txPhy: Int, rxPhy: Int, status: Int) {
            super.onPhyRead(gatt, txPhy, rxPhy, status)
            if (gatt != null)
                this@XGattCallback.onPhyRead(gatt, txPhy, rxPhy, status)
        }

        override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
            super.onConnectionStateChange(gatt, status, newState)
            if (gatt != null)
                this@XGattCallback.onConnectionStateChange(gatt, status, newState)
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
            super.onServicesDiscovered(gatt, status)
            if (gatt != null)
                this@XGattCallback.onServicesDiscovered(gatt, status)
        }


        @Deprecated("use onCharacteristicRead/4 instead")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?,
            status: Int
        ) {
            super.onCharacteristicRead(gatt, characteristic, status)
            if (gatt != null && characteristic != null) {
                this@XGattCallback.onCharacteristicRead(
                    gatt,
                    characteristic,
                    characteristic.value,
                    status
                )
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            super.onCharacteristicRead(gatt, characteristic, value, status)
            this@XGattCallback.onCharacteristicRead(gatt, characteristic, value, status)
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?,
            status: Int
        ) {
            super.onCharacteristicWrite(gatt, characteristic, status)
            if (gatt != null)
                this@XGattCallback.onCharacteristicWrite(gatt, characteristic, status)
        }


        @Deprecated("use onCharacteristicChanged/3 instead")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?
        ) {
            super.onCharacteristicChanged(gatt, characteristic)
            if (gatt != null && characteristic != null) {
                this@XGattCallback.onCharacteristicChanged(
                    gatt,
                    characteristic,
                    characteristic.value
                )
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            super.onCharacteristicChanged(gatt, characteristic, value)
            this@XGattCallback.onCharacteristicChanged(gatt, characteristic, value)
        }


        @Deprecated("use onDescriptorRead/4 instead")
        override fun onDescriptorRead(
            gatt: BluetoothGatt?,
            descriptor: BluetoothGattDescriptor?,
            status: Int
        ) {
            super.onDescriptorRead(gatt, descriptor, status)
            if (gatt != null && descriptor != null) {
                this@XGattCallback.onDescriptorRead(gatt, descriptor, status, descriptor.value)
            }
        }

        override fun onDescriptorRead(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
            value: ByteArray
        ) {
            super.onDescriptorRead(gatt, descriptor, status, value)
            this@XGattCallback.onDescriptorRead(gatt, descriptor, status, value)
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt?,
            descriptor: BluetoothGattDescriptor?,
            status: Int
        ) {
            super.onDescriptorWrite(gatt, descriptor, status)
            if (gatt != null)
                this@XGattCallback.onDescriptorWrite(gatt, descriptor, status)
        }

        override fun onReliableWriteCompleted(gatt: BluetoothGatt?, status: Int) {
            super.onReliableWriteCompleted(gatt, status)
            if (gatt != null)
                this@XGattCallback.onReliableWriteCompleted(gatt, status)
        }

        override fun onReadRemoteRssi(gatt: BluetoothGatt?, rssi: Int, status: Int) {
            super.onReadRemoteRssi(gatt, rssi, status)
            if (gatt != null)
                this@XGattCallback.onReadRemoteRssi(gatt, rssi, status)
        }

        override fun onMtuChanged(gatt: BluetoothGatt?, mtu: Int, status: Int) {
            super.onMtuChanged(gatt, mtu, status)
            if (gatt != null)
                this@XGattCallback.onMtuChanged(gatt, mtu, status)
        }

        override fun onServiceChanged(gatt: BluetoothGatt) {
            super.onServiceChanged(gatt)
            this@XGattCallback.onServiceChanged(gatt)
        }
    }

    abstract fun onPhyUpdate(gatt: BluetoothGatt, txPhy: Int, rxPhy: Int, status: Int)

    abstract fun onPhyRead(gatt: BluetoothGatt, txPhy: Int, rxPhy: Int, status: Int)

    abstract fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int)

    abstract fun onServicesDiscovered(gatt: BluetoothGatt, status: Int)

    abstract fun onCharacteristicRead(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray,
        status: Int
    )

    abstract fun onCharacteristicWrite(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic?,
        status: Int
    )


    abstract fun onCharacteristicChanged(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray
    )

    abstract fun onDescriptorRead(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        status: Int,
        value: ByteArray
    )

    abstract fun onDescriptorWrite(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor?,
        status: Int
    )

    abstract fun onReliableWriteCompleted(gatt: BluetoothGatt, status: Int)

    abstract fun onReadRemoteRssi(gatt: BluetoothGatt, rssi: Int, status: Int)

    abstract fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int)

    abstract fun onServiceChanged(gatt: BluetoothGatt)
}

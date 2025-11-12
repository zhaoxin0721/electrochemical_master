package io.jrzlab.common.device


/**
 * Bluetooth Low Energy Connection/Services.
 *
 * Service: FACA, Characteristics: FAC1, FAC2, FAC3
 */
expect class Bluetooth(peripheral: Any?) {
    val name: String
    val mac: String
    suspend fun connect(): Boolean
    fun disconnect(): Boolean
    fun isConnected(): Boolean

    suspend fun request(payload: Request): Response // response

    fun setDataStreamCallback(callback: (data: ByteArray) -> Unit)
}

data class Request(val data: ByteArray) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Request

        if (!data.contentEquals(other.data)) return false

        return true
    }

    override fun hashCode(): Int {
        return data.contentHashCode()
    }
}

data class Response(
    val success: Boolean,
    val status: Int,
    val data: ByteArray?,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Response

        if (success != other.success) return false
        if (status != other.status) return false
        if (data != null) {
            if (other.data == null) return false
            if (!data.contentEquals(other.data)) return false
        } else if (other.data != null) return false

        return true
    }

    override fun hashCode(): Int {
        var result = success.hashCode()
        result = 31 * result + status
        result = 31 * result + (data?.contentHashCode() ?: 0)
        return result
    }
}



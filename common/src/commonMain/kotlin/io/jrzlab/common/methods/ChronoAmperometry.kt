package io.jrzlab.common.methods

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.jrzlab.common.Blue
import io.jrzlab.common.Red
import io.jrzlab.common.components.KeyValueFloatField
import io.jrzlab.common.components.KeyValueIntField
import io.jrzlab.common.components.SimpleButton
import io.jrzlab.common.components.SimpleText
import io.jrzlab.common.device.Bluetooth
import io.jrzlab.common.device.Request
import io.jrzlab.common.file.exportCSV
import io.jrzlab.common.methods.graph.BiGraph
import io.jrzlab.common.methods.panels.PanelCommander
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.absoluteValue

/**
 * 计时电流法 (chronoamperometry)
 *
 * @ref: http://als-japan.com.cn/1822.html#sdac121
 */
private const val METHOD_CMD: Byte = 0x05

private var config = CAConfig(
    amplitude = 500.0f,
    ms = 1000,
)
//private var data = LinkedList<Pair<Long, Float>>()

private data class CAConfig(
    var amplitude: Float,       // mV
    var ms: Int,     // ms
)

@Composable
fun SettingChronoAmperometry(device: Bluetooth?) {
    var syncing by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState(0)

    Column(
        modifier = Modifier.padding(0.dp, 12.dp).verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // setting panel.
        KeyValueFloatField(label = "WE Amplitude",
            unit = "mV",
            initialValue = config.amplitude,
            min = -2000f,
            max = +2000f,
            onValueChange = {
                config.amplitude = it
            })
        KeyValueIntField(label = "Sample Interval",
            unit = "ms",
            initialValue = config.ms,
            min = 1,
            max = 2000, // 3600_000, // 1000hours.
            onValueChange = { config.ms = it })
        SimpleButton(
            enabled = !syncing,
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = if (success) Blue else Red,
            onClick = {
                if (device != null) {
                    scope.launch {
                        syncing = true
                        val amp = -(config.amplitude * 100).toInt()    // 32bit
                        val ms = config.ms   // 16bit
                        val resp = device.request(
                            Request(
                                byteArrayOf(
                                    METHOD_CMD,
                                    0x03,
                                    (amp shr 24).toByte(),
                                    (amp shr 16).toByte(),
                                    (amp shr 8).toByte(),
                                    (amp shr 0).toByte(),
                                    (ms shr 24).toByte(),
                                    (ms shr 16).toByte(),
                                    (ms shr 8).toByte(),
                                    (ms shr 0).toByte(),
                                )
                            )
                        )
                        if (resp.data != null) {
                            if (resp.data[0] == 0x00.toByte()) {
                                // success.
                                success = true
                                syncing = false
                                return@launch
                            }
                        }
                        success = false
                        syncing = false
                    }
                }
            }
        ) {
            SimpleText("同步参数")
        }
    }
}

private var _working = false

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun PanelChronoAmperometry(methodConfig: MethodConfig, device: Bluetooth?) {
    var working by remember { mutableStateOf(_working) }
    var cmdSending by remember { mutableStateOf(false) }
    val startScope = rememberCoroutineScope()
    val stopScope = rememberCoroutineScope()
    val exportScope = rememberCoroutineScope()

    val data = remember { mutableStateListOf<Pair<Float, Float>>() }
    var startAt by remember { mutableStateOf(0L) }

    Column(modifier = Modifier.fillMaxSize()) {
        var dialogVisible by remember { mutableStateOf(false) }
        var dialogText by remember { mutableStateOf("") }
        PanelCommander(
            working = working,
            loading = cmdSending,
            export = true,
            onStartClick = {
                if (device != null) {
                    startScope.launch {
                        withContext(Dispatchers.IO) {
                            cmdSending = true
                            val resp = device.request(Request(byteArrayOf(METHOD_CMD, 0x01)))
                            if (resp.data != null) {
                                if (resp.data[0] == 0x00.toByte() || resp.data[0] == 0x01.toByte()) {
                                    // success!
                                    // register callback
                                    startAt = System.currentTimeMillis()
                                    data.clear() // reset into a new data container.
                                    var lastAt = 0L
                                    device.setDataStreamCallback {
                                        if (it.isEmpty()) return@setDataStreamCallback
                                        if (it[0] != METHOD_CMD) return@setDataStreamCallback
                                        if (it.size >= 3) {
                                            val ff = 0xFF.toByte()
                                            if (it[1] == ff && it[2] == ff) {
                                                working = false
                                                println("CA Stop.")
                                                return@setDataStreamCallback
                                            }
                                        }
                                        // parse data if size = 6n+1
                                        if (it.size % 10 != 1) return@setDataStreamCallback
                                        val tempData = ArrayList<Pair<Float, Float>>()
                                        var i = 1
                                        while (i < it.size) {
                                            var index = (it[i++].toUByte().toInt() shl 24)
                                            index = index or (it[i++].toUByte().toInt() shl 16)
                                            index = index or (it[i++].toUByte().toInt() shl 8)
                                            index = index or it[i++].toUByte().toInt()
                                            var nA = it[i++].toUByte().toInt() shl 24
                                            nA = nA or (it[i++].toUByte().toInt() shl 16)
                                            nA = nA or (it[i++].toUByte().toInt() shl 8)
                                            nA = nA or (it[i++].toUByte().toInt())
                                            val isVolt = it[i++].toUByte().toInt() > 0 // ignore
                                            val imeas = it[i++].toUByte().toInt() // ignore
                                            if (!isVolt) {
                                                val now = System.currentTimeMillis() - startAt
                                                if ((now - lastAt).absoluteValue < (config.ms / 2)) continue // 过滤过于紧凑的数据
                                                lastAt = now
                                                tempData.add(
                                                    Pair(now / 1000.0f, -nA / 1000.0f)  // to uA
                                                )
                                            }
                                            println("\t$i index: $index, volt: ${-nA} nA, imeas: $imeas")
                                        }
//                                        data.clear()
//                                        data.addAll(transferToBiGraphPair(config, tempData))
                                        data.addAll(tempData)
//                                        println("Data Size: ${data.size}")
//                                        if (data.size >= maxSize) {
//                                            working = false
//                                            println("CV Stop. ;)")
//                                        }
                                    }
                                    working = true
                                    _working = true
                                }
                            }
                            cmdSending = false
                        }
                    }
                }
            },
            onStopClick = {
                if (device != null) {
                    stopScope.launch {
                        cmdSending = true
                        val resp = device.request(Request(byteArrayOf(METHOD_CMD, 0x02)))
                        if (resp.data != null) {
                            if (resp.data[0] == 0x00.toByte()) {
                                // success
                                working = false
                                _working = false
                            }
                        }
                        working = false // anyway, stop it.
                        cmdSending = false
                    }
                }
            },
            onExportClick = {
                exportScope.launch {
                    withContext(Dispatchers.IO) {
                        // to csv
                        val header = "Time(s),Current(μA)\n"
                        val raw = data.joinToString(separator = "\n") { "${it.first},${it.second}" }
                        if (data.isEmpty()) {
                            dialogText = "暂无数据可导出，请先进行实验"
                            dialogVisible = true
                            return@withContext
                        }
                        val path = exportCSV(
                            rootPath = methodConfig.exportFilePath,
                            methodName = "CA",
                            startAt = startAt,
                            endAt = startAt + 0, // ?
                            data = header + raw,
                        )
                        if (path != null) {
                            dialogText = "导出已完成，文件已存储至 ${path}"
                            dialogVisible = true
                        } else {
                            dialogText = "文件导出失败，请稍后重试"
                            dialogVisible = true
                        }
                    }
                }
            },
        ) {}
        // content: time-series graph, toolbox.
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CAGraph(
                data = data // .map { Pair(it.first + 0f, it.second) }.toMutableList()
            )
        }
        if (dialogVisible) {
            AlertDialog(
                onDismissRequest = {
                    dialogVisible = false
                },
                title = { Text("提示") },
                text = { Text(dialogText) },
                buttons = {}
            )
        }
    }
}

private fun transferToBiGraphPair(
    config: CAConfig,
    data: List<Pair<Int, Float>>
): List<Pair<Int, Float>> {
    val ms = config.ms
    // 1000 points
    return data // .map { Pair(it.first * ms / 1000, it.second) }.toList()
}

@Composable
fun CAGraph(data: MutableList<Pair<Float, Float>>) {
    var xStart by mutableStateOf(0f)
    var xEnd by mutableStateOf(0f)
    var yStart by mutableStateOf(0f)
    var yEnd by mutableStateOf(0f)

    data.forEach {
        if (it.first > xEnd) {
            xEnd = it.first
        }
        if (it.first < xStart) {
            xStart = it.first
        }
        if (it.second > yEnd) {
            yEnd = it.second
        }
        if (it.second < yStart) {
            yStart = it.second
        }
//        println("Volt: ${it.first}, Current: ${it.second}")
    }

    BiGraph(
        xLabel = "Time (s)",
        yLabel = "Current (μA)",
        xUnit = "-",
        yUnit = "μA",
        xDecimal = true,
        annotations = null,
        lineConnect = true,
        data = data,
        xRange = (xStart)..(xEnd),     // t
        yRange = (yStart - 1f)..(yEnd + 1f), // uA
    )
}
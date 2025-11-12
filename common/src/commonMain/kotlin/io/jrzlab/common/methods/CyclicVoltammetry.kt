package io.jrzlab.common.methods

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import io.jrzlab.common.components.KeyValueImmutableField
import io.jrzlab.common.components.KeyValueIntField
import io.jrzlab.common.components.SelectOption
import io.jrzlab.common.components.SimpleButton
import io.jrzlab.common.components.SimpleText
import io.jrzlab.common.components.SingleSelector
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
 * Cyclic Voltammetry 循环伏安法
 */

private const val METHOD_CMD: Byte = 0x04

private val options = arrayListOf<SelectOption>(
    SelectOption(value = 26, title = "1.7", subTitle = "μA"),   // LPTIARTIA_512K
    SelectOption(value = 18, title = "10.5", subTitle = "μA"),  // LPTIARTIA_85K
    SelectOption(value = 7, title = "0.1", subTitle = "mA"),    // LPTIARTIA_8K
    SelectOption(value = 2, title = "0.9", subTitle = "mA"),    // LPTIARTIA_1K
    SelectOption(value = 1, title = "4.5", subTitle = "mA"),    // LPTIARTIA_200R
)

private var config = CVConfig(
    beginVolt = -1000.0f,
    vertex1Volt = 1000.0f,
    vertex2Volt = -1000.0f,
    stepVolt = 2.0f,
    scanRate = 50.0f,
    execNumber = 1,
    rtia = 7, // 32K
)
//private var data = LinkedList<Pair<Long, Float>>()

private data class CVConfig(
    var beginVolt: Float,       // -1000.0f mV
    var vertex1Volt: Float,     // 1000.0f mV
    var vertex2Volt: Float,     // 0.0 mV
    var stepVolt: Float,        // 2 mV
    var scanRate: Float,        // 50mV/s
    var execNumber: Int,        // 重复次数
    var rtia: Int,              // Rtia. 1-26
)

@Composable
fun SettingCyclicVoltammetry(device: Bluetooth?) {
    var syncing by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState(0)

    // state
    var volt by remember { mutableStateOf(config.beginVolt) }
    var range by remember { mutableStateOf(1) }

    Column(
        modifier = Modifier.padding(0.dp, 12.dp).verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // setting panel.
        Column {
            SimpleText("Range")
            SingleSelector(
                modifier = Modifier.padding(0.dp, 12.dp, 0.dp, 0.dp),
                options = options,
                selected = range,
                onSelected = {
                    range = it
                    config.rtia = range
                }
            )
        }

        KeyValueFloatField(label = "E Begin",
            unit = "mV",
            initialValue = config.beginVolt,
            min = -1200f,
            max = +1200f,
            onValueChange = {
                config.beginVolt = it
                config.vertex2Volt = it
                volt = it
            })
        KeyValueFloatField(label = "E Vertex1",
            unit = "mV",
            initialValue = config.vertex1Volt,
            min = -1200f,
            max = +1200f,
            onValueChange = { config.vertex1Volt = it })
        val voltText = if (volt == volt.toInt().toFloat()) "${volt.toInt()}" else "$volt"
        KeyValueImmutableField(
            label = "E Vertex2",
            unit = "mV",
            initialValue = voltText, // Note: Vertex2 == begin
        )
        KeyValueFloatField(label = "E Step",
            unit = "mV",
            initialValue = config.stepVolt,
            min = 1f,
            max = +100f,
            onValueChange = { config.stepVolt = it })
        KeyValueFloatField(label = "Scan Rate",
            unit = "mV/s",
            initialValue = config.scanRate,
            min = 1f,
            max = +100f, // 1sec
            onValueChange = { config.scanRate = it })
        KeyValueIntField(label = "Number of Scans",
            unit = "",
            initialValue = config.execNumber,
            min = 1,
            max = 100,
            onValueChange = { config.execNumber = it })
        SimpleButton(
            enabled = !syncing,
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = if (success) Blue else Red,
            onClick = {
                if (device != null) {
                    scope.launch {
                        syncing = true
//                        val startVolt = (config.beginVolt * 100).toInt()    // 32bit
//                        val peakVolt = (config.vertex1Volt * 100).toInt()   // 32bit
//                        val vzeroStart = (1300 * 100)                       // 32bit
//                        val vzeroPeak = (1300 * 100)                         // 32bit
//                        val duration =
//                            (1000 * (config.vertex1Volt - config.beginVolt).absoluteValue / config.scanRate).toInt() // 32bit
//                        val stepNumber =
//                            2 * ((config.vertex1Volt - config.beginVolt).absoluteValue / config.stepVolt).toInt()    // 16bit
//                        var sampleDelay =
//                            (1000 * config.stepVolt / config.scanRate / 4).toInt()      // 16bit
//                        sampleDelay = if (sampleDelay < 1) 1 else sampleDelay // ms
//                        val repeatNumber = config.execNumber - 1      // 16bit
                        // 换算 PanSens <==> AD5940 等价配置

                        val beginVolt = (config.beginVolt * 100).toInt()        // 32bit
                        val vertex1Volt = (config.vertex1Volt * 100).toInt()    // 32bit
                        val vertex2Volt = (config.vertex2Volt * 100).toInt()    // 32bit
                        val sampleDelay = 7 * 100 // =7ms
                        val scanRate = (config.scanRate * 100).toInt()
                        val stepVolt = (config.stepVolt * 100).toInt()
                        val cycleNumber = config.execNumber

                        val resp = device.request(
                            Request(
                                byteArrayOf(
                                    METHOD_CMD,
                                    0x03,
                                    config.rtia.toByte(),
                                    (beginVolt shr 24).toByte(),
                                    (beginVolt shr 16).toByte(),
                                    (beginVolt shr 8).toByte(),
                                    (beginVolt shr 0).toByte(),
                                    (vertex1Volt shr 24).toByte(),
                                    (vertex1Volt shr 16).toByte(),
                                    (vertex1Volt shr 8).toByte(),
                                    (vertex1Volt shr 0).toByte(),
                                    (vertex2Volt shr 24).toByte(),
                                    (vertex2Volt shr 16).toByte(),
                                    (vertex2Volt shr 8).toByte(),
                                    (vertex2Volt shr 0).toByte(),
                                    (sampleDelay shr 24).toByte(),
                                    (sampleDelay shr 16).toByte(),
                                    (sampleDelay shr 8).toByte(),
                                    (sampleDelay shr 0).toByte(),
                                    (scanRate shr 24).toByte(),
                                    (scanRate shr 16).toByte(),
                                    (scanRate shr 8).toByte(),
                                    (scanRate shr 0).toByte(),
                                    (stepVolt shr 24).toByte(),
                                    (stepVolt shr 16).toByte(),
                                    (stepVolt shr 8).toByte(),
                                    (stepVolt shr 0).toByte(),
                                    (cycleNumber shr 8).toByte(),
                                    (cycleNumber shr 0).toByte(),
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
fun PanelCyclicVoltammetry(methodConfig: MethodConfig, device: Bluetooth?) {
    var working by remember { mutableStateOf(_working) }
    var cmdSending by remember { mutableStateOf(false) }
    val startScope = rememberCoroutineScope()
    val stopScope = rememberCoroutineScope()
    val exportScope = rememberCoroutineScope()

    val data = remember { mutableStateListOf<Triple<Float, Float, Int>>() }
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
                                    val maxSize =
                                        config.execNumber * (2 * (config.vertex1Volt - config.beginVolt).absoluteValue / config.stepVolt).toInt() - 1
                                    data.clear() // reset into a new data container.
                                    val tempData = ArrayList<Triple<Float, Float, Int>>()
                                    var cycleId = 1
                                    device.setDataStreamCallback {
                                        if (it.isEmpty()) return@setDataStreamCallback
                                        if (it[0] != METHOD_CMD) return@setDataStreamCallback
                                        if (it.size >= 3) {
                                            val ff = 0xFF.toByte()
                                            if (it[1] == ff && it[2] == ff) {
                                                working = false
                                                println("CV Stop.")
                                                return@setDataStreamCallback
                                            }
                                            val ee = 0xEE.toByte()
                                            if (it[1] == ee && it[2] == ee) {
                                                println("CV One Cycle end, start new one.")
                                                cycleId++
                                            }
                                        }
                                        // parse data if size = 10n+1
                                        if (it.size % 10 != 1) return@setDataStreamCallback
                                        var i = 1
                                        while (i < it.size) {
                                            var cycleId = it[i++].toUByte().toInt() shl 8
                                            cycleId = cycleId or it[i++].toUByte().toInt()
                                            var nA = it[i++].toUByte().toInt() shl 24
                                            nA = nA or (it[i++].toUByte().toInt() shl 16)
                                            nA = nA or (it[i++].toUByte().toInt() shl 8)
                                            nA = nA or (it[i++].toUByte().toInt())
                                            var uV = it[i++].toUByte().toInt() shl 24
                                            uV = uV or (it[i++].toUByte().toInt() shl 16)
                                            uV = uV or (it[i++].toUByte().toInt() shl 8)
                                            uV = uV or (it[i++].toUByte().toInt())
                                            tempData.add(
                                                Triple(
                                                    uV / 1000.0f,
                                                    nA / 1000.0f,
                                                    cycleId
                                                )  // to uA
                                            )
                                            println("\t[$cycleId] volt: $uV uV, current: $nA nA")
                                        }
                                        data.clear()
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
                        val header = "group(id),potential(mV),current(μA)\n"
                        val raw = data.sortedBy { it.third }
                            .joinToString(separator = "\n") { "${it.third},${it.first},${it.second}" }
                        if (data.isEmpty()) {
                            dialogText = "暂无数据可导出，请先进行实验"
                            dialogVisible = true
                            return@withContext
                        }
                        val path = exportCSV(
                            rootPath = methodConfig.exportFilePath,
                            methodName = "CV",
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
            CVGraph(data = data)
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
    config: CVConfig,
    data: List<Triple<Int, Float, Int>>
): List<Triple<Float, Float, Int>> {
    val stepNumber1 = ((config.vertex1Volt - config.beginVolt) / config.stepVolt).absoluteValue
    val stepNumber2 = ((config.vertex2Volt - config.vertex1Volt) / config.stepVolt).absoluteValue
    val totalStepNumber = stepNumber1 + stepNumber2
    return data.map { item ->
//        if (item.first > totalStepNumber);
        val currentVolt = if (item.first < stepNumber1) { // 处于前段波
            (config.stepVolt * item.first) + config.beginVolt
        } else { // 处于后段波
            config.vertex1Volt - (config.stepVolt * (item.first - stepNumber1))
        }
        Triple(currentVolt, item.second, item.third)
    }
}
//    var list = ArrayList<Pair<Float, Float>>()
//    for (item in data.sortedBy { it.first }) {
//        if (item.first > totalStepNumber) break
//        val currentVolt = if (item.first < stepNumber1) { // 处于前段波
//            (config.stepVolt * item.first) + config.beginVolt
//        } else { // 处于后段波
//            config.vertex1Volt - (config.stepVolt * (item.first - stepNumber1))
//        }
////        println("${item.first}: $currentVolt, ${item.second}")
//        list.add(Pair(currentVolt, item.second))
//    }
//    return list


@Composable
fun CVGraph(data: MutableList<Triple<Float, Float, Int>>) {
    if (data.isEmpty()) return
    var xStart by mutableStateOf(data.first().first)
    var xEnd by mutableStateOf(data.first().first)
    var yStart by mutableStateOf(data.first().second)
    var yEnd by mutableStateOf(data.first().second)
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
        xLabel = "Potential (mV)",
        yLabel = "Current (μA)",
        xUnit = "mV",
        yUnit = "μA",
        annotations = null,
        data = data.map { Pair(it.first, it.second) }.toMutableList(),
        xRange = (xStart - 100)..(xEnd + 100),     // mV
        yRange = (yStart - 1f)..(yEnd + 1f), // uA
    )
}
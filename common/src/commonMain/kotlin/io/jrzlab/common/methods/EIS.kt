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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.jrzlab.common.Blue
import io.jrzlab.common.Red
import io.jrzlab.common.components.KeyValueFloatField
import io.jrzlab.common.components.KeyValueIntField
import io.jrzlab.common.components.KeyValueSwitchField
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
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * EIS 阻抗测试
 */

private const val METHOD_CMD: Byte = 0x03

private var config = EISConfig(
    fBegin = 10.0f,
    fEnd = 10000.0f,
    fNumber = 100,
    useLog = true,
    acVolt = 300.0f, // mV
)
//private var data = LinkedList<Pair<Long, Float>>()

private data class EISConfig(
    var fBegin: Float,          // 0-100kHz
    var fEnd: Float,            // 0-100kHz
    var fNumber: Int,           // 10
    var useLog: Boolean,        // true: log, false: linear
    var acVolt: Float,          // mV
)

@Composable
fun SettingEIS(device: Bluetooth?) {
    var syncing by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState(0)

    // state
    var hzError by remember { mutableStateOf(config.fBegin >= config.fEnd) }

    Column(
        modifier = Modifier.padding(0.dp, 12.dp).verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // setting panel.
        KeyValueFloatField(label = "Min Frequency",
            error = hzError,
            unit = "Hz",
            initialValue = config.fBegin,
            min = 1f,
            max = 100000f,
            onValueChange = {
                config.fBegin = it
                hzError = config.fBegin >= config.fEnd
            })
        KeyValueFloatField(label = "Max Frequency",
            error = hzError,
            unit = "Hz",
            initialValue = config.fEnd,
            min = 1f,
            max = 100000f,
            onValueChange = {
                config.fEnd = it
                hzError = config.fBegin >= config.fEnd
            })
        KeyValueIntField(label = "Number of Steps",
            unit = "",
            initialValue = config.fNumber,
            min = 1,
            max = 150,
            onValueChange = { config.fNumber = it })
        KeyValueSwitchField(label = "Log Mode",
            initialValue = config.useLog,
            onValueChange = { config.useLog = it }
        )
        KeyValueFloatField(label = "AC Volt",
            unit = "mV",
            initialValue = config.acVolt,
            min = 1f,
            max = 3000f,
            onValueChange = {
                config.acVolt = it
            })
        SimpleButton(
            enabled = !syncing,
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = if (success) Blue else Red,
            onClick = {
                if (device != null) {
                    scope.launch {
                        syncing = true
                        val fStart = (config.fBegin * 100).toInt()    // 32bit
                        val fEnd = (config.fEnd * 100).toInt()        // 32bit
                        val fNumber = config.fNumber                  // 16bit
                        val useLog = config.useLog
                        val acVolt = (config.acVolt * 100).toInt()        // 32bit

                        val resp = device.request(
                            Request(
                                byteArrayOf(
                                    METHOD_CMD,
                                    0x03,
                                    (fStart shr 24).toByte(),
                                    (fStart shr 16).toByte(),
                                    (fStart shr 8).toByte(),
                                    (fStart shr 0).toByte(),
                                    (fEnd shr 24).toByte(),
                                    (fEnd shr 16).toByte(),
                                    (fEnd shr 8).toByte(),
                                    (fEnd shr 0).toByte(),
                                    (fNumber shr 8).toByte(),
                                    (fNumber shr 0).toByte(),
                                    if (useLog) 0x01 else 0x00,
                                    (acVolt shr 24).toByte(),
                                    (acVolt shr 16).toByte(),
                                    (acVolt shr 8).toByte(),
                                    (acVolt shr 0).toByte(),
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
fun PanelEIS(methodConfig: MethodConfig, device: Bluetooth?) {
    var working by remember { mutableStateOf(_working) }
    var calibration by remember { mutableStateOf(false) }
    var cmdSending by remember { mutableStateOf(false) }
    val startScope = rememberCoroutineScope()
    val stopScope = rememberCoroutineScope()
    val exportScope = rememberCoroutineScope()

    val data = remember { mutableStateListOf<Triple<Float, Float, Float>>() }
    var startAt by remember { mutableStateOf(0L) }

    var showBode by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        var dialogVisible by remember { mutableStateOf(false) }
        var dialogText by remember { mutableStateOf("") }
        PanelCommander(
            working = working,
            loading = cmdSending,
            preparing = calibration,
            export = true,
            onStartClick = {
                if (device != null) {
                    startScope.launch {
                        withContext(Dispatchers.IO) {
                            var ignoreFirst = true // 第一个点值容易出问题，所以选择性忽略
                            device.setDataStreamCallback {
                                if (it.isEmpty()) return@setDataStreamCallback
                                if (it[0] != METHOD_CMD) return@setDataStreamCallback
                                if (it.size >= 3) {
                                    val ff = 0xFF.toByte()
                                    if (it[1] == ff && it[2] == ff) {
                                        working = false
                                        println("EIS Stop.")
                                        return@setDataStreamCallback
                                    }
                                    val fe = 0xFE.toByte()
                                    if (it[1] == fe && it[2] == fe) {
                                        calibration = false
                                        working = true
                                        _working = true
                                        println("EIS Start.")
                                        return@setDataStreamCallback
                                    }
                                    val fd = 0xFD.toByte()
                                    if (it[1] == fd && it[2] == fd) {
                                        calibration = true
                                        working = true
                                        _working = true
                                        println("EIS Calibration Start.")
                                        return@setDataStreamCallback
                                    }
                                }
                                // parse data if size = 6n+1
                                if (it.size % 20 != 1) return@setDataStreamCallback
                                var i = 1
                                while (i < it.size) {
                                    var freq = it[i++].toUByte().toInt() shl 24
                                    freq = freq or (it[i++].toUByte().toInt() shl 16)
                                    freq = freq or (it[i++].toUByte().toInt() shl 8)
                                    freq = freq or (it[i++].toUByte().toInt())
                                    var rz = it[i++].toUByte().toLong() shl 56
                                    rz = rz or (it[i++].toUByte().toLong() shl 48)
                                    rz = rz or (it[i++].toUByte().toLong() shl 40)
                                    rz = rz or (it[i++].toUByte().toLong() shl 32)
                                    rz = rz or (it[i++].toUByte().toLong() shl 24)
                                    rz = rz or (it[i++].toUByte().toLong() shl 16)
                                    rz = rz or (it[i++].toUByte().toLong() shl 8)
                                    rz = rz or (it[i++].toUByte().toLong())
                                    var phase = it[i++].toUByte().toLong() shl 56
                                    phase = phase or (it[i++].toUByte().toLong() shl 48)
                                    phase = phase or (it[i++].toUByte().toLong() shl 40)
                                    phase = phase or (it[i++].toUByte().toLong() shl 32)
                                    phase = phase or (it[i++].toUByte().toLong() shl 24)
                                    phase = phase or (it[i++].toUByte().toLong() shl 16)
                                    phase = phase or (it[i++].toUByte().toLong() shl 8)
                                    phase = phase or (it[i++].toUByte().toLong())
                                    if (rz == 0xFFFFFFFF) {
                                        rz = 100
                                        continue // NaN 的数据直接跳过
                                    }
                                    if (phase == 0xFFFFFFFF) {
                                        phase = 100
                                        continue // NaN 的数据直接跳过
                                    }
                                    val item =
                                        Triple(freq / 100.0f, rz / 100.0f, phase / 10000.0f)
                                    if (ignoreFirst) {
                                        ignoreFirst = false
                                        return@setDataStreamCallback
                                    }
                                    data.add(item)
//                                    println("\t freq: ${item.first}Hz, real: ${item.second}, imag: ${item.third}")
                                    println("\t freq: ${item.first}Hz, magnitude: ${item.second}, phase: ${item.third}")
                                    if (item.first >= config.fEnd) {
                                        working = false
                                        println("EIS Stop. ;)")
                                    }
                                }
                            }
                            cmdSending = true
                            val resp = device.request(Request(byteArrayOf(METHOD_CMD, 0x01)))
                            if (resp.data != null) {
                                if (resp.data[0] == 0x00.toByte() || resp.data[0] == 0x01.toByte()) {
                                    // success!
                                    // register callback
                                    startAt = System.currentTimeMillis()
                                    data.clear() // reset into a new data container.
                                    calibration = true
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
//                        val header = "frequency(Hz),real,imaginary\n"
                        val header = "frequency(Hz),magnitude(Ohm),phase(Degree)\n"
                        val raw =
                            data.joinToString(separator = "\n") { "${it.first},${it.second},${it.third}" }
                        if (data.isEmpty()) {
                            dialogText = "暂无数据可导出，请先进行实验"
                            dialogVisible = true
                            return@withContext
                        }
                        val path = exportCSV(
                            rootPath = methodConfig.exportFilePath,
                            methodName = "EIS",
                            startAt = startAt,
                            endAt = startAt + 0, // ?
                            data = header + raw,
                        )
                        if (path != null) {
                            dialogText = "导出已完成，文件已存储至 $path"
                            dialogVisible = true
                        } else {
                            dialogText = "文件导出失败，请稍后重试"
                            dialogVisible = true
                        }
                    }
                }
            },
        ) {
            if (showBode) {
                SimpleButton(
                    onClick = { showBode = false },
                    textColor = Color.White,
                    backgroundColor = Blue,
                    content = {
                        Text("Bode Plot", fontSize = 14.sp, modifier = Modifier.padding(4.dp, 0.dp))
//                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "bode")
                    },
                )
            } else {
                SimpleButton(
                    onClick = { showBode = true },
                    textColor = Color.White,
                    backgroundColor = Blue,
                    content = {
                        Text(
                            "Nyquist Plot",
                            fontSize = 14.sp,
                            modifier = Modifier.padding(4.dp, 0.dp)
                        )
//                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "nyquist")
                    },
                )
            }
        }
        // content: time-series graph, toolbox.
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            GraphTabs(showBode = showBode, data = data)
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

@Composable
fun GraphTabs(showBode: Boolean, data: MutableList<Triple<Float, Float, Float>>) {
    Column {
        if (showBode) {
            BodeGraph(data = data)
//            BodeGraph(data = nyquistToBode(data))
        } else {
            NyquistGraph(data = bodeToNyquist(data))
//            NyquistGraph(data = data)
        }
    }

}

@Composable
fun NyquistGraph(data: MutableList<Triple<Float, Float, Float>>) {
    if (data.isEmpty()) return
    var xStart by remember { mutableStateOf(data[0].second) }
    var xEnd by remember { mutableStateOf(data[0].second) }
    var yStart by remember { mutableStateOf(data[0].third) }
    var yEnd by remember { mutableStateOf(data[0].third) }
    data.forEach {
        if (it.second > xEnd) {
            xEnd = it.second
        }
        if (it.second < xStart) {
            xStart = it.second
        }
        if (it.third > yEnd) {
            yEnd = it.third
        }
        if (it.third < yStart) {
            yStart = it.third
        }
    }

    BiGraph(
        xLabel = "Real(Z)",
        yLabel = "Imaginary(Z)",
        xUnit = "",
        yUnit = "",
        lineConnect = true,
        annotations = null,
        data = data.map { Pair(it.second, it.third) }.toMutableList(),
        xRange = (xStart - 10f)..(xEnd + 10f),
        yRange = (yStart - 10f)..(yEnd + 10f),
    )
}


@Composable
fun BodeGraph(data: MutableList<Triple<Float, Float, Float>>) {
    if (data.isEmpty()) return
//    var xStart by remember { mutableStateOf(log(data[0].first.toDouble(), 2.0).toFloat()) }
//    var xEnd by remember { mutableStateOf(log(data[0].first.toDouble(), 2.0).toFloat()) }
    var xStart by remember { mutableStateOf(data[0].first) }
    var xEnd by remember { mutableStateOf(data[0].first) }
    var yStart by remember { mutableStateOf(data[0].second) }
    var yEnd by remember { mutableStateOf(data[0].second) }
    var zStart by remember { mutableStateOf(data[0].third) }
    var zEnd by remember { mutableStateOf(data[0].third) }
    data.forEach {
        val logFirst = it.first // log(it.first.toDouble(), 2.0).toFloat()
        if (logFirst > xEnd) {
            xEnd = logFirst
        }
        if (logFirst < xStart) {
            xStart = logFirst
        }
        if (it.second > yEnd) {
            yEnd = it.second
        }
        if (it.second < yStart) {
            yStart = it.second
        }
        if (it.third > zEnd) {
            zEnd = it.third
        }
        if (it.third < zStart) {
            zStart = it.third
        }
    }

    val scrollState = rememberScrollState(0)
    Column(
        modifier = Modifier.verticalScroll(scrollState)
    ) {
        BiGraph(
            xLabel = "Frequency(Hz)",
            yLabel = "Magnitude(Ω)",
            xUnit = "Hz",
            yUnit = "Ω",
            lineConnect = true,
            annotations = null,
            data = data.map { Pair(it.first, it.second) }.toMutableList(),
            xRange = (xStart)..(xEnd),
            yRange = (yStart - 10f)..(yEnd + 10f),
            useLogMode = config.useLog,
        )
        BiGraph(
            xLabel = "Frequency(Hz)",
            yLabel = "Phase(Degree)",
            xUnit = "Hz",
            yUnit = "˚",
            lineConnect = true,
            annotations = null,
            data = data.map { Pair(it.first, it.third) }.toMutableList(),
            xRange = (xStart)..(xEnd),
            yRange = (zStart - 10f)..(zEnd + 10f),
            useLogMode = config.useLog,
        )
    }
}


private fun bodeToNyquist(data: MutableList<Triple<Float, Float, Float>>): MutableList<Triple<Float, Float, Float>> {
    return data.map {
        val freq = it.first
        val phase = it.third / 180 * 3.1415926
        val real = it.second * cos(phase).toFloat()
        val imag = it.second * sin(phase).toFloat()
        Triple(freq, real, imag)
    }.toMutableList()
}

private fun nyquistToBode(data: MutableList<Triple<Float, Float, Float>>): MutableList<Triple<Float, Float, Float>> {
    return data.map {
        val freq = it.first
        val real = it.second
        val imag = it.third
        val magnitude = (real * real + imag * imag).pow(0.5f)
        val phase = atan(real / imag)
        Triple(freq, magnitude, phase)
    }.toMutableList()
}

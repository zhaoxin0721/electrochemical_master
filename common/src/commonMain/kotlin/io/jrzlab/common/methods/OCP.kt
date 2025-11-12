package io.jrzlab.common.methods

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import io.jrzlab.common.components.SimpleButton
import io.jrzlab.common.components.SimpleText
import io.jrzlab.common.device.Bluetooth
import io.jrzlab.common.device.Request
import io.jrzlab.common.file.exportCSV
import io.jrzlab.common.methods.graph.FullScaleTimeSeries
import io.jrzlab.common.methods.panels.PanelCommander
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val METHOD_CMD: Byte = 0x02
private var _working = false

private var config = OCPConfig(
    samplingFrequency = 1f,
    delay = 0f,
)
//private var data = LinkedList<Pair<Long, Float>>()

private data class OCPConfig(var samplingFrequency: Float, var delay: Float)

@OptIn(ExperimentalUnsignedTypes::class)
@Composable
fun SettingOCP(device: Bluetooth?) {
    var syncing by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    Column(
        modifier = Modifier.padding(0.dp, 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // setting panel.
        KeyValueFloatField(label = "采样率",
            unit = "Hz",
            initialValue = config.samplingFrequency,
            min = 1f,
            max = 50f,
            onValueChange = { config.samplingFrequency = it })
        KeyValueFloatField(label = "运行前延迟",
            unit = "s",
            min = 0f,
            max = 10f,
            initialValue = config.delay,
            onValueChange = { config.delay = it })
        SimpleButton(
            enabled = !syncing,
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = if (success) Blue else Red,
            onClick = {
                if (device != null) {
                    scope.launch {
                        syncing = true
                        val delay = (config.delay * 1000).toInt() // ms
                        val resp = device.request(
                            Request(
                                byteArrayOf(
                                    METHOD_CMD,
                                    0x03,
                                    config.samplingFrequency.toInt().toByte(),
                                    (delay shr 8).toByte(),
                                    delay.toByte()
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

@OptIn(ExperimentalUnsignedTypes::class, ExperimentalMaterialApi::class)
@Composable
fun PanelOCP(config: MethodConfig, device: Bluetooth?) {
    var working by remember { mutableStateOf(_working) }
    var cmdSending by remember { mutableStateOf(false) }
    val startScope = rememberCoroutineScope()
    val stopScope = rememberCoroutineScope()
    val exportScope = rememberCoroutineScope()

    val data = remember { mutableStateListOf<Pair<Long, Float>>() }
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
                                    val taskStartAt = System.currentTimeMillis()
                                    startAt = taskStartAt
                                    data.clear() // reset into a new data container.
                                    device.setDataStreamCallback {
                                        if (it.isEmpty()) return@setDataStreamCallback
                                        // size = 4n+1
                                        if (it[0] != METHOD_CMD) return@setDataStreamCallback
                                        var uVolt = it[1].toUByte().toInt() shl 24
                                        uVolt = uVolt or (it[2].toUByte().toInt() shl 16)
                                        uVolt = uVolt or (it[3].toUByte().toInt() shl 8)
                                        uVolt = uVolt or (it[4].toUByte().toInt())
                                        uVolt -= (2 shl 31)
//                                        println(it.contentToString())
//                                        println("${uVolt.toDouble() / 10e6} V")
                                        data.add(
                                            Pair(
                                                System.currentTimeMillis() - taskStartAt,
                                                (uVolt.toDouble() / 10e3).toFloat(), // mV
                                            )
                                        )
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
                        val header = "timestamp,Volt(mV)\n"
                        val raw = data.joinToString(separator = "\n") { "${it.first},${it.second}" }
                        if (data.isEmpty()) {
                            dialogText = "暂无数据可导出，请先进行实验"
                            dialogVisible = true
                            return@withContext
                        }
                        val path = exportCSV(
                            rootPath = config.exportFilePath,
                            methodName = "OCP",
                            startAt = data.first().first + startAt,
                            endAt = data.last().first + startAt,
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
        ){}
        // content: time-series graph, toolbox.
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            FullScaleTimeSeries(
                tLabel = "Time/sec",
                vLabel = "Volt/mV",
                vUnit = "mV",
                data = data,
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

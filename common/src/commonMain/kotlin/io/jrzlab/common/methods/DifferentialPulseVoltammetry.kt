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
import kotlin.Annotation

/**
 * Differential Pulse Voltammetry 差分脉冲伏安法
 */

private const val METHOD_CMD: Byte = 0x06  // DPV方法指令，与CV不同

// 电流范围选项，与CV保持一致
private val options = arrayListOf<SelectOption>(
    SelectOption(value = 26, title = "1.7", subTitle = "μA"),   // LPTIARTIA_512K
    SelectOption(value = 18, title = "10.5", subTitle = "μA"),  // LPTIARTIA_85K
    SelectOption(value = 7, title = "0.1", subTitle = "mA"),    // LPTIARTIA_8K
    SelectOption(value = 2, title = "0.9", subTitle = "mA"),    // LPTIARTIA_1K
    SelectOption(value = 1, title = "4.5", subTitle = "mA"),    // LPTIARTIA_200R
)

private var config = DPVConfig(
    equilibration_time = 2000.0f,    // 平衡时间：0ms（新增参数）
    start_voltage = -500.0f,    // 起始电位：-500mV（-0.5V）
    end_voltage = 500.0f,     // 终止电位：500mV（0.5V）
    step_height = 10.0f,      // 电位步长：10mV（0.01V）
    pulse_amplitude = 200.0f,     // 脉冲电位：200mV（0.2V）
    pulse_width = 20.0f,      // 脉冲时间：20ms（0.02s）
    scan_rate = 100.0f,     // 扫描速率：100mV/s（0.1V/s）
    rtia = 7,
)
//    pulse_period = 20.0f,     // 脉冲周期（决定扫描速率的辅助参数）
//    sample_delay = 10.0f,      // 脉冲后采样延迟：10ms（确保脉冲稳定后采样）

// DPV配置数据类
private data class DPVConfig(
    var equilibration_time: Float,       // 平衡时间：2000ms（新增参数）
    var start_voltage: Float,         // 起始电位：-500mV（-0.5V）
    var end_voltage: Float,        // 终止电位：500mV（0.5V）
    var step_height: Float,  // 电位步长：10mV（0.01V）
    var pulse_amplitude: Float,     // 脉冲电位：200mV（0.2V）
    var pulse_width: Float,     // 脉冲时间：20ms（0.02s）
//    var pulse_period: Float,        // 脉冲周期（决定扫描速率的辅助参数）
    var scan_rate: Float,        // 扫描速率：100mV/s（0.1V/s）
//    var sample_delay: Float, // 脉冲后采样延迟：10ms（确保脉冲稳定后采样）
    var rtia: Int,
)

/**
 * DPV参数设置界面
 */
@Composable
fun SettingDifferentialPulseVoltammetry(device: Bluetooth?) {
    var syncing by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState(0)

    // 状态管理
    // state
    var range by remember { mutableStateOf(7) }

    Column(
        modifier = Modifier.padding(0.dp, 12.dp).verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 电流范围选择
        Column {
            SimpleText("电流范围")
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

        // DPV特有参数设置
        KeyValueFloatField(label = "平衡时间",
            unit = "ms",
            initialValue = config.equilibration_time,
            min = 0f,
            max = +3000f,
            onValueChange = { config.equilibration_time = it })
        KeyValueFloatField(label = "起始电压",
            unit = "mV",
            initialValue = config.start_voltage,
            min = -1200f,
            max = +1200f,
            onValueChange = { config.start_voltage = it })

        KeyValueFloatField(label = "终止电压",
            unit = "mV",
            initialValue = config.end_voltage,
            min = -1200f,
            max = +1200f,
            onValueChange = { config.end_voltage = it })

        KeyValueFloatField(label = "电位步长",
            unit = "mV",
            initialValue = config.step_height,
            min = 0f,
            max = +1000f,
            onValueChange = { config.step_height = it })

        KeyValueFloatField(label = "脉冲电位",  // DPV特有
            unit = "mV",
            initialValue = config.pulse_amplitude,
            min = 0f,
            max = +2000f,
            onValueChange = { config.pulse_amplitude = it })

        KeyValueFloatField(label = "脉冲时间",  // DPV特有
            unit = "ms",
            initialValue = config.pulse_width,
            min = 0f,
            max = +2000f,
            onValueChange = { config.pulse_width = it })


        KeyValueFloatField(label = "扫描速率",  // DPV特有
            unit = "mV/s",
            initialValue = config.scan_rate,
            min = 0f,
            max = +1000f,
            onValueChange = { config.scan_rate = it })

        // 同步参数按钮
        SimpleButton(
            enabled = !syncing,
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = if (success) Blue else Red,
            onClick = {
                if (device != null) {
                    scope.launch {
                        syncing = true

                        // 转换参数为设备需要的格式
                        val equilibration_time = (config.equilibration_time * 100).toInt()        // 32bit
                        val start_voltage = (config.start_voltage * 100).toInt()            // 32bit
                        val end_voltage = (config.end_voltage * 100).toInt()          // 32bit
                        val step_height = (config.step_height * 100).toInt()  // 32bit
                        val pulse_amplitude = (config.pulse_amplitude * 100).toInt()      // 32bit
                        val pulse_width = (config.pulse_width * 100).toInt()    // 32bit
                        val scan_rate = (config.scan_rate * 100).toInt()    // 32bit

                        // 发送DPV配置命令
                        val resp = device.request(
                            Request(
                                byteArrayOf(
                                    METHOD_CMD,
                                    0x03,  // 配置命令
                                    config.rtia.toByte(),
                                    // 平衡时间
                                    (equilibration_time shr 24).toByte(),
                                    (equilibration_time shr 16).toByte(),
                                    (equilibration_time shr 8).toByte(),
                                    (equilibration_time shr 0).toByte(),
                                    // 起始电位
                                    (start_voltage shr 24).toByte(),
                                    (start_voltage shr 16).toByte(),
                                    (start_voltage shr 8).toByte(),
                                    (start_voltage shr 0).toByte(),
                                    // 终止电位
                                    (end_voltage shr 24).toByte(),
                                    (end_voltage shr 16).toByte(),
                                    (end_voltage shr 8).toByte(),
                                    (end_voltage shr 0).toByte(),
                                    // 电位步长
                                    (step_height shr 24).toByte(),
                                    (step_height shr 16).toByte(),
                                    (step_height shr 8).toByte(),
                                    (step_height shr 0).toByte(),
                                    // 脉冲电位
                                    (pulse_amplitude shr 24).toByte(),
                                    (pulse_amplitude shr 16).toByte(),
                                    (pulse_amplitude shr 8).toByte(),
                                    (pulse_amplitude shr 0).toByte(),
                                    // 脉冲时间
                                    (pulse_width shr 24).toByte(),
                                    (pulse_width shr 16).toByte(),
                                    (pulse_width shr 8).toByte(),
                                    (pulse_width shr 0).toByte(),
                                    // 扫描速率
                                    (scan_rate  shr 24).toByte(),
                                    (scan_rate  shr 16).toByte(),
                                    (scan_rate  shr 8).toByte(),
                                    (scan_rate  shr 0).toByte(),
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

/**
 * DPV测试面板，用于控制测试和显示结果
 */
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun PanelDifferentialPulseVoltammetry(methodConfig: MethodConfig, device: Bluetooth?) {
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

        // 测试控制栏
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
                                        ((config.end_voltage - config.start_voltage).absoluteValue / config.step_height).toInt() + 10 // 增加缓冲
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
                                                println("DPV Stop.")
                                                return@setDataStreamCallback
                                            }
                                            val ee = 0xEE.toByte()
                                            if (it[1] == ee && it[2] == ee) {
                                                println("DPV One Cycle end, start new one.")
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
                                        data.addAll(transferToBiGraphPair(config, tempData))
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
                        // 导出CSV数据
                        val header = "周期(id),电位(mV),电流(μA)\n"
                        val raw = data.sortedBy { it.third }
                            .joinToString(separator = "\n") { "${it.third},${it.first},${it.second}" }

                        if (data.isEmpty()) {
                            dialogText = "暂无数据可导出，请先进行实验"
                            dialogVisible = true
                            return@withContext
                        }

                        val path = exportCSV(
                            rootPath = methodConfig.exportFilePath,
                            methodName = "DPV",
                            startAt = startAt,
                            endAt = System.currentTimeMillis(),
                            data = header + raw,
                        )

                        dialogText = if (path != null) {
                            "导出已完成，文件已存储至 ${path}"
                        } else {
                            "文件导出失败，请稍后重试"
                        }
                        dialogVisible = true
                    }
                }
            },
        ) {}

        // 显示DPV曲线图
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            DPVGraph(data = data)
        }

        // 导出结果对话框
        if (dialogVisible) {
            AlertDialog(
                onDismissRequest = { dialogVisible = false },
                title = { Text("提示") },
                text = { Text(dialogText) },
                buttons = {}
            )
        }
    }
}

private fun transferToBiGraphPair(
    config: DPVConfig,
    data: List<Triple<Float, Float, Int>>
): List<Triple<Float, Float, Int>> {
    // 固件端已经发送了正确的最终电位（基础电位 + 脉冲幅度）
    // 以及差分电流（当前电流 - 前一次电流）
    // 因此这里直接返回数据，无需额外转换
    
    return data.map { item ->
        // item.first: 最终电位 (mV) - 固件已计算好
        // item.second: 差分电流 (μA) - 固件已计算好
        // item.third: 周期ID - 保持不变
        Triple(item.first, item.second, item.third)
    }
}

        @Composable
        fun DPVGraph(data: MutableList<Triple<Float, Float, Int>>) {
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

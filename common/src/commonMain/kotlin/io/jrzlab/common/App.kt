package io.jrzlab.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.jrzlab.common.device.Bluetooth
import io.jrzlab.common.device.Scanner
import io.jrzlab.common.methods.MethodConfig
import io.jrzlab.common.methods.PanelChronoAmperometry
import io.jrzlab.common.methods.PanelCyclicVoltammetry
import io.jrzlab.common.methods.PanelDifferentialPulseVoltammetry
import io.jrzlab.common.methods.PanelEIS
import io.jrzlab.common.methods.PanelOCP
import io.jrzlab.common.methods.SettingChronoAmperometry
import io.jrzlab.common.methods.SettingCyclicVoltammetry
import io.jrzlab.common.methods.SettingDifferentialPulseVoltammetry
import io.jrzlab.common.methods.SettingEIS
import io.jrzlab.common.methods.SettingOCP
import io.jrzlab.common.ui.DeviceConnectBar
import io.jrzlab.common.ui.SimpleDropdown

val Methods = arrayOf(
    Pair("计时电流法 (CA)", 0x05),
    Pair("开路电势 (OCP)", 0x02),
    Pair("电化学阻抗谱 (EIS)", 0x03),
    Pair("循环伏安法 (CV)", 0x04),
    Pair("差分脉冲伏安法(DPV)",0x06),
//    Pair("阶梯波伏安法 (SCV)", 0x0d),
//    Pair("常规脉冲伏安法 (NPV)", 0x05),
//    Pair("差分脉冲伏安法 (DPV)", 0x06),
//    Pair("方波伏安法 (OSWV)", 0x07),
//    Pair("阻抗测量 (IMP)", 0x08),
//    Pair("阻抗时间法 (IMPT)", 0x09),
//    Pair("阻抗电位法 (IMPE)", 0x0a),
//    Pair("计时电位法 (CP)", 0x0b),
//    Pair("阻抗测量 (IMP)", 0x0c),
).toList()

data class AppContext(
    val rootFilePath: String,
    val bleScanner: Scanner,
)

@Composable
fun App(context: AppContext) {
    var method by remember { mutableStateOf(Methods[0]) }
    var device: Bluetooth? by remember { mutableStateOf(null) }
    val methodConfig = MethodConfig(
        exportFilePath = context.rootFilePath
    )

    Row(
        modifier = Modifier.padding(12.dp, 12.dp).fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // left-side
        Column(
            modifier = Modifier.widthIn(200.dp, 300.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // connection
            Surface(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp, 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    DeviceConnectBar(context.bleScanner, device) {
                        device = it
                    }
                }
            }
            // settings
            Surface(
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp, 8.dp),
                ) {
                    // method selection.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        SimpleDropdown(
                            value = method.first,
                            items = Methods,
                            maxWidth = 120.dp,
                            onSelected = {
                                method = Pair(it.first, it.second as Int)
                            }
                        )
                    }
                    // setting panel.
                    when (method.second) {
                        0x05 -> SettingChronoAmperometry(device)
                        0x02 -> SettingOCP(device)
                        0x03 -> SettingEIS(device)
                        0x04 -> SettingCyclicVoltammetry(device)
                        0x06 -> SettingDifferentialPulseVoltammetry(device)
                        else -> {
                            Box(
                                modifier = Modifier.padding(0.dp, 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("该方法正在开发中...")
                            }
                        }
                    }
                }
            }
        }
        // content
        Surface(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp))) {
            Box(modifier = Modifier.padding(12.dp).fillMaxSize()) {
                when (method.second) {
                    0x05 -> PanelChronoAmperometry(methodConfig = methodConfig, device)
                    0x02 -> PanelOCP(config = methodConfig, device)
                    0x03 -> PanelEIS(methodConfig = methodConfig, device)
                    0x04 -> PanelCyclicVoltammetry(methodConfig = methodConfig, device)
                    0x06 -> PanelDifferentialPulseVoltammetry(methodConfig = methodConfig, device)
                    else -> {
                        Box(
                            modifier = Modifier.padding(0.dp, 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("该方法正在开发中...")
                        }
                    }
                }
            }
        }
    }
}
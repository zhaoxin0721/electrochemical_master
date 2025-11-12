package io.jrzlab.common.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import compose.icons.Octicons
import compose.icons.octicons.X16
import io.jrzlab.common.Blue
import io.jrzlab.common.WhiteFont
import io.jrzlab.common.device.Bluetooth
import io.jrzlab.common.device.ScanCallback
import io.jrzlab.common.device.Scanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DeviceConnectBar(
    scanner: Scanner,
    device: Bluetooth?,
    onDeviceConnectionUpdate: (device: Bluetooth?) -> Unit,
) {
    val scopeScanning = rememberCoroutineScope()
    val scopeConnection = rememberCoroutineScope()
    val devices by remember { mutableStateOf(ArrayList<Pair<String, Bluetooth>>()) }
    var selectedDevice by remember { mutableStateOf(Pair<String, Bluetooth?>("No Device", null)) }
    var scanning by remember { mutableStateOf(false) }
    var connecting by remember { mutableStateOf(false) }
    val infiniteTransition = rememberInfiniteTransition()
    val rotation = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween<Float>(
                durationMillis = 1000,
                easing = LinearEasing,
            ),
        )
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (device == null) {
            // scanning-bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (connecting) {
                    Row(
                        modifier = Modifier.height(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("设备连接中...", fontSize = 12.sp)
                    }
                } else {
                    OutlinedButton(
                        modifier = Modifier.height(28.dp).width(28.dp),
                        contentPadding = PaddingValues(0.dp),
                        border = BorderStroke(0.dp, Color.Transparent),
                        colors = ButtonDefaults.buttonColors(
                            contentColor = WhiteFont,
                            backgroundColor = Color.Transparent,
                        ),
                        onClick = {
                            scopeScanning.launch {
                                withContext(Dispatchers.IO) {
                                    scanner.scan(object : ScanCallback {
                                        override fun onFound(device: Bluetooth) {
                                            devices.add(Pair(device.name, device))
                                        }

                                        override fun onStart() {
                                            devices.clear()
                                            scanning = true
                                        }

                                        override fun onStop() {
                                            scanning = false
                                        }
                                    })
                                }
                            }
                        }) {
                        Icon(
                            modifier = if (scanning) Modifier.rotate(rotation.value) else Modifier,
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "refresh devices",
                        )
                    }
                    // list of devices
                    SimpleDropdown(
                        value = selectedDevice.first,
                        items = devices,
                        maxWidth = 120.dp,
                        onSelected = {
                            println("Device selected: ${it.first}, ${devices.size}")
                            val ble = it.second as Bluetooth
                            selectedDevice = Pair(it.first, ble)
                            scopeConnection.launch {
                                withContext(Dispatchers.IO) {
                                    scanner.stop()
                                    connecting = true
                                    val connected = ble.connect()
                                    if (connected) {
                                        onDeviceConnectionUpdate(ble)
                                    }
                                    connecting = false
                                }
                            }
                        })
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OutlinedButton(
                    modifier = Modifier.height(28.dp).width(280.dp),
                    contentPadding = PaddingValues(12.dp, 0.dp),
                    onClick = {
                        scopeConnection.launch {
                            val success = device.disconnect()
                            if (success) {
                                onDeviceConnectionUpdate(null)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        contentColor = WhiteFont,
                        backgroundColor = Blue,
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            device.name,
                            modifier = Modifier,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Octicons.X16, contentDescription = "disconnect"
                        )
                    }
                }
            }
        }
    }
}
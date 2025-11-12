package io.jrzlab.common.methods.panels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import compose.icons.Octicons
import compose.icons.octicons.LinkExternal16
import compose.icons.octicons.SquareFill24
import io.jrzlab.common.Blue
import io.jrzlab.common.Green
import io.jrzlab.common.Red
import io.jrzlab.common.components.SimpleButton

@Composable
fun PanelCommander(
    working: Boolean = false,
    preparing: Boolean = false,
    loading: Boolean = false,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit,
    export: Boolean = false,
    onExportClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // start-stop
        if (working) {
            if (preparing) {
                SimpleButton(
                    enabled = !loading,
                    onClick = {}, // disable click op.
                    textColor = Color.White,
                    backgroundColor = Red,
                    content = {
                        Text("校准中...", fontSize = 14.sp, modifier = Modifier.padding(4.dp, 0.dp))
                        Icon(imageVector = Octicons.SquareFill24, contentDescription = "preparing")
                    },
                )
            } else {
                SimpleButton(
                    enabled = !loading,
                    onClick = onStopClick,
                    textColor = Color.White,
                    backgroundColor = Red,
                    content = {
                        Text("停止", fontSize = 14.sp, modifier = Modifier.padding(4.dp, 0.dp))
                        Icon(imageVector = Octicons.SquareFill24, contentDescription = "stop")
                    },
                )
            }
        } else {
            SimpleButton(
                enabled = !loading,
                onClick = onStartClick,
                textColor = Color.White,
                backgroundColor = Green,
                content = {
                    Text("开始", fontSize = 14.sp, modifier = Modifier.padding(4.dp, 0.dp))
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "start")
                },
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            content.invoke()
            // export
            SimpleButton(
                modifier = Modifier.padding(12.dp, 0.dp, 0.dp, 0.dp),
                enabled = export,
                onClick = onExportClick,
                textColor = Color.White,
                backgroundColor = Blue,
                content = {
                    Text("Export", fontSize = 14.sp, modifier = Modifier.padding(4.dp, 0.dp))
                    Icon(imageVector = Octicons.LinkExternal16, contentDescription = "export")
                },
            )
        }
    }
}

package io.cbci.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.*
import compose.icons.Octicons
import compose.icons.octicons.Dash16
import compose.icons.octicons.Plus16
import compose.icons.octicons.X16
import io.cbci.common.ui.main.IconV3
import io.jrzlab.common.WhiteFont
import io.jrzlab.common.getScreenSize
import io.jrzlab.common.themeColors
import java.awt.Dimension

val HEADER_HEIGHT = 32.dp
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun header(state: BCIWindowState, title: String, onCloseRequest: () -> Unit) {
    var isFullscreen = remember { mutableStateOf(false) }
    var showIcon = remember { mutableStateOf(false) }
    Box(
        modifier = Modifier.size(state.size.width, HEADER_HEIGHT).background(MaterialTheme.colors.background)
            .padding(12.dp, 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(0.dp, 10.dp)
                .onPointerEvent(PointerEventType.Enter) {
                    showIcon.value = true
                }.onPointerEvent(PointerEventType.Exit) {
                    showIcon.value = false
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconV3(showIcon = showIcon.value,
                imageVector = Octicons.X16,
                backgroundColor = Color(237, 106, 95),
                onClick = {
//                    println("Exit!")
//                    state.closeWindow(state.key, state)
                    state.close()
                    onCloseRequest()
                })
            IconV3(showIcon = showIcon.value,
                imageVector = Octicons.Dash16,
                backgroundColor = Color(245, 192, 80),
                onClick = {
//                    println("Minimized!")
                    state.isMinimized = true
                })
            IconV3(showIcon = showIcon.value,
                imageVector = Octicons.Plus16,
                backgroundColor = Color(98, 197, 84),
                onClick = {
                    if (isFullscreen.value) {
                        isFullscreen.value = false
                        state.size = DpSize(1200.dp, 800.dp)
                        state.placement = WindowPlacement.Floating
                        state.position = WindowPosition(Alignment.Center)
                        println("Floating!")
                    } else {
                        isFullscreen.value = true
                        state.placement = WindowPlacement.Fullscreen
                        val screen = getScreenSize()
                        state.size = DpSize(screen.width, screen.height)
                        println("Fullscreen!")
                    }
                })
        }
        Row(
            modifier = Modifier.padding(8.dp).fillMaxWidth().fillMaxHeight(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(title, fontSize = 12.sp, color = WhiteFont)
        }
    }
}

@Composable
fun BCIWindow(
    title: String,
    state: BCIWindowState,
    onCloseRequest: () -> Unit,
    alwaysOnTop: Boolean? = false,
    content: @Composable () -> Unit
) =
    Window(
        visible = state.visible,
        title = title,
        state = state.apply {
            if (size.width < 200.dp) {
                size = DpSize(100.dp, size.height)
            }
            if (size.height < 100.dp) {
                size = DpSize(size.width, 100.dp)
            }
        },
        transparent = true,
        undecorated = true,
        onCloseRequest = onCloseRequest, // state::close,
        alwaysOnTop = alwaysOnTop!!,
    ) {
        window.minimumSize = Dimension(320, 300)
        MaterialTheme(colors = themeColors()) {
            Surface(
                modifier = Modifier.clip(shape = RoundedCornerShape(12.dp)), color = MaterialTheme.colors.background
            ) {
                Column {
                    WindowDraggableArea {
                        header(state, title, onCloseRequest)
                    }
                    Box(modifier = Modifier.background(MaterialTheme.colors.background)) {
                        content.invoke()
                    }
                }
            }
        }
    }

class BCIApplicationState {
    val windows = mutableStateMapOf<String, BCIWindowState>()

    fun openWindow(key: String) {
        println("[APP] Open Window: ${key}")
        windows[key]?.visible = true
    }

    fun closeWindow(key: String, state: BCIWindowState) {
        // set visible -> false
        println("[APP] Close Window: ${key}")
        windows[key]?.visible = false
    }

    fun exitApp() {
        println("[APP] Exit App!")
        windows.clear()
        System.exit(0)
    }
}

interface BCIWindowState : WindowState {
    val key: String
    var visible: Boolean
    override var placement: WindowPlacement
    override var isMinimized: Boolean
    override var position: WindowPosition
    override var size: DpSize
    var data: Any
    fun close()
}

@Composable
fun rememberBCIWindowState(
    key: String,
    visible: Boolean? = false,
    placement: WindowPlacement? = WindowPlacement.Floating,
    isMinimized: Boolean? = false,
    position: WindowPosition? = WindowPosition.PlatformDefault,
    width: Dp = 800.dp,
    height: Dp = 600.dp,
): BCIWindowState = rememberSaveable(saver = BCIWindowStateImpl.Saver(position!!)) {
    BCIWindowStateImpl(
        key,
        visible!!,
        placement!!,
        isMinimized!!,
        position,
        DpSize(width, height),
        0,
    )
}

class BCIWindowStateImpl(
    key: String,
    visible: Boolean,
    placement: WindowPlacement,
    isMinimized: Boolean,
    position: WindowPosition,
    size: DpSize,
    data: Any,
) : BCIWindowState {
    override val key by mutableStateOf(key)
    override var visible by mutableStateOf(visible)
    override var placement by mutableStateOf(placement)
    override var isMinimized by mutableStateOf(isMinimized)
    override var position by mutableStateOf(position)
    override var size by mutableStateOf(size)
    override var data: Any by mutableStateOf(data)

    override fun close() {
        visible = false
    }

    companion object {
        /**
         * The default [Saver] implementation for [WindowStateImpl].
         */
        fun Saver(unspecifiedPosition: WindowPosition) = listSaver<BCIWindowState, Any>(
            save = {
                listOf(
                    it.placement.ordinal,
                    it.isMinimized,
                    it.position.isSpecified,
                    it.position.x.value,
                    it.position.y.value,
                    it.size.width.value,
                    it.size.height.value,
                    it.visible,
                    it.key,
                    it.data,
                )
            },
            restore = { state ->
                BCIWindowStateImpl(
                    key = state[8] as String,
                    visible = state[7] as Boolean,
                    placement = WindowPlacement.values()[state[0] as Int],
                    isMinimized = state[1] as Boolean,
                    position = if (state[2] as Boolean) {
                        WindowPosition((state[3] as Float).dp, (state[4] as Float).dp)
                    } else {
                        unspecifiedPosition
                    },
                    size = DpSize((state[5] as Float).dp, (state[6] as Float).dp),
                    data = state[9],
                )
            }
        )
    }
}


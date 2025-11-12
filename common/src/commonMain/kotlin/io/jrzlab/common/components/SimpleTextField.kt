package io.jrzlab.common.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.jrzlab.common.Blue
import io.jrzlab.common.GrayLightBG
import io.jrzlab.common.WhiteBorder
import io.jrzlab.common.WhiteFont

@Composable
fun SimpleIntegerField(
    initialValue: Int,
    enabled: Boolean = true,
    onValueChange: (Int) -> Unit,
    min: Int = Int.MIN_VALUE,
    max: Int = Int.MAX_VALUE,
    unit: @Composable () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var text by remember {
        mutableStateOf("$initialValue")
    }
    var alert by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    SimpleTextField(
        value = text,
        enabled = enabled,
        modifier = Modifier.onFocusChanged { focused = it.isFocused },
        borderColor = if (alert) Color.Red else if (focused) WhiteBorder else Color.Transparent,
        onValueChange = {
            if (it.isEmpty()) {
//                text = "0"
                text = ""
                alert = true
                return@SimpleTextField
            }
            alert = false
            val reverseSign = it.endsWith("-")
            val it = it.removeSuffix("-") // replace it
            var v = it.toIntOrNull()
            if (v != null) {
                v *= if (reverseSign) -1 else 1
                if (v < min) {
                    v = min
                    text = "$min"
                } else if (v > max) {
                    v = max
                    text = "$max"
                } else {
                    text = if (it.length == 1) it else it.removePrefix("0")
                    if (reverseSign) {
                        text = if (text.startsWith("-")) text.removePrefix("-")
                        else "-$text"
                    }
                }
                if (text.endsWith("\n")) {
                    focusManager.clearFocus()
                    focused = false
                }
                text = text.trim()
                onValueChange(v)
            }
        },
        keyboardType = KeyboardType.Number,
        unit = unit,
    )
}

@Composable
fun SimpleFloatField(
    initialValue: Float,
    onValueChange: (Float) -> Unit,
    enabled: Boolean = true,
    error: Boolean = false,
    min: Float = Float.MIN_VALUE,
    max: Float = Float.MAX_VALUE,
    unit: @Composable () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var text by remember {
        mutableStateOf(
            if (initialValue == initialValue.toInt()
                    .toFloat()
            ) "${initialValue.toInt()}" else "$initialValue"
        )
    }

    var alert by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    SimpleTextField(
        value = text,
        enabled = enabled,
        modifier = Modifier.onFocusChanged { focused = it.isFocused },
        borderColor = if (error || alert) Color.Red else if (focused) WhiteBorder else Color.Transparent,
        onValueChange = {
            if (it.isEmpty()) {
//                text = "0"
                text = ""
                alert = true
                return@SimpleTextField
            }
            alert = false
            val reverseSign = it.endsWith("-")
            val it = it.removeSuffix("-") // replace it
            var v = it.toFloatOrNull()
            if (v != null) {
                v *= if (reverseSign) -1 else 1
                if (v < min) {
                    v = min
                    text = "$min"
                } else if (v > max) {
                    v = max
                    text = "$max"
                } else {
                    text = if (it.length == 1) it else it.removePrefix("0")
                    if (reverseSign) {
                        text = if (text.startsWith("-")) text.removePrefix("-")
                        else "-$text"
                    }
                }
                if (text.endsWith("\n")) {
                    focusManager.clearFocus()
                    focused = false
                }
                text = text.trim()
                onValueChange(v)
            }
        },
        keyboardType = KeyboardType.Decimal,
        unit = unit,
    )
}

@Composable
fun SimpleTextField(
    value: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChange: (String) -> Unit,
    borderColor: Color = Color.Transparent,
    keyboardType: KeyboardType = KeyboardType.Text,
    unit: @Composable () -> Unit
) {
    val customTextSelectionColors = TextSelectionColors(
        handleColor = Blue,
        backgroundColor = Blue
    )
    Row(
        modifier = modifier
            .height(28.dp)
            .widthIn(100.dp, 200.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(GrayLightBG)
            .border(BorderStroke(1.dp, borderColor), shape = RoundedCornerShape(4.dp))
            .padding(6.dp, 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalTextSelectionColors provides customTextSelectionColors) {
                BasicTextField(
                    enabled = enabled,
                    value = value,
//                    modifier = Modifier.height(28.dp),
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 14.sp,
                        color = WhiteFont
                    ),
                    cursorBrush = SolidColor(Blue),
                    onValueChange = onValueChange,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                )
            }
        }
        Box(
            modifier = Modifier.size(56.dp, 28.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            unit.invoke()
        }
    }
}

package io.jrzlab.common.methods.settings

import androidx.compose.runtime.Composable
import io.jrzlab.common.components.KeyValueFloatField

@Composable
fun SettingSamplingHz(onValueChange: (Float) -> Unit) {
    KeyValueFloatField(
        label = "采样率",
        unit = "Hz",
        onValueChange = onValueChange
    )
}

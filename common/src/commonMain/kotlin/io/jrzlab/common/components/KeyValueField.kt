package io.jrzlab.common.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.Switch
import androidx.compose.material.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.jrzlab.common.Blue

@Composable
fun KeyValueIntField(
    label: String,
    enabled: Boolean = true,
    unit: String,
    initialValue: Int = 0,
    min: Int = Int.MIN_VALUE,
    max: Int = Int.MAX_VALUE,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SimpleText(label)
        SimpleIntegerField(
            enabled = enabled,
            initialValue = initialValue,
            min = min,
            max = max,
            onValueChange = onValueChange,
        ) { SimpleText(unit) }
    }
}


@Composable
fun KeyValueFloatField(
    label: String,
    enabled: Boolean = true,
    error: Boolean = false,
    unit: String,
    initialValue: Float = 0f,
    min: Float = Float.MIN_VALUE,
    max: Float = Float.MAX_VALUE,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SimpleText(label)
        SimpleFloatField(
            enabled = enabled,
            error = error,
            initialValue = initialValue,
            min = min,
            max = max,
            onValueChange = onValueChange,
        ) { SimpleText(unit) }
    }
}

@Composable
fun KeyValueSwitchField(
    label: String,
    initialValue: Boolean = false,
    onValueChange: (Boolean) -> Unit
) {
    var checked by remember { mutableStateOf(initialValue) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SimpleText(label)
        Switch(
            checked = checked,
            onCheckedChange = {
                checked = it
                onValueChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Blue
            )
        )
    }
}

@Composable
fun KeyValueImmutableField(
    label: String,
    unit: String,
    initialValue: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SimpleText(label)
        SimpleTextField(
            value = initialValue,
            enabled = false,
            onValueChange = {},
        ) { SimpleText(unit) }
    }
}

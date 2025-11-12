package io.jrzlab.common.components

import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp

@Composable
fun SimpleText(text: String) {
    Text(text = text, fontSize = 12.sp)
}

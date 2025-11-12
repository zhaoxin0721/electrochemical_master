package io.jrzlab.common.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.jrzlab.common.Blue
import io.jrzlab.common.Gray

data class SelectOption(
    val title: String,
    val subTitle: String,
    val value: Int,
)

@Composable
fun SingleSelector(
    modifier: Modifier = Modifier,
    options: MutableList<SelectOption>,
    selected: Int,
    onSelected: (Int) -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.map {
            OutlinedButton(
                modifier = Modifier.size(48.dp, 40.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    backgroundColor = if (it.value == selected) Blue else Gray,
                    contentColor = Color.White,
                ),
                contentPadding = PaddingValues(0.dp),
                onClick = {
                    onSelected(it.value)
                }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(it.title, fontSize = 12.sp)
                    Text(it.subTitle, fontSize = 10.sp)
                }
            }
        }
    }
}

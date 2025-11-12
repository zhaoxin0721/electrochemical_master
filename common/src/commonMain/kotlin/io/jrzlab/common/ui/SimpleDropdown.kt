package io.jrzlab.common.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.jrzlab.common.Blue
import io.jrzlab.common.WhiteFont

@Composable
fun SimpleDropdown(
    value: String,
    items: List<Pair<String, Any>>,
    textAlign: TextAlign? = TextAlign.Right,
    maxWidth: Dp = 120.dp,
    onSelected: (Pair<String, Any>) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            modifier = Modifier.height(28.dp).widthIn(maxWidth),
            contentPadding = PaddingValues(12.dp, 0.dp, 0.dp, 0.dp),
            onClick = {
                expanded = !expanded
            },
            colors = ButtonDefaults.buttonColors(
                contentColor = WhiteFont,
                backgroundColor = Blue,
            )
        ) {
            Text(
                value,
                modifier = Modifier.widthIn(maxWidth),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "")
        }
        DropdownMenu(//modifier = Modifier.fillMaxWidth(),
            expanded = expanded,
//            focusable = false,
            onDismissRequest = {
                expanded = false
            }) {
            for (item in items) {
                DropdownMenuItem(
                    modifier = Modifier.height(36.dp),
                    onClick = {
                        expanded = false
                        onSelected(item)
                    }) {
                    Text(
                        item.first,
                        fontSize = 14.sp,
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

package io.cbci.common.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.jrzlab.common.WhiteFont

@Composable
fun IconV3(
    imageVector: ImageVector,
    onClick: () -> Unit,
    backgroundColor: Color,
    showIcon: Boolean
) {
    OutlinedButton(
        modifier = Modifier.size(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = Color.Transparent,
            backgroundColor = backgroundColor,
        ),
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick
    ) {
        if (showIcon)
            Icon(
                modifier = Modifier.size(10.dp),
                imageVector = imageVector,
                contentDescription = "BCI",
                tint = Color(0, 0, 0, 0xDD),
            )
    }
}

@Composable
fun SidebarIcon(
    active: Boolean? = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    OutlinedButton(
        modifier = Modifier.size(40.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = WhiteFont,
            backgroundColor = if (active!!) Color(75,79,86,255) else Color.Transparent,
        ),
        border = BorderStroke(0.dp, Color.Transparent),
        contentPadding = PaddingValues(0.dp),
        onClick = onClick
    ) {
        content.invoke()
    }
}

//@Preview
//@Composable
//fun test() {
//    SidebarIcon(imageVector = Octicons.Pulse16, onClick = {})
//}
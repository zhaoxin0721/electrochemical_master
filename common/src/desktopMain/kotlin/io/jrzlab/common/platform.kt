package io.jrzlab.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import java.awt.Toolkit

actual fun getPlatformName(): String {
    return "Desktop"
}

actual fun getScreenSize(): DpSize {
    val dimension = Toolkit.getDefaultToolkit().screenSize
    return DpSize(dimension.width.dp, dimension.height.dp)
}

@Composable
actual fun GraphContainer(content: @Composable (DpSize) -> Unit) {
    content.invoke(DpSize(700.dp, 600.dp))
}

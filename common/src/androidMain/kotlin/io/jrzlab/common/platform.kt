package io.jrzlab.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

actual fun getPlatformName(): String {
    return "Android"
}

actual fun getScreenSize(): DpSize {
    return DpSize(0.dp, 0.dp)
}

@Composable
actual fun GraphContainer(content: @Composable (DpSize) -> Unit) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val screenWidth = configuration.screenWidthDp.dp
    content.invoke(DpSize(screenWidth / 2, screenHeight * 0.8f))
}

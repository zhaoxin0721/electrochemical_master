package io.jrzlab.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize

expect fun getPlatformName(): String

expect fun getScreenSize(): DpSize

@Composable
expect fun GraphContainer(content : @Composable ((DpSize) -> Unit))

package io.jrzlab.android.ui

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.jrzlab.android.MainActivity
import io.jrzlab.common.App
import io.jrzlab.common.AppContext
import io.jrzlab.common.device.Scanner
import io.jrzlab.common.themeColors

@Composable
fun AndroidApp(context: Application) {
    val context = AppContext(
        rootFilePath = MainActivity.RECORDING_DIR,
        bleScanner = Scanner(context = context)
    )
    MaterialTheme(colors = themeColors()) {
        Surface(
            modifier = Modifier, color = MaterialTheme.colors.background
        ) {
            Column {
                App(context = context)
            }
        }
    }
}
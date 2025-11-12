import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import io.cbci.common.BCIWindow
import io.cbci.common.rememberBCIWindowState
import io.jrzlab.common.App
import io.jrzlab.common.AppContext
import io.jrzlab.common.device.Scanner


fun main() = application {
    val state = rememberBCIWindowState("main", visible = true)
    state.position = WindowPosition(Alignment.Center)
    state.size = DpSize(1200.dp, 800.dp)
    val context = AppContext(
        rootFilePath = ".", // TODO: need a path here.
        bleScanner = Scanner()
    )
    BCIWindow(
        title = "Electrochemical Workstation © JrzLab.",
        state = state,
        onCloseRequest = ::exitApplication,
        alwaysOnTop = false
    ) {
        App(context)
    }
}

package app.p3rl

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/** Desktop window sized like a phone, for quick previews while developing. */
fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "P3RL", state = rememberWindowState(width = 390.dp, height = 844.dp)) {
        App()
    }
}

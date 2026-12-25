package com.ezeyway.app

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Ezeyway",
        state = rememberWindowState(width = 1120.dp, height = 740.dp)
    ) {
        EzeywayApp()
    }
}

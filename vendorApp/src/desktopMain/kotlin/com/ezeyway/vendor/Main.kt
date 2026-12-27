package com.ezeyway.vendor

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Ezeyway Vendor",
        state = rememberWindowState(width = 430.dp, height = 840.dp)
    ) {
        VendorApp()
    }
}

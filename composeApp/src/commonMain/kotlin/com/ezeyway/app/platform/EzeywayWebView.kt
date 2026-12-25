package com.ezeyway.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Platform-native WebView hosting the previous Ezeyway React web application URL
 * on Android (android.webkit.WebView), iOS (WKWebView), and Desktop (launcher/pane).
 */
@Composable
expect fun EzeywayWebView(
    url: String,
    modifier: Modifier = Modifier
)

package com.ezeyway.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKWebView

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun EzeywayWebView(
    url: String,
    modifier: Modifier
) {
    UIKitView(
        modifier = modifier,
        factory = {
            WKWebView().apply {
                NSURL.URLWithString(url)?.let { nsUrl ->
                    loadRequest(NSURLRequest.requestWithURL(nsUrl))
                }
            }
        },
        update = { webView ->
            NSURL.URLWithString(url)?.let { nsUrl ->
                if (webView.URL?.absoluteString != url) {
                    webView.loadRequest(NSURLRequest.requestWithURL(nsUrl))
                }
            }
        }
    )
}

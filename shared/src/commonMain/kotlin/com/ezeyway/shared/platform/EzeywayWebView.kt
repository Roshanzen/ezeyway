package com.ezeyway.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun EzeywayWebView(
    url: String,
    modifier: Modifier = Modifier
)

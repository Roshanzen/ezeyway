package com.ezeyway.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.theme.EzeywayTheme
import com.ezeyway.shared.ui.components.EzeywayHeaderLogo
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class HeaderLayoutVerifyTest {
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun renderHeaderAcrossWidthsAndThemes() {
        val outDir = File("C:/Users/acer/.gemini/antigravity/brain/c653d351-5df0-411f-82c0-bb9576590ff2/scratch")
        outDir.mkdirs()

        val widths = listOf(360, 390, 412, 640)
        for (isDark in listOf(false, true)) {
            for (w in widths) {
                val scene = ImageComposeScene(width = w, height = 72) {
                    EzeywayTheme(darkMode = isDark) {
                        HeaderPreview(isDark = isDark, isCompact = w < 380)
                    }
                }
                val img = scene.render()
                val data = img.encodeToData() ?: error("Failed to encode PNG")
                val mode = if (isDark) "dark" else "light"
                val file = File(outDir, "header_${mode}_${w}dp.png")
                file.writeBytes(data.bytes)
                assertTrue(file.length() > 500, "Screenshot ${file.name} should not be empty")
                scene.close()
            }
        }
    }

    @Composable
    private fun HeaderPreview(isDark: Boolean, isCompact: Boolean) {
        val headerBg = if (isDark) EzeywayColors.DarkCard else Color.White
        val iconTint = if (isDark) Color.White else Color(0xFF374151)
        Surface(color = headerBg, contentColor = iconTint) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EzeywayHeaderLogo(isDark = isDark, isCompact = isCompact, onClick = {})
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                        }
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                        }
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-10).dp, y = 10.dp)
                                    .clip(CircleShape)
                                    .background(EzeywayColors.Accent)
                                    .border(1.5.dp, headerBg, CircleShape)
                            )
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = if (isDark) EzeywayColors.DarkOutlineVariant else Color(0xFFE5E7EB)
                )
            }
        }
    }
}

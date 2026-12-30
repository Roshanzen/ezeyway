package com.ezeyway.shared.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.theme.EzeywayColors

@Suppress("UNUSED_PARAMETER")
@Composable
fun EzeywayHeaderLogo(
    isDark: Boolean,
    isCompact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = ezeywayPhotoPainter("ezeyway_logo_icon"),
            contentDescription = "EZEYWAY",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = "EZEYWAY",
            color = EzeywayColors.BrandPurple,
            fontSize = if (isCompact) 18.sp else 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun EzeywayContextualHeader(
    title: String,
    onBack: () -> Unit,
    rightBadge: String? = null,
    headerColor: Color = EzeywayColors.BrandPurple
) {
    val isDark = MaterialTheme.colorScheme.background == EzeywayColors.DarkSurface
    val barBg = if (isDark) EzeywayColors.DarkCard else Color.White
    val titleColor = if (isDark) EzeywayColors.DarkOnSurface else EzeywayColors.OnSurfaceLight
    val circleBtnBg = if (isDark) EzeywayColors.DarkOutlineVariant else EzeywayColors.SurfaceLowLight
    val badgeBg = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight
    val badgeFg = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
    val dividerColor = if (isDark) EzeywayColors.DarkOutlineVariant else EzeywayColors.OutlineVariantLight

    Surface(color = barBg, contentColor = titleColor) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(circleBtnBg)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = titleColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = title,
                    color = titleColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (rightBadge != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeBg
                    ) {
                        Text(
                            text = rightBadge,
                            color = badgeFg,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }
    }
}

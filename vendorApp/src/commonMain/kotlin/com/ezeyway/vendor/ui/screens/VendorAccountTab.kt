@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.vendor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.*
import com.ezeyway.shared.platform.NativeMapPin
import com.ezeyway.shared.platform.RealStreetMapView
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.vendor.ui.components.VendorShell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun VendorAccountTabContent(
    store: EzeywayStore,
    state: AppState,
    draftStoreName: String,
    isDark: Boolean,
    isNepali: Boolean,
    cardBg: Color,
    borderColor: Color,
    primaryText: Color,
    mutedText: Color,
    brandAccent: Color,
    brandButton: Color
) {
                    // Grouped Account & App Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            VendorAccountRow(
                                icon = Icons.Outlined.Storefront,
                                iconTint = brandAccent,
                                title = "Manage Owned Storefronts",
                                subtitle = "Switch active store · ${draftStoreName.ifBlank { "My Store" }}",
                                titleColor = primaryText,
                                subtitleColor = mutedText,
                                onClick = { store.navigate(ScreenId.BIZ_MARKETS) }
                            )

                            VendorAccountRow(
                                icon = Icons.Outlined.DarkMode,
                                iconTint = brandAccent,
                                title = "Dark Mode",
                                subtitle = "Switch between light & dark merchant surfaces",
                                titleColor = primaryText,
                                subtitleColor = mutedText,
                                trailing = {
                                    Switch(
                                        checked = state.darkMode,
                                        onCheckedChange = { store.toggleDarkMode() },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = brandButton,
                                            uncheckedThumbColor = Color.White,
                                            uncheckedTrackColor = borderColor,
                                            uncheckedBorderColor = Color.Transparent
                                        )
                                    )
                                },
                                onClick = { store.toggleDarkMode() }
                            )

                            VendorAccountRow(
                                icon = Icons.Outlined.Language,
                                iconTint = brandAccent,
                                title = "Language",
                                subtitle = "Choose interface language",
                                titleColor = primaryText,
                                subtitleColor = mutedText,
                                trailing = {
                                    VendorCompactEnNpSwitch(
                                        isNepali = isNepali,
                                        activeColor = brandAccent,
                                        inactiveColor = mutedText,
                                        trackColor = brandButton,
                                        onToggle = { nextNepali ->
                                            store.setLanguageRegion(
                                                if (nextNepali) "नेपाली (Nepali)" else "English (Nepal)"
                                            )
                                        }
                                    )
                                },
                                onClick = {
                                    store.setLanguageRegion(
                                        if (!isNepali) "नेपाली (Nepali)" else "English (Nepal)"
                                    )
                                }
                            )
                        }
                    }

                    // Standalone Sign Out Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { store.signOut() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                                contentDescription = "Sign Out",
                                tint = brandAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Sign Out",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp,
                                color = primaryText,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
}

@Composable
internal fun VendorAccountRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    titleColor: Color,
    subtitleColor: Color,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = subtitleColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun VendorCompactEnNpSwitch(
    isNepali: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    trackColor: Color,
    onToggle: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "EN",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (!isNepali) activeColor else inactiveColor,
            modifier = Modifier.clickable { onToggle(false) }
        )
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
                .clickable { onToggle(!isNepali) }
                .padding(2.dp),
            contentAlignment = if (isNepali) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
        Text(
            text = "NP",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isNepali) activeColor else inactiveColor,
            modifier = Modifier.clickable { onToggle(true) }
        )
    }
}


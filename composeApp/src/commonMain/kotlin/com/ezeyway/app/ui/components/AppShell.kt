package com.ezeyway.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.app.model.ScreenId
import com.ezeyway.app.model.UserRole
import com.ezeyway.app.state.EzeywayStore
import com.ezeyway.app.theme.EzeywayColors

private data class NavTab(
    val id: ScreenId,
    val label: String,
    val icon: ImageVector,
    val onClick: (() -> Unit)? = null
)

@Composable
fun EzeywayShell(
    store: EzeywayStore,
    activeTab: ScreenId,
    onOpenScanner: () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    val state = store.state
    val isBusiness = state.role == UserRole.BUSINESS

    val tabs = if (isBusiness) {
        listOf(
            NavTab(ScreenId.BIZ_MARKETS, "Markets", Icons.Filled.Storefront),
            NavTab(ScreenId.BIZ_STUDIO, "Templates", Icons.Filled.DashboardCustomize),
            NavTab(ScreenId.BIZ_OFFERS, "Offers", Icons.Filled.LocalOffer),
            NavTab(ScreenId.BIZ_INSIGHTS, "Insights", Icons.Filled.BarChart)
        )
    } else {
        listOf(
            NavTab(ScreenId.USER_FEED, "Feed", Icons.Filled.DynamicFeed),
            NavTab(ScreenId.USER_MARKETS, "Markets", Icons.Filled.Storefront),
            NavTab(ScreenId.QR_REVIEW, "Scan QR", Icons.Filled.QrCodeScanner, onClick = onOpenScanner),
            NavTab(ScreenId.USER_PROFILE, "Profile", Icons.Filled.Person)
        )
    }

    Scaffold(
        topBar = {
            Surface(color = EzeywayColors.BrandPurple, contentColor = Color.White) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(64.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "EZEYWAY",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        letterSpacing = 1.sp,
                        modifier = Modifier.clickable {
                            store.navigate(if (isBusiness) ScreenId.BIZ_MARKETS else ScreenId.USER_FEED)
                        }
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Role switcher pill matching web header
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.25f))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RolePillButton(
                                label = "User",
                                selected = !isBusiness,
                                onClick = { store.setRole(UserRole.USER) }
                            )
                            RolePillButton(
                                label = "Business",
                                selected = isBusiness,
                                onClick = { store.setRole(UserRole.BUSINESS) }
                            )
                        }

                        // Toggle between Native Compose UI and Previous WebView
                        IconButton(
                            onClick = { store.toggleWebViewMode() },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.webViewMode) Color.White else Color.White.copy(alpha = 0.16f)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = "Toggle WebView",
                                tint = if (state.webViewMode) EzeywayColors.BrandPurple else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                if (isBusiness) store.navigate(ScreenId.BIZ_QR_POSTER) else onOpenScanner()
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = if (isBusiness) Icons.Filled.QrCode2 else Icons.Filled.QrCodeScanner,
                                contentDescription = "QR Action",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!state.webViewMode) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    tabs.forEach { tab ->
                        val active = activeTab == tab.id
                        NavigationBarItem(
                            selected = active,
                            onClick = { tab.onClick?.invoke() ?: store.navigate(tab.id) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    }
                }
            }
        },
        content = content
    )
}

@Composable
private fun RolePillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) EzeywayColors.BrandPurple else Color.White.copy(alpha = 0.85f)
        )
    }
}

@Composable
fun EzeywayContextualHeader(
    title: String,
    onBack: () -> Unit,
    rightBadge: String? = null
) {
    Surface(color = EzeywayColors.BrandPurple, contentColor = Color.White) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (rightBadge != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = rightBadge,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

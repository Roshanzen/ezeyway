package com.ezeyway.user.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun LazyListScope.accountMenuSections(
    cardBg: Color,
    dividerColor: Color,
    titleColor: Color,
    subtitleColor: Color,
    iconTint: Color,
    isDark: Boolean,
    isNepali: Boolean,
    savedOffersCount: Int,
    loyaltyRewardTitle: String,
    loyaltyStamps: Int,
    loyaltyGoal: Int,
    userAreaLabel: String,
    userRadiusKm: Int,
    dealAlertsEnabled: Boolean,
    onDealAlertsChange: (Boolean) -> Unit,
    onOpenClaimedQr: () -> Unit,
    onOpenLoyalty: () -> Unit,
    onOpenSavedOffers: () -> Unit,
    onOpenNearby: () -> Unit,
    onOpenLocationRadius: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onSetLanguageRegion: (String) -> Unit,
    onShowToast: (String) -> Unit,
    onOpenRateApp: () -> Unit,
    onSignOut: () -> Unit
) {
            // Section 1 Card: Activity & Rewards
            item {
                AccountGroupCard(cardBg = cardBg, borderColor = dividerColor) {
                    AccountMenuRow(
                        icon = Icons.Outlined.ConfirmationNumber,
                        iconTint = iconTint,
                        title = "Claimed QR History",
                        subtitle = "View active & redeemed deal vouchers",
                        titleColor = titleColor,
                        subtitleColor = subtitleColor,
                        onClick = { onOpenClaimedQr() }
                    )
                    AccountRowSpacer()
                    AccountMenuRow(
                        icon = Icons.Outlined.Loyalty,
                        iconTint = iconTint,
                        title = "Loyalty Stamp Card",
                        subtitle = "${loyaltyRewardTitle} · ${loyaltyStamps}/${loyaltyGoal} stamps",
                        titleColor = titleColor,
                        subtitleColor = subtitleColor,
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isDark) Color(0xFF312E81) else AccountPurpleSoft
                                ) {
                                    Text(
                                        text = "${loyaltyStamps}/${loyaltyGoal}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = iconTint,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = subtitleColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        onClick = { onOpenLoyalty() }
                    )
                    AccountRowSpacer()
                    AccountMenuRow(
                        icon = Icons.Outlined.BookmarkBorder,
                        iconTint = iconTint,
                        title = "Saved Offers",
                        subtitle = "Manage your bookmarked local deals ($savedOffersCount saved)",
                        titleColor = titleColor,
                        subtitleColor = subtitleColor,
                        onClick = { onOpenSavedOffers() }
                    )
                }
            }

            // Section 2: Discovery & Nearby
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Discovery & Nearby",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp,
                        color = titleColor,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    AccountGroupCard(cardBg = cardBg, borderColor = dividerColor) {
                        AccountMenuRow(
                            icon = Icons.Outlined.Explore,
                            iconTint = iconTint,
                            title = "Nearby Stores Map",
                            subtitle = "Explore open stores & flash reels near you",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            onClick = { onOpenNearby() }
                        )
                        AccountRowSpacer()
                        AccountMenuRow(
                            icon = Icons.Outlined.LocationOn,
                            iconTint = iconTint,
                            title = "Location & Radius",
                            subtitle = "$userAreaLabel · Within ${userRadiusKm} km",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            onClick = { onOpenLocationRadius() }
                        )
                    }
                }
            }

            // Section 3: Preferences & Settings
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Preferences & Settings",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp,
                        color = titleColor,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    AccountGroupCard(cardBg = cardBg, borderColor = dividerColor) {
                        AccountMenuRow(
                            icon = Icons.Outlined.DarkMode,
                            iconTint = iconTint,
                            title = "Dark Mode",
                            subtitle = "Switch between light & midnight surfaces",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            trailing = {
                                Switch(
                                    checked = isDark,
                                    onCheckedChange = { onToggleDarkMode() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = AccountPurple,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = Color(0xFFD1D5DB),
                                        uncheckedBorderColor = Color.Transparent
                                    )
                                )
                            },
                            onClick = { onToggleDarkMode() }
                        )
                        AccountRowSpacer()
                        AccountMenuRow(
                            icon = Icons.Outlined.Language,
                            iconTint = iconTint,
                            title = "Language",
                            subtitle = "Choose your preferred language",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            trailing = {
                                CompactEnNpPillSwitch(
                                    isNepali = isNepali,
                                    isDark = isDark,
                                    onToggle = { nextNepali ->
                                        onSetLanguageRegion(
                                            if (nextNepali) "नेपाली (Nepali)" else "English (Nepal)"
                                        )
                                    }
                                )
                            },
                            onClick = {
                                onSetLanguageRegion(
                                    if (!isNepali) "नेपाली (Nepali)" else "English (Nepal)"
                                )
                            }
                        )
                        AccountRowSpacer()
                        AccountMenuRow(
                            icon = Icons.Outlined.NotificationsActive,
                            iconTint = iconTint,
                            title = "Deal Alerts & Notifications",
                            subtitle = "Manage flash drop alerts & reminders",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            trailing = {
                                Switch(
                                    checked = dealAlertsEnabled,
                                    onCheckedChange = { enabled ->
                                        onDealAlertsChange(enabled)
                                        onShowToast(
                                            if (enabled) "Flash deal alerts enabled"
                                            else "Flash deal alerts muted"
                                        )
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = AccountPurple,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = Color(0xFFD1D5DB),
                                        uncheckedBorderColor = Color.Transparent
                                    )
                                )
                            },
                            onClick = {
                                onDealAlertsChange(!dealAlertsEnabled)
                                onShowToast(
                                    if (dealAlertsEnabled) "Flash deal alerts enabled"
                                    else "Flash deal alerts muted"
                                )
                            }
                        )
                        AccountRowSpacer()
                        AccountMenuRow(
                            icon = Icons.Outlined.StarOutline,
                            iconTint = iconTint,
                            title = "Rate App",
                            subtitle = "Share your Ezeyway experience",
                            titleColor = titleColor,
                            subtitleColor = subtitleColor,
                            onClick = { onOpenRateApp() }
                        )
                    }
                }
            }

            // Bottom Standalone Logout Card
            item {
                AccountGroupCard(cardBg = cardBg, borderColor = dividerColor) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSignOut() }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                            contentDescription = "Logout",
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Logout",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = subtitleColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

}

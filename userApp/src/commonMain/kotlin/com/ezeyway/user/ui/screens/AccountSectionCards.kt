@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.UserProfile
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.theme.EzeywayColors

internal val AccountPurple = EzeywayColors.BrandPurple
internal val AccountPurpleSoft = EzeywayColors.SecondaryContainerLight
internal val AccountSubtitleLight = Color(0xFF6B7280)

@Composable
internal fun ProfileHeaderCard(
    user: UserProfile,
    userAreaLabel: String,
    isDark: Boolean,
    cardBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    iconTint: Color,
    dividerColor: Color,
    onOpenPhotoOptions: () -> Unit,
    onOpenEditProfile: () -> Unit
) {
                val displayName = user.name.takeIf { it.isNotBlank() && !it.startsWith("+") } ?: "Add your name"
                val cleanPhoneDigits = user.phone.filter { it.isDigit() }.let {
                    if (it.startsWith("977") && it.length > 10) it.removePrefix("977") else it
                }
                val formattedPhone = "${user.countryCode.ifBlank { "+977" }} ${cleanPhoneDigits.ifBlank { user.phone }}"
                val handlePart = user.handle.takeIf { it.isNotBlank() && !it.startsWith("@977") } ?: formattedPhone
                val locationPart = userAreaLabel.ifBlank { user.district }

                AccountGroupCard(cardBg = cardBg, borderColor = dividerColor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clickable { onOpenPhotoOptions() }
                        ) {
                            val avatarUrl = user.avatarUrl?.takeIf { it.isNotBlank() }
                            if (avatarUrl != null) {
                                StorePhotoImage(
                                    imageRef = avatarUrl,
                                    fallbackKey = "",
                                    contentDescription = displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .border(2.dp, AccountPurple, CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(AccountPurple),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = user.initials(),
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(AccountPurple)
                                    .border(1.5.dp, cardBg, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = "Edit profile photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onOpenEditProfile()
                                },
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = displayName,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 20.sp,
                                    color = titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit name",
                                    tint = iconTint,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "$handlePart · $locationPart",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formattedPhone,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (user.verified) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDark) Color(0x3315803D) else Color(0xFFDCFCE7)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D))
                                    )
                                    Text(
                                        text = "Verified",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

@Composable
internal fun SummaryStatPill(
    text: String,
    isDark: Boolean,
    cardBg: Color,
    accentColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color.White else accentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
internal fun AccountGroupCard(
    cardBg: Color,
    borderColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
internal fun AccountRowSpacer() {
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
internal fun AccountMenuRow(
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
internal fun CompactEnNpPillSwitch(
    isNepali: Boolean,
    isDark: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val activeColor = if (isDark) EzeywayColors.DarkPrimary else AccountPurple
    val inactiveColor = if (isDark) Color(0xFF94A3B8) else AccountSubtitleLight
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "EN",
            fontSize = 11.sp,
            fontWeight = if (!isNepali) FontWeight.Bold else FontWeight.Medium,
            color = if (!isNepali) activeColor else inactiveColor,
            modifier = Modifier.clickable { onToggle(false) }
        )
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(50))
                .background(AccountPurple)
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
            fontSize = 11.sp,
            fontWeight = if (isNepali) FontWeight.Bold else FontWeight.Medium,
            color = if (isNepali) activeColor else inactiveColor,
            modifier = Modifier.clickable { onToggle(true) }
        )
    }
}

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
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.vendor.ui.components.VendorShell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun VendorMediaPickerSheet(
    activeMediaPicker: String,
    logoUrl: String?,
    coverImageUrl: String?,
    initials: String,
    logoPresets: List<MediaPreset>,
    coverPresets: List<MediaPreset>,
    cardBg: Color,
    borderColor: Color,
    primaryText: Color,
    mutedText: Color,
    brandAccent: Color,
    brandButton: Color,
    softTint: Color,
    onPickLogoFromDevice: () -> Unit,
    onPickCoverFromDevice: () -> Unit,
    onSelectLogoPreset: (String?) -> Unit,
    onSelectCoverPreset: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val isCover = activeMediaPicker == "cover"
        val presets = if (isCover) coverPresets else logoPresets
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onDismiss() },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = cardBg,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(borderColor)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isCover) "Store Cover Banner" else "Store Logo",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = primaryText
                )

                Button(
                    onClick = { if (isCover) onPickCoverFromDevice() else onPickLogoFromDevice() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = brandButton,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Choose Photo from Device", fontWeight = FontWeight.Bold)
                }

                Text(
                    text = "Or select a storefront preset:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = mutedText
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(presets, key = { it.key }) { preset ->
                        val active = (if (isCover) coverImageUrl else logoUrl) == preset.key
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .width(84.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) brandAccent else borderColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (isCover) onSelectCoverPreset(preset.key) else onSelectLogoPreset(preset.key)
                                    onDismiss()
                                }
                                .padding(6.dp)
                        ) {
                            StorePhotoImage(
                                imageRef = preset.key,
                                fallbackKey = preset.key,
                                contentDescription = preset.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = preset.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if (isCover) onSelectCoverPreset(null) else onSelectLogoPreset(null)
                            onDismiss()
                        }
                    ) {
                        Text(
                            text = if (isCover) "Remove Cover" else "Use Initials (${initials})",
                            color = VendorColors.ErrorRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(onClick = { onDismiss() }) {
                        Text("Close", color = brandAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
}


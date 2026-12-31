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
import com.ezeyway.shared.location.formatLatLng
import com.ezeyway.shared.location.inferKathmanduArea
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.vendor.ui.components.VendorShell
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun VendorLocationTabContent(
    store: EzeywayStore,
    scope: CoroutineScope,
    locationProvider: com.ezeyway.shared.platform.LocationProvider,
    storeName: String,
    latitude: Double?,
    longitude: Double?,
    locality: String,
    district: String,
    landmark: String,
    openingHours: String,
    showReachRing: Boolean,
    isDark: Boolean,
    cardBg: Color,
    borderColor: Color,
    primaryText: Color,
    mutedText: Color,
    brandAccent: Color,
    brandButton: Color,
    softTint: Color,
    fieldColors: TextFieldColors,
    onCoordinatesChange: (Double, Double) -> Unit,
    onClearCoordinates: () -> Unit,
    onShowReachRingChange: (Boolean) -> Unit,
    onLocalityChange: (String) -> Unit,
    onDistrictChange: (String) -> Unit,
    onLandmarkChange: (String) -> Unit,
    onOpeningHoursChange: (String) -> Unit
) {
    var fetchingGps by remember { mutableStateOf(false) }
                    // Card 1: Interactive GPS Map Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Store GPS Location",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    color = primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (!fetchingGps) {
                                            fetchingGps = true
                                            scope.launch {
                                                val res = locationProvider.fetchCurrentLocation()
                                                fetchingGps = false
                                                res.onSuccess { geo ->
                                                    onCoordinatesChange(geo.latitude, geo.longitude)
                                                    onLocalityChange(geo.locality)
                                                    onDistrictChange(geo.district)
                                                    store.showToast("Pinned ${geo.locality} (${geo.sourceLabel})")
                                                }.onFailure { err ->
                                                    store.showToast(err.message ?: "Unable to get GPS location")
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = brandButton,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    if (fetchingGps) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.MyLocation,
                                            contentDescription = "Use Current GPS",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Use Current GPS",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            OyoPasalMapLocator(
                                latitude = latitude,
                                longitude = longitude,
                                locality = locality,
                                showReachRing = showReachRing,
                                borderColor = borderColor,
                                onAdjustCoordinates = { newLat, newLng ->
                                    onCoordinatesChange(newLat, newLng)
                                    val (inferredLocality, inferredDistrict) = inferKathmanduArea(newLat, newLng)
                                    onLocalityChange(inferredLocality)
                                    onDistrictChange(inferredDistrict)
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = softTint
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PinDrop,
                                            contentDescription = null,
                                            tint = brandAccent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = formatLatLng(latitude, longitude),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = brandAccent
                                        )
                                    }
                                }
                                if (latitude != null && longitude != null) {
                                    Text(
                                        text = "Clear Pin",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VendorColors.ErrorRed,
                                        modifier = Modifier.clickable {
                                            onClearCoordinates()
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "3 km Customer Reach Ring",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = primaryText,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = showReachRing,
                                    onCheckedChange = { onShowReachRingChange(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = brandButton,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = borderColor,
                                        uncheckedBorderColor = Color.Transparent
                                    )
                                )
                            }
                        }
                    }

                    // Card 2: Address & Operating Hours
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Address & Operating Hours",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp,
                                color = primaryText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = locality,
                                    onValueChange = { onLocalityChange(it) },
                                    label = { Text("Locality / Area") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = district,
                                    onValueChange = { onDistrictChange(it) },
                                    label = { Text("District") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = landmark,
                                onValueChange = { onLandmarkChange(it) },
                                label = { Text("Street / Landmark / Floor") },
                                placeholder = { Text("e.g. Ground Floor, Main Chowk") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = openingHours,
                                onValueChange = { onOpeningHoursChange(it) },
                                label = { Text("Opening Hours") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
}

@Composable
internal fun OyoPasalMapLocator(
    latitude: Double?,
    longitude: Double?,
    locality: String,
    showReachRing: Boolean,
    borderColor: Color,
    onAdjustCoordinates: (Double, Double) -> Unit
) {
    val activeLat = latitude ?: 27.7154
    val activeLng = longitude ?: 85.3123

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(206.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
    ) {
        RealStreetMapView(
            centerLat = activeLat,
            centerLng = activeLng,
            zoom = 17,
            draggablePinLat = activeLat,
            draggablePinLng = activeLng,
            draggablePinLabel = if (latitude != null) locality.ifBlank { "Shop Pin" } else "Tap or drag shop pin",
            radiusMeters = if (showReachRing && latitude != null && longitude != null) 3000.0 else null,
            onPinDraggedOrTapped = { newLat, newLng ->
                onAdjustCoordinates(newLat, newLng)
            },
            modifier = Modifier.fillMaxSize()
        )

        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = "Tap or drag map to move storefront pin",
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 10.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

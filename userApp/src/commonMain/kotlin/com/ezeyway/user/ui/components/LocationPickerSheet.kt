@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.user.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.location.*
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.EzeywayColors
import kotlinx.coroutines.launch

@Composable
fun LocationPickerSheet(
    store: EzeywayStore,
    onDismiss: () -> Unit
) {
    val state = store.state
    val isDark = state.darkMode
    val scope = rememberCoroutineScope()
    val locationProvider = rememberLocationProvider()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var searchQuery by remember { mutableStateOf("") }
    var draftLat by remember(state.userLatitude) { mutableStateOf(state.userLatitude) }
    var draftLng by remember(state.userLongitude) { mutableStateOf(state.userLongitude) }
    val inferredArea = remember(draftLat, draftLng) { inferKathmanduArea(draftLat, draftLng) }
    var fetchingGps by remember { mutableStateOf(false) }

    val matchingPlaces = remember(searchQuery) { searchNepalPlaces(searchQuery).take(5) }

    val pulseTransition = rememberInfiniteTransition(label = "GpsPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "GpsPulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "GpsPulseAlpha"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (isDark) EzeywayColors.DarkCard else Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Discovering Near",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Pin your street or search any area in Nepal",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // 1. "Use Current GPS Location" button with live pulsing accuracy indicator
            Button(
                onClick = {
                    if (!fetchingGps) {
                        fetchingGps = true
                        scope.launch {
                            val result = locationProvider.fetchCurrentLocation()
                            fetchingGps = false
                            result.onSuccess { geo ->
                                draftLat = geo.latitude
                                draftLng = geo.longitude
                                store.updateUserCoordinates(
                                    latitude = geo.latitude,
                                    longitude = geo.longitude,
                                    locality = geo.locality,
                                    district = geo.district,
                                    fromGps = true,
                                    accuracyMeters = 14
                                )
                                onDismiss()
                            }.onFailure { err ->
                                store.applyDefaultKathmanduFallback(
                                    err.message ?: "GPS unavailable — showing Kathmandu Valley"
                                )
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EzeywayColors.BrandPurple,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(EzeywayColors.OpenDotGreen.copy(alpha = pulseAlpha))
                    )
                    if (fetchingGps) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(EzeywayColors.OpenDotGreen)
                                .border(1.5.dp, Color.White, CircleShape)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (fetchingGps) "Locking GPS..." else "Use Current GPS Location",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                if (!fetchingGps && state.locationAccuracyMeters != null) {
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.2f)) {
                        Text(
                            text = "±${state.locationAccuracyMeters}m",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // 2. Nepal Place Search Autocomplete (country:np)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ward, tole, or city (Nepal)...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = EzeywayColors.BrandPurple) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.SecondaryContainerLight,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = "NP",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EzeywayColors.BrandPurple,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (searchQuery.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    matchingPlaces.forEach { place ->
                        val distLabel = formatHumanDistance(
                            calculateDistanceKm(state.userLatitude, state.userLongitude, place.latitude, place.longitude)
                        )
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    store.updateUserCoordinates(
                                        latitude = place.latitude,
                                        longitude = place.longitude,
                                        locality = place.areaName,
                                        district = place.city,
                                        fromGps = false
                                    )
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = EzeywayColors.BrandPurple, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(place.displayLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${formatLatLng(place.latitude, place.longitude)} · $distLabel", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Filled.NorthWest, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }

            // 3. Interactive Map Pin-Dropper (Drag crosshair to fine-tune street/landmark)
            Text(
                text = "Drag Map Crosshair to Fine-Tune",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(EzeywayColors.DarkHeaderCard)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val dx = (offset.x - size.width / 2f) / size.width
                            val dy = (offset.y - size.height / 2f) / size.height
                            draftLat = (draftLat - dy * 0.015).coerceIn(27.60, 27.80)
                            draftLng = (draftLng + dx * 0.018).coerceIn(85.20, 85.46)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            draftLat = (draftLat + dragAmount.y * 0.00005).coerceIn(27.60, 27.80)
                            draftLng = (draftLng - dragAmount.x * 0.00005).coerceIn(85.20, 85.46)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val grid = Color.White.copy(alpha = 0.09f)
                    val avenue = Color(0xFF8B5CF6).copy(alpha = 0.30f)
                    val shiftX = (((draftLng - 85.3123) * 1800.0).toFloat() % 48f)
                    val shiftY = (((draftLat - 27.7154) * 1800.0).toFloat() % 48f)

                    for (i in -1..9) {
                        val x = i * 48f - shiftX
                        drawLine(if (i % 3 == 0) avenue else grid, Offset(x, 0f), Offset(x, size.height), strokeWidth = if (i % 3 == 0) 3f else 1.2f)
                    }
                    for (i in -1..6) {
                        val y = i * 44f + shiftY
                        drawLine(if (i % 2 == 0) avenue else grid, Offset(0f, y), Offset(size.width, y), strokeWidth = if (i % 2 == 0) 3f else 1.2f)
                    }
                }

                // Crosshair pin at center
                Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(shape = RoundedCornerShape(50), color = EzeywayColors.BrandPurple, shadowElevation = 6.dp) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("${inferredArea.first}, ${inferredArea.second}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(EzeywayColors.OpenDotGreen)
                            .border(2.dp, Color.White, CircleShape)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                ) {
                    Text(
                        text = formatLatLng(draftLat, draftLng),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = EzeywayColors.BrandPurple,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            store.updateUserCoordinates(
                                latitude = draftLat,
                                longitude = draftLng,
                                locality = inferredArea.first,
                                district = inferredArea.second,
                                fromGps = false
                            )
                            onDismiss()
                        }
                ) {
                    Text(
                        text = "Use This Pin",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // 4. Saved / Recent Locations
            Text(
                text = "Saved & Recent Locations",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.savedLocations.forEach { loc ->
                    val selected = state.userAreaLabel == loc.displayLabel
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) {
                                if (isDark) EzeywayColors.DarkSecondaryContainer else EzeywayColors.ChipSelectedTint
                            } else {
                                MaterialTheme.colorScheme.background
                            }
                        ),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) EzeywayColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                store.updateUserCoordinates(
                                    latitude = loc.latitude,
                                    longitude = loc.longitude,
                                    locality = loc.areaName,
                                    district = loc.city,
                                    fromGps = loc.isCurrentGps
                                )
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (loc.isCurrentGps) Icons.Filled.GpsFixed else Icons.Filled.History,
                                contentDescription = null,
                                tint = if (selected) EzeywayColors.BrandPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = loc.displayLabel,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatLatLng(loc.latitude, loc.longitude),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = EzeywayColors.BrandPurple, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.user.ui.screens

import com.ezeyway.shared.theme.EzeywayTextStyles

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.platform.decodeLocalImageBitmap
import com.ezeyway.shared.platform.processAndCropProfileImage
import com.ezeyway.shared.state.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun RateAppDialog(
    store: EzeywayStore,
    cardBg: Color,
    dividerColor: Color,
    titleColor: Color,
    subtitleColor: Color,
    onDismiss: () -> Unit
) {
    var appStarRating by remember { mutableStateOf(5) }
    var appFeedbackNote by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { onDismiss() },
            containerColor = cardBg,
            title = {
                Text("Rate Ezeyway", color = titleColor, style = EzeywayTextStyles.DefaultBold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("How is your local deal discovery experience?", color = subtitleColor, style = EzeywayTextStyles.BodyCompact)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (star in 1..5) {
                            IconButton(
                                onClick = { appStarRating = star },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= appStarRating) Color(0xFFF59E0B) else dividerColor,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = appFeedbackNote,
                        onValueChange = { appFeedbackNote = it },
                        label = { Text("Optional feedback") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismiss()
                        store.showToast("Thanks for your $appStarRating-star feedback!")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccountPurple, contentColor = Color.White)
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { onDismiss() }) {
                    Text("Cancel", color = subtitleColor)
                }
            }
        )
}

@Composable
internal fun PhotoOptionsSheet(
    store: EzeywayStore,
    scope: CoroutineScope,
    onLaunchCamera: () -> Unit,
    onLaunchGallery: () -> Unit,
    hasAvatar: Boolean,
    cardBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    iconTint: Color,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
            onDismissRequest = { onDismiss() },
            sheetState = sheetState,
            containerColor = cardBg,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Profile Photo",
                    color = titleColor,
                    style = EzeywayTextStyles.PageTitle
                )
                AccountMenuRow(
                    icon = Icons.Outlined.PhotoCamera,
                    iconTint = iconTint,
                    title = "Take Photo",
                    subtitle = "Capture a new profile picture with your camera",
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    onClick = { onLaunchCamera() }
                )
                AccountMenuRow(
                    icon = Icons.Outlined.PhotoLibrary,
                    iconTint = iconTint,
                    title = "Choose from Gallery",
                    subtitle = "Pick a JPG, PNG, or WebP photo from your device",
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    onClick = { onLaunchGallery() }
                )
                if (hasAvatar) {
                    AccountMenuRow(
                        icon = Icons.Outlined.DeleteOutline,
                        iconTint = Color(0xFFDC2626),
                        title = "Remove Photo",
                        subtitle = "Revert to your initials avatar",
                        titleColor = Color(0xFFDC2626),
                        subtitleColor = subtitleColor,
                        onClick = {
                            onDismiss()
                            scope.launch { store.removeProfileAvatar() }
                        }
                    )
                }
            }
        }
}

@Composable
internal fun CropProfilePhotoDialog(
    store: EzeywayStore,
    scope: CoroutineScope,
    cropUri: String,
    cardBg: Color,
    canvasBg: Color,
    dividerColor: Color,
    titleColor: Color,
    subtitleColor: Color,
    iconTint: Color,
    onDismiss: () -> Unit
) {
    var cropZoom by remember(cropUri) { mutableStateOf(1f) }
    var cropRotation by remember(cropUri) { mutableStateOf(0f) }
    var cropOffsetX by remember(cropUri) { mutableStateOf(0f) }
    var cropOffsetY by remember(cropUri) { mutableStateOf(0f) }
    var isUploadingAvatar by remember(cropUri) { mutableStateOf(false) }
    var avatarUploadError by remember(cropUri) { mutableStateOf<String?>(null) }
        val previewBitmap = remember(cropUri) { decodeLocalImageBitmap(cropUri) }

        fun performUpload() {
            if (isUploadingAvatar) return
            scope.launch {
                isUploadingAvatar = true
                avatarUploadError = null
                val cropped = processAndCropProfileImage(
                    imageRef = cropUri,
                    zoom = cropZoom,
                    rotationDegrees = cropRotation,
                    offsetX = cropOffsetX,
                    offsetY = cropOffsetY
                )
                cropped.onSuccess { cleanPath ->
                    store.uploadAndSaveProfileAvatar(cleanPath).onSuccess {
                        onDismiss()
                    }.onFailure { err ->
                        avatarUploadError = err.message ?: "Upload failed. Tap Retry."
                    }
                }.onFailure { err ->
                    avatarUploadError = err.message ?: "Could not process selected photo."
                }
                isUploadingAvatar = false
            }
        }

        AlertDialog(
            onDismissRequest = { if (!isUploadingAvatar) onDismiss() },
            containerColor = cardBg,
            title = { Text("Crop Profile Photo", color = titleColor, style = EzeywayTextStyles.PageTitle) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(canvasBg)
                            .border(1.dp, dividerColor, RoundedCornerShape(16.dp))
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    cropOffsetX = (cropOffsetX + dragAmount.x / 120f).coerceIn(-1f, 1f)
                                    cropOffsetY = (cropOffsetY + dragAmount.y / 120f).coerceIn(-1f, 1f)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(192.dp)
                                .clip(CircleShape)
                                .border(2.dp, AccountPurple, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap,
                                    contentDescription = "Crop preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(
                                            scaleX = cropZoom,
                                            scaleY = cropZoom,
                                            rotationZ = cropRotation,
                                            translationX = cropOffsetX * 60f,
                                            translationY = cropOffsetY * 60f
                                        )
                                )
                            } else {
                                CircularProgressIndicator(color = AccountPurple, modifier = Modifier.size(28.dp))
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Zoom", color = subtitleColor, style = EzeywayTextStyles.Caption)
                        Slider(
                            value = cropZoom,
                            onValueChange = { cropZoom = it },
                            valueRange = 1f..3f,
                            colors = SliderDefaults.colors(thumbColor = AccountPurple, activeTrackColor = AccountPurple),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { cropRotation = (cropRotation + 90f) % 360f }) {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate 90°", tint = iconTint)
                        }
                    }

                    if (avatarUploadError != null) {
                        Text(
                            text = avatarUploadError!!,
                            color = Color(0xFFDC2626),
                            style = EzeywayTextStyles.Caption
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { performUpload() },
                    enabled = !isUploadingAvatar,
                    colors = ButtonDefaults.buttonColors(containerColor = AccountPurple, contentColor = Color.White)
                ) {
                    if (isUploadingAvatar) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Uploading...")
                    } else {
                        Text(if (avatarUploadError != null) "Retry" else "Save Photo")
                    }
                }
            },
            dismissButton = {
                TextButton(enabled = !isUploadingAvatar, onClick = { onDismiss() }) {
                    Text("Cancel", color = subtitleColor)
                }
            }
        )
}

@Composable
internal fun EditProfileDialog(
    store: EzeywayStore,
    scope: CoroutineScope,
    initialName: String,
    initialHandle: String,
    cardBg: Color,
    titleColor: Color,
    subtitleColor: Color,
    onDismiss: () -> Unit
) {
    var editNameDraft by remember { mutableStateOf(initialName) }
    var editHandleDraft by remember { mutableStateOf(initialHandle) }
    var isSavingProfile by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!isSavingProfile) onDismiss() },
            containerColor = cardBg,
            title = { Text("Edit Profile", color = titleColor, style = EzeywayTextStyles.PageTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editNameDraft,
                        onValueChange = { editNameDraft = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editHandleDraft,
                        onValueChange = { editHandleDraft = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '.' } },
                        label = { Text("Username") },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!isSavingProfile) {
                            scope.launch {
                                isSavingProfile = true
                                store.updateCustomerProfileDetails(editNameDraft, editHandleDraft)
                                isSavingProfile = false
                                onDismiss()
                            }
                        }
                    },
                    enabled = !isSavingProfile,
                    colors = ButtonDefaults.buttonColors(containerColor = AccountPurple, contentColor = Color.White)
                ) {
                    Text(if (isSavingProfile) "Saving..." else "Save")
                }
            },
            dismissButton = {
                TextButton(enabled = !isSavingProfile, onClick = { onDismiss() }) {
                    Text("Cancel", color = subtitleColor)
                }
            }
        )
}

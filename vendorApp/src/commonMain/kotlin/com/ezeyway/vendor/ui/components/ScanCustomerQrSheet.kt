package com.ezeyway.vendor.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.VendorColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanCustomerQrSheet(
    store: EzeywayStore,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = store.state.darkMode
    var verifyCode by remember { mutableStateOf("") }
    var verifyError by remember { mutableStateOf<String?>(null) }

    fun submitVerification() {
        val matched = store.verifyMerchantQr(verifyCode)
        if (matched != null) {
            verifyError = null
            onDismiss()
        } else {
            verifyError = "No active offer found for \"${verifyCode.trim()}\""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (isDark) MaterialTheme.colorScheme.surface else VendorColors.CardWhite,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: 40.dp solid #5B1EE6 circle with white QR scan icon + bold title Scan Customer QR
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(VendorColors.BrandPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCodeScanner,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Text(
                    text = "Scan Customer QR",
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = "Enter or tap a customer's offer QR code to verify & redeem at counter:",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // QR Code Input (14.dp radius + trailing clickable #5B1EE6 QR scanner icon button)
            OutlinedTextField(
                value = verifyCode,
                onValueChange = {
                    verifyCode = it
                    verifyError = null
                },
                placeholder = { Text("e.g. EZ-701") },
                singleLine = true,
                isError = verifyError != null,
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    IconButton(onClick = { submitVerification() }) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = "Scan QR",
                            tint = VendorColors.BrandPurple
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Inline error row with red exclamation circle icon and #DC2626 text
            if (verifyError != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Error,
                        contentDescription = null,
                        tint = VendorColors.ErrorRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = verifyError!!,
                        color = VendorColors.ErrorRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Primary Button: Full-width solid #5B1EE6 stadium pill
            Button(
                onClick = { submitVerification() },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VendorColors.BrandPurple,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Verify & Redeem QR", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            // Quick-Tap Active Offer List
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                store.state.offers.take(3).forEach { offer ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else VendorColors.CardWhite,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                store.verifyMerchantQr(offer.qrSlug)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = VendorColors.PurpleTint
                                ) {
                                    Text(
                                        text = offer.qrCode,
                                        color = VendorColors.BrandPurple,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = offer.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Footer: Right-aligned Close text button (#5B1EE6)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Close",
                        color = VendorColors.BrandPurple,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

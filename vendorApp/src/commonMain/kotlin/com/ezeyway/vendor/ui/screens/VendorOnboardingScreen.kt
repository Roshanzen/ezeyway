package com.ezeyway.vendor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.model.MarketCategory
import com.ezeyway.shared.state.EzeywayStore
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.shared.ui.components.EzeywayContextualHeader
import kotlinx.coroutines.launch

@Composable
fun VendorOnboardingScreen(store: EzeywayStore) {
    val state = store.state
    val scope = rememberCoroutineScope()
    val hasVendorProfile = !state.user.vendorId.isNullOrBlank()
    val vendorStatus = state.user.vendorStatus ?: "NOT_APPLIED"

    var businessName by remember { mutableStateOf("") }
    var locality by remember { mutableStateOf("Thamel") }
    var district by remember { mutableStateOf("Kathmandu") }
    var phoneContact by remember { mutableStateOf("${state.user.countryCode}${state.user.phone}") }
    var selectedCategory by remember { mutableStateOf(MarketCategory.FOOD_BAKERY) }
    var isSubmitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        store.refreshAuthenticatedProfile()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F6FA))
    ) {
        EzeywayContextualHeader(
            title = if (hasVendorProfile) "Vendor Approval Status" else "Apply for Vendor Account",
            onBack = { store.signOut() },
            rightBadge = vendorStatus,
            headerColor = VendorColors.BrandPurple
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (hasVendorProfile) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Application Under Review",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Vendor ID: ${state.user.vendorId}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Current Status: $vendorStatus. Your merchant account must be approved by an EZEYWAY administrator before publishing offers or scanning QR vouchers.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                scope.launch {
                                    isSubmitting = true
                                    store.refreshAuthenticatedProfile()
                                    isSubmitting = false
                                }
                            },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = VendorColors.BrandPurple),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                text = if (isSubmitting) "Checking..." else "Refresh Approval Status",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { store.signOut() },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Sign Out", color = VendorColors.BrandPurple, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Complete Merchant Application",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = VendorColors.TextPrimary
                        )
                        Text(
                            text = "Your phone is verified (User ID: ${state.user.id}). Submit your business details to create your Vendor ID.",
                            fontSize = 13.sp,
                            color = VendorColors.TextSecondary
                        )
                        OutlinedTextField(
                            value = businessName,
                            onValueChange = { businessName = it; error = null },
                            label = { Text("Business / Store Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = locality,
                            onValueChange = { locality = it },
                            label = { Text("Locality / Area") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = district,
                            onValueChange = { district = it },
                            label = { Text("District") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phoneContact,
                            onValueChange = { phoneContact = it },
                            label = { Text("Contact Phone") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (error != null) {
                            Text(
                                text = error!!,
                                color = VendorColors.ErrorRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Button(
                            onClick = {
                                if (businessName.isBlank()) {
                                    error = "Please enter your business name."
                                    return@Button
                                }
                                scope.launch {
                                    isSubmitting = true
                                    error = null
                                    store.submitVendorOnboarding(
                                        businessName = businessName,
                                        category = selectedCategory,
                                        district = district,
                                        locality = locality,
                                        phone = phoneContact
                                    ).onFailure { exc ->
                                        error = exc.message ?: "Unable to submit vendor application."
                                    }
                                    isSubmitting = false
                                }
                            },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = VendorColors.BrandPurple),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text(
                                text = if (isSubmitting) "Submitting..." else "Submit Vendor Application",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

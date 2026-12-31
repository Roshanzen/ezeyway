package com.ezeyway.vendor.ui.screens

import com.ezeyway.shared.theme.EzeywayTextStyles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.state.*
import com.ezeyway.shared.theme.VendorColors
import com.ezeyway.shared.ui.components.EzeywayContextualHeader
import kotlinx.coroutines.launch

@Composable
fun VendorReviewsScreen(store: EzeywayStore) {
    val reviews = store.state.reviews
    val scope = rememberCoroutineScope()
    var replyingId by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        store.syncWithBackend()
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EzeywayContextualHeader(
            title = "QR Reviews Inbox",
            onBack = { store.goBack() },
            rightBadge = "${reviews.size} verified",
            headerColor = VendorColors.BrandPurple
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(reviews, key = { it.id }) { rev ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${rev.authorName} · ★ ${rev.rating}", style = EzeywayTextStyles.DefaultBold)
                            Text(rev.qrCode, color = VendorColors.BrandPurple, style = EzeywayTextStyles.Caption)
                        }
                        Text(rev.text, style = EzeywayTextStyles.BodyCompact)
                        if (rev.businessReply != null) {
                            Text("Owner reply: ${rev.businessReply}", color = VendorColors.BrandPurple, style = EzeywayTextStyles.Caption)
                        } else if (replyingId == rev.id) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = replyText, onValueChange = { replyText = it }, modifier = Modifier.weight(1f), singleLine = true)
                                Button(onClick = {
                                    val targetId = rev.id
                                    val msg = replyText
                                    scope.launch {
                                        store.replyToReviewInBackend(targetId, msg)
                                    }
                                    replyText = ""
                                    replyingId = null
                                }) { Text("Send") }
                            }
                        } else {
                            Text(
                                "Reply",
                                color = VendorColors.BrandPurple,
                                modifier = Modifier.clickable { replyingId = rev.id },
                                style = EzeywayTextStyles.actionLabel
                            )
                        }
                    }
                }
            }
        }
    }
}

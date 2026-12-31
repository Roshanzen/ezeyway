@file:OptIn(ExperimentalMaterial3Api::class)

package com.ezeyway.user.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezeyway.shared.location.calculateDistanceAndEta
import com.ezeyway.shared.location.calculateDistanceAwayLabel
import com.ezeyway.shared.location.calculateDistanceKm
import com.ezeyway.shared.location.formatHumanDistance
import com.ezeyway.shared.model.*
import com.ezeyway.shared.platform.NativeMapPin
import com.ezeyway.shared.platform.RealStreetMapView
import com.ezeyway.shared.platform.StorePhotoImage
import com.ezeyway.shared.platform.openGoogleMapsDirections
import com.ezeyway.shared.platform.rememberLocationProvider
import com.ezeyway.shared.state.*
import com.ezeyway.shared.theme.EzeywayColors
import com.ezeyway.shared.theme.EzeywayTextStyles
import com.ezeyway.shared.ui.components.EzeywayQrCodeView
import com.ezeyway.user.ui.components.DirectionsSheet
import com.ezeyway.user.ui.components.UserShell
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class CustomerCategoryChip(
    val category: MarketCategory?,
    val label: String,
    val icon: ImageVector
)

@Composable
internal fun CustomerCategoryChips(
    selectedCategory: MarketCategory?,
    isDark: Boolean,
    onSelectCategory: (MarketCategory?) -> Unit
) {
    val chips = remember {
        listOf(
            CustomerCategoryChip(null, "All", Icons.Filled.GridView),
            CustomerCategoryChip(MarketCategory.FOOD_BAKERY, "Food & Bakery", Icons.Filled.BakeryDining),
            CustomerCategoryChip(MarketCategory.TEA_COFFEE, "Tea & Coffee", Icons.Filled.EmojiFoodBeverage),
            CustomerCategoryChip(MarketCategory.GROCERIES, "Groceries", Icons.Filled.LocalGroceryStore),
            CustomerCategoryChip(MarketCategory.FASHION, "Fashion", Icons.Filled.Checkroom),
            CustomerCategoryChip(MarketCategory.SERVICES, "Services", Icons.Filled.Build)
        )
    }

    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(chips, key = { it.label }) { item ->
            val selected = selectedCategory == item.category
            Surface(
                shape = RoundedCornerShape(50),
                color = when {
                    selected && !isDark -> EzeywayColors.ChipSelectedTint
                    selected && isDark -> EzeywayColors.DarkSecondaryContainer
                    else -> MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) EzeywayColors.BrandPurple else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectCategory(item.category) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (selected) {
                            if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = item.label,
                        color = if (selected) {
                            if (isDark) EzeywayColors.DarkPrimary else EzeywayColors.BrandPurple
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        softWrap = false,
                        style = if (selected) EzeywayTextStyles.MicroBold else EzeywayTextStyles.InputLabel
                    )
                }
            }
        }
    }
}

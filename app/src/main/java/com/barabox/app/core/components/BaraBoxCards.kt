package com.barabox.app.core.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ChairAlt
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.OutdoorGrill
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.barabox.app.core.theme.CharcoalBlack
import com.barabox.app.core.theme.EmberRed
import com.barabox.app.core.theme.EmberRedContainer
import com.barabox.app.core.theme.FireOrange
import com.barabox.app.core.theme.FireOrangeContainer
import com.barabox.app.core.theme.FireOrangeDark
import com.barabox.app.core.theme.MutedText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.SuccessGreenContainer
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.CurrencyUtils
import com.barabox.app.data.model.BbqPackage
import com.barabox.app.data.model.BbqSpot
import com.barabox.app.data.model.ButcherFoodItem
import com.barabox.app.data.model.EquipmentItem

@Composable
fun BaraBoxMediaThumb(
    imageUrl: String,
    fallbackIcon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 104.dp
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(FireOrange, EmberRed)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl.isNotBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(PureWhite.copy(alpha = 0.22f))
            )
            Icon(
                imageVector = fallbackIcon,
                contentDescription = contentDescription,
                tint = PureWhite,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
fun BaraBoxProductCard(
    title: String,
    subtitle: String,
    price: Int,
    modifier: Modifier = Modifier,
    badge: String? = null,
    imageUrl: String = "",
    fallbackIcon: ImageVector = Icons.Outlined.OutdoorGrill,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            BaraBoxMediaThumb(
                imageUrl = imageUrl,
                fallbackIcon = fallbackIcon,
                contentDescription = title,
                modifier = Modifier.fillMaxWidth(),
                height = 96.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (!badge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = FireOrangeContainer
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = FireOrangeDark,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = CharcoalBlack,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = CurrencyUtils.formatRupiah(price),
                style = MaterialTheme.typography.titleSmall,
                color = EmberRed,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun BaraBoxPackageCard(
    bbqPackage: BbqPackage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BaraBoxProductCard(
        title = bbqPackage.name,
        subtitle = "${bbqPackage.capacityPeople} people • ${bbqPackage.seatingStyle.label}",
        price = bbqPackage.price,
        badge = "Ready Package",
        imageUrl = bbqPackage.imageUrl,
        fallbackIcon = Icons.Outlined.ChairAlt,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun BaraBoxSpotCard(
    spot: BbqSpot,
    onViewDetails: () -> Unit,
    onUseSpot: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            BaraBoxMediaThumb(
                imageUrl = spot.imageUrl,
                fallbackIcon = Icons.Outlined.Forest,
                contentDescription = spot.name,
                modifier = Modifier.fillMaxWidth(),
                height = 116.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = spot.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = CharcoalBlack,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = FireOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${spot.rating}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CharcoalBlack
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${spot.area} • ${spot.distanceKm} km • ${spot.recommendedSeating.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MutedText
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SpotInfoPill("Entrance ~${CurrencyUtils.formatRupiah(spot.estimatedEntranceFee)}")
                SpotInfoPill(spot.fuelPolicy.label)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BaraBoxSecondaryButton(
                    text = "View Details",
                    onClick = onViewDetails,
                    modifier = Modifier.weight(1f)
                )
                BaraBoxPrimaryButton(
                    text = "Use This Spot",
                    onClick = onUseSpot,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SpotInfoPill(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = FireOrangeContainer
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = FireOrangeDark,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun BaraBoxEquipmentCard(
    equipment: EquipmentItem,
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BaraBoxMediaThumb(
                imageUrl = equipment.imageUrl,
                fallbackIcon = Icons.Outlined.OutdoorGrill,
                contentDescription = equipment.name,
                modifier = Modifier.width(84.dp),
                height = 84.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = equipment.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = CharcoalBlack,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = equipment.capacityLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (equipment.availableStock > 0) SuccessGreenContainer else EmberRedContainer
                ) {
                    Text(
                        text = "Stock: ${equipment.availableStock} available",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (equipment.availableStock > 0) SuccessGreen else EmberRed,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${CurrencyUtils.formatRupiah(equipment.pricePerSession)}/${equipment.unitLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmberRed,
                        fontWeight = FontWeight.Bold
                    )
                    BaraBoxQuantitySelector(
                        quantity = quantity,
                        onIncrement = onIncrement,
                        onDecrement = onDecrement,
                        maxQuantity = equipment.availableStock
                    )
                }
            }
        }
    }
}

@Composable
fun BaraBoxFoodCard(
    food: ButcherFoodItem,
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BaraBoxMediaThumb(
                imageUrl = food.imageUrl,
                fallbackIcon = if (food.category.name == "BRIQUETTES") {
                    Icons.Outlined.LocalFireDepartment
                } else {
                    Icons.Outlined.Restaurant
                },
                contentDescription = food.name,
                modifier = Modifier.width(80.dp),
                height = 80.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = food.partnerName,
                    style = MaterialTheme.typography.labelSmall,
                    color = FireOrangeDark,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = food.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = CharcoalBlack,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = food.weightOrServing,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = CurrencyUtils.formatRupiah(food.price),
                        style = MaterialTheme.typography.titleSmall,
                        color = EmberRed,
                        fontWeight = FontWeight.Bold
                    )
                    BaraBoxQuantitySelector(
                        quantity = quantity,
                        onIncrement = onIncrement,
                        onDecrement = onDecrement,
                        maxQuantity = food.availableStock
                    )
                }
            }
        }
    }
}

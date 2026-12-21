package com.barabox.app.features.equipment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.barabox.app.R
import com.barabox.app.core.components.BaraBoxEmptyState
import com.barabox.app.core.components.BaraBoxQuantitySelector
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.DeepOrange
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.OrangeContainer
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.SuccessGreenContainer
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.CurrencyUtils
import com.barabox.app.data.local.BaraboxMockData
import com.barabox.app.data.model.EquipmentItem
import com.barabox.app.viewmodel.BaraboxAppViewModel

@Composable
fun EquipmentDetailScreen(
    equipmentId: String,
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onReviewSelectedGear: () -> Unit
) {
    val equipmentList by appViewModel.equipment.collectAsStateWithLifecycle()
    val cart by appViewModel.cart.collectAsStateWithLifecycle()
    val item = equipmentList.find { it.id == equipmentId }

    if (item == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HomeBackground),
            contentAlignment = Alignment.Center
        ) {
            BaraBoxEmptyState(
                title = "Equipment not found",
                description = "This rental equipment item is currently unavailable.",
                actionLabel = "Go Back",
                onActionClick = onBackClick
            )
        }
        return
    }

    val currentQty = cart.equipmentQuantities[item.id] ?: 0
    EquipmentDetailContent(
        item = item,
        selectedQuantity = currentQty,
        onBackClick = onBackClick,
        onIncrement = { appViewModel.addEquipmentToCart(item.id, 1) },
        onDecrement = { appViewModel.addEquipmentToCart(item.id, -1) },
        onPrimaryAction = {
            if (currentQty == 0 && item.availableStock > 0) {
                appViewModel.addEquipmentToCart(item.id, 1)
            }
            onReviewSelectedGear()
        }
    )
}

@Composable
fun EquipmentDetailContent(
    item: EquipmentItem,
    selectedQuantity: Int,
    onBackClick: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    val inStock = item.availableStock > 0
    val lineSubtotal = item.pricePerSession * selectedQuantity.coerceAtLeast(1)

    Scaffold(
        containerColor = HomeBackground,
        bottomBar = {
            Surface(color = PureWhite, shadowElevation = 8.dp) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = WarmDivider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BaraBoxQuantitySelector(
                            quantity = selectedQuantity,
                            onIncrement = onIncrement,
                            onDecrement = onDecrement,
                            maxQuantity = item.availableStock
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onPrimaryAction,
                            enabled = inStock,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryOrange,
                                contentColor = PureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (selectedQuantity > 0) {
                                    "Review Gear • ${CurrencyUtils.formatRupiah(lineSubtotal)}"
                                } else {
                                    "Add to Gear • ${CurrencyUtils.formatRupiah(item.pricePerSession)}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                AsyncImage(
                    model = item.imageUrl.ifBlank { R.drawable.img_gear_portable_grill },
                    contentDescription = item.name,
                    placeholder = painterResource(id = R.drawable.img_gear_portable_grill),
                    error = painterResource(id = R.drawable.img_gear_portable_grill),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.94f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DarkBrown,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                    shape = RoundedCornerShape(50),
                    color = DarkBrown
                ) {
                    Text(
                        text = item.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (inStock) SuccessGreenContainer else OrangeContainer
                    ) {
                        Text(
                            text = if (inStock) {
                                "Available: ${item.availableStock}/${item.totalStock} units"
                            } else {
                                "Out of stock"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (inStock) SuccessGreen else DeepOrange,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "${CurrencyUtils.formatRupiah(item.pricePerSession)}/${item.unitLabel}",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryOrange,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Text(
                    text = item.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = PrimaryText,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    lineHeight = 20.sp
                )

                // Specs card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = PrimaryOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Capacity: ${item.capacityLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PrimaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Condition: ${item.condition}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PrimaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Included accessories
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Included Accessories",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold
                        )
                        item.includedAccessories.forEach { acc ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = acc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EquipmentDetailPreview() {
    BaraboxTheme {
        EquipmentDetailContent(
            item = BaraboxMockData.equipmentCatalog.first(),
            selectedQuantity = 1,
            onBackClick = {},
            onIncrement = {},
            onDecrement = {},
            onPrimaryAction = {}
        )
    }
}

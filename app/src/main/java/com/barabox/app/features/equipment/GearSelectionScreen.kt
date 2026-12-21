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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.DeleteOutline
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.barabox.app.R
import com.barabox.app.core.components.BaraBoxEmptyState
import com.barabox.app.core.components.BaraBoxQuantitySelector
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.CurrencyUtils
import com.barabox.app.data.local.BaraboxMockData
import com.barabox.app.data.model.EquipmentItem
import com.barabox.app.viewmodel.BaraboxAppViewModel

@Composable
fun GearSelectionScreen(
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onContinueToRentalConfig: () -> Unit
) {
    val equipment by appViewModel.equipment.collectAsStateWithLifecycle()
    val cart by appViewModel.cart.collectAsStateWithLifecycle()

    GearSelectionContent(
        equipment = equipment,
        selectedQuantities = cart.equipmentQuantities,
        onBackClick = onBackClick,
        onUpdateQuantity = { id, delta -> appViewModel.addEquipmentToCart(id, delta) },
        onRemoveItem = { id -> appViewModel.removeEquipmentFromSelection(id) },
        onContinueToRentalConfig = onContinueToRentalConfig
    )
}

@Composable
fun GearSelectionContent(
    equipment: List<EquipmentItem>,
    selectedQuantities: Map<String, Int>,
    onBackClick: () -> Unit,
    onUpdateQuantity: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onContinueToRentalConfig: () -> Unit
) {
    val selectedItems = equipment.mapNotNull { item ->
        val qty = selectedQuantities[item.id] ?: 0
        if (qty > 0) item to qty else null
    }
    val totalUnits = selectedItems.sumOf { it.second }
    val subtotal = selectedItems.sumOf { (item, qty) -> item.pricePerSession * qty }

    Scaffold(
        containerColor = HomeBackground,
        topBar = {
            BaraBoxTopBar(
                title = "Selected BBQ Gear",
                subtitle = "$totalUnits items • ${selectedItems.size} product types",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            if (selectedItems.isNotEmpty()) {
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
                            Column {
                                Text(
                                    text = "Rental Subtotal (1 session)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                                Text(
                                    text = CurrencyUtils.formatRupiah(subtotal),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PrimaryOrange,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Button(
                                onClick = onContinueToRentalConfig,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryOrange,
                                    contentColor = PureWhite
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(
                                    text = "Rental Config",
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
        }
    ) { innerPadding ->
        if (selectedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(HomeBackground),
                contentAlignment = Alignment.Center
            ) {
                BaraBoxEmptyState(
                    title = "No BBQ gear selected",
                    description = "Browse our sanitized grills, chairs, picnic mats, and lights to build your rental box.",
                    actionLabel = "Browse BBQ Gear",
                    onActionClick = onBackClick
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(selectedItems, key = { it.first.id }) { (item, qty) ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, WarmDivider)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = item.imageUrl.ifBlank { R.drawable.img_gear_portable_grill },
                                contentDescription = item.name,
                                placeholder = painterResource(id = R.drawable.img_gear_portable_grill),
                                error = painterResource(id = R.drawable.img_gear_portable_grill),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PrimaryText,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onRemoveItem(item.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove item",
                                            tint = ErrorRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${CurrencyUtils.formatRupiah(item.pricePerSession)}/${item.unitLabel} • Stock ${item.availableStock}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = CurrencyUtils.formatRupiah(item.pricePerSession * qty),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    BaraBoxQuantitySelector(
                                        quantity = qty,
                                        onIncrement = { onUpdateQuantity(item.id, 1) },
                                        onDecrement = { onUpdateQuantity(item.id, -1) },
                                        maxQuantity = item.availableStock
                                    )
                                }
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
private fun GearSelectionPreview() {
    BaraboxTheme {
        GearSelectionContent(
            equipment = BaraboxMockData.equipmentCatalog,
            selectedQuantities = mapOf("eq_grill_set" to 1, "eq_folding_chair" to 4),
            onBackClick = {},
            onUpdateQuantity = { _, _ -> },
            onRemoveItem = {},
            onContinueToRentalConfig = {}
        )
    }
}

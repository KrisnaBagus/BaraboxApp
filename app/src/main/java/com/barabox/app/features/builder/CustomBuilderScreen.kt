package com.barabox.app.features.builder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.barabox.app.core.theme.DeepOrange
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.OrangeContainer
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.SoftGray
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.SuccessGreenContainer
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.CurrencyUtils
import com.barabox.app.data.local.BaraboxMockData
import com.barabox.app.data.model.ButcherFoodItem
import com.barabox.app.data.model.EquipmentCategory
import com.barabox.app.data.model.EquipmentItem
import com.barabox.app.data.model.FoodCategory
import com.barabox.app.viewmodel.BaraboxAppViewModel

private val BuilderCategoryTabs = listOf(
    "All",
    EquipmentCategory.GRILL.label,
    EquipmentCategory.CHAIRS.label,
    EquipmentCategory.TABLES.label,
    EquipmentCategory.MATS.label,
    EquipmentCategory.LIGHTING.label,
    EquipmentCategory.UTENSILS.label,
    EquipmentCategory.ADDITIONAL.label,
    "Food",
    "Beverages"
)

@Composable
fun CustomBuilderScreen(
    appViewModel: BaraboxAppViewModel,
    onContinueToRentalConfig: () -> Unit,
    onOpenReadyMadePackages: () -> Unit
) {
    val equipment by appViewModel.equipment.collectAsStateWithLifecycle()
    val foodItems by appViewModel.butcherItems.collectAsStateWithLifecycle()
    val cart by appViewModel.cart.collectAsStateWithLifecycle()

    CustomBuilderContent(
        equipment = equipment,
        foodItems = foodItems,
        selectedEquipment = cart.equipmentQuantities,
        selectedFood = cart.foodQuantities,
        onUpdateEquipment = { id, delta ->
            appViewModel.clearSelectedPackage()
            appViewModel.addEquipmentToCart(id, delta)
        },
        onRemoveEquipment = { id -> appViewModel.removeEquipmentFromSelection(id) },
        onUpdateFood = { id, delta ->
            appViewModel.clearSelectedPackage()
            appViewModel.addFoodToCart(id, delta)
        },
        onRemoveFood = { id ->
            val current = cart.foodQuantities[id] ?: 0
            if (current > 0) appViewModel.addFoodToCart(id, -current)
        },
        onContinueToRentalConfig = {
            appViewModel.clearSelectedPackage()
            onContinueToRentalConfig()
        },
        onOpenReadyMadePackages = onOpenReadyMadePackages
    )
}

@Composable
fun CustomBuilderContent(
    equipment: List<EquipmentItem>,
    foodItems: List<ButcherFoodItem>,
    selectedEquipment: Map<String, Int>,
    selectedFood: Map<String, Int>,
    onUpdateEquipment: (String, Int) -> Unit,
    onRemoveEquipment: (String) -> Unit,
    onUpdateFood: (String, Int) -> Unit,
    onRemoveFood: (String) -> Unit,
    onContinueToRentalConfig: () -> Unit,
    onOpenReadyMadePackages: () -> Unit
) {
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var showSummaryStep by rememberSaveable { mutableStateOf(false) }

    val selectedEquipPairs = equipment.mapNotNull { item ->
        val qty = selectedEquipment[item.id] ?: 0
        if (qty > 0) item to qty else null
    }
    val selectedFoodPairs = foodItems.mapNotNull { item ->
        val qty = selectedFood[item.id] ?: 0
        if (qty > 0) item to qty else null
    }

    val totalUnits = selectedEquipPairs.sumOf { it.second } + selectedFoodPairs.sumOf { it.second }
    val equipmentSubtotal = selectedEquipPairs.sumOf { (item, qty) -> item.pricePerSession * qty }
    val foodSubtotal = selectedFoodPairs.sumOf { (item, qty) -> item.price * qty }
    val customSubtotal = equipmentSubtotal + foodSubtotal

    val filteredEquipment = when (selectedCategory) {
        "All" -> equipment
        "Food", "Beverages" -> emptyList()
        else -> equipment.filter { it.category.label == selectedCategory }
    }
    val filteredFood = when (selectedCategory) {
        "All" -> foodItems
        "Food" -> foodItems.filter { it.category != FoodCategory.BEVERAGES }
        "Beverages" -> foodItems.filter { it.category == FoodCategory.BEVERAGES }
        else -> emptyList()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BaraBoxTopBar(
                title = "Custom BBQ Builder",
                subtitle = "Build your own grill, gear, food & drinks",
                actions = {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenReadyMadePackages),
                        shape = RoundedCornerShape(50),
                        color = OrangeContainer
                    ) {
                        Text(
                            text = "Packages",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryOrange,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            )

            // Step toggle: Select Items vs Review Custom Order
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(50),
                color = SoftGray.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, WarmDivider)
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    BuilderStepPill(
                        label = "Select Products",
                        selected = !showSummaryStep,
                        onClick = { showSummaryStep = false },
                        modifier = Modifier.weight(1f)
                    )
                    BuilderStepPill(
                        label = "Custom Summary ($totalUnits)",
                        selected = showSummaryStep,
                        onClick = { showSummaryStep = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!showSummaryStep) {
                // Category filter strip
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(BuilderCategoryTabs) { cat ->
                        val isSelected = cat == selectedCategory
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedCategory = cat },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) DarkBrown else PureWhite,
                            border = BorderStroke(1.dp, if (isSelected) DarkBrown else WarmDivider)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) PureWhite else DarkBrown,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = if (totalUnits > 0) 96.dp else 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filteredEquipment.isNotEmpty()) {
                        item {
                            Text(
                                text = "Rental Equipment (BaraBox Inventory)",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(filteredEquipment, key = { "eq_${it.id}" }) { item ->
                            val qty = selectedEquipment[item.id] ?: 0
                            BuilderProductRow(
                                imageUrl = item.imageUrl,
                                fallbackRes = R.drawable.img_gear_portable_grill,
                                categoryLabel = item.category.label,
                                title = item.name,
                                description = item.description,
                                priceLabel = "${CurrencyUtils.formatRupiah(item.pricePerSession)}/${item.unitLabel}",
                                availableStock = item.availableStock,
                                quantity = qty,
                                onIncrement = { onUpdateEquipment(item.id, 1) },
                                onDecrement = { onUpdateEquipment(item.id, -1) }
                            )
                        }
                    }

                    if (filteredFood.isNotEmpty()) {
                        item {
                            Text(
                                text = "Food & Beverages (Partner Packs)",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(filteredFood, key = { "food_${it.id}" }) { food ->
                            val qty = selectedFood[food.id] ?: 0
                            BuilderProductRow(
                                imageUrl = food.imageUrl,
                                fallbackRes = R.drawable.img_butcher_grill_pack,
                                categoryLabel = food.partnerName,
                                title = food.name,
                                description = food.description,
                                priceLabel = CurrencyUtils.formatRupiah(food.price),
                                availableStock = food.availableStock,
                                quantity = qty,
                                onIncrement = { onUpdateFood(food.id, 1) },
                                onDecrement = { onUpdateFood(food.id, -1) }
                            )
                        }
                    }
                }
            } else {
                // Custom Order Summary View
                if (totalUnits == 0) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        BaraBoxEmptyState(
                            title = "Your custom BBQ box is empty",
                            description = "Pick grills, chairs, tables, mats, lighting, food, or beverages to start.",
                            actionLabel = "Select Products",
                            onActionClick = { showSummaryStep = false }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (selectedEquipPairs.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Selected Rental Equipment",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PrimaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(selectedEquipPairs, key = { "sum_eq_${it.first.id}" }) { (item, qty) ->
                                SummaryItemRow(
                                    title = item.name,
                                    unitPrice = item.pricePerSession,
                                    quantity = qty,
                                    maxStock = item.availableStock,
                                    onIncrement = { onUpdateEquipment(item.id, 1) },
                                    onDecrement = { onUpdateEquipment(item.id, -1) },
                                    onRemove = { onRemoveEquipment(item.id) }
                                )
                            }
                        }

                        if (selectedFoodPairs.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Selected Food & Beverages",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PrimaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(selectedFoodPairs, key = { "sum_food_${it.first.id}" }) { (food, qty) ->
                                SummaryItemRow(
                                    title = food.name,
                                    unitPrice = food.price,
                                    quantity = qty,
                                    maxStock = food.availableStock,
                                    onIncrement = { onUpdateFood(food.id, 1) },
                                    onDecrement = { onUpdateFood(food.id, -1) },
                                    onRemove = { onRemoveFood(food.id) }
                                )
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(1.dp, WarmDivider)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BuilderPriceRow("Equipment Subtotal (1 day)", equipmentSubtotal)
                                    BuilderPriceRow("Food & Beverages Subtotal", foodSubtotal)
                                    HorizontalDivider(color = WarmDivider)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Estimated Custom Subtotal",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PrimaryText,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = CurrencyUtils.formatRupiah(customSubtotal),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = DeepOrange,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Action Bar
        if (totalUnits > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(16.dp),
                color = DarkBrown,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "$totalUnits items selected",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.82f)
                        )
                        Text(
                            text = CurrencyUtils.formatRupiah(customSubtotal),
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Button(
                        onClick = {
                            if (!showSummaryStep) {
                                showSummaryStep = true
                            } else {
                                onContinueToRentalConfig()
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryOrange,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(
                            text = if (!showSummaryStep) "Review Order" else "Schedule Rental",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BuilderStepPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) PrimaryOrange else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) PureWhite else DarkBrown,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@Composable
private fun BuilderProductRow(
    imageUrl: String,
    fallbackRes: Int,
    categoryLabel: String,
    title: String,
    description: String,
    priceLabel: String,
    availableStock: Int,
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val inStock = availableStock > 0
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(
            width = if (quantity > 0) 1.5.dp else 1.dp,
            color = if (quantity > 0) PrimaryOrange else WarmDivider
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = imageUrl.ifBlank { fallbackRes },
                contentDescription = title,
                placeholder = painterResource(id = fallbackRes),
                error = painterResource(id = fallbackRes),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryOrange,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (inStock) SuccessGreenContainer else OrangeContainer
                    ) {
                        Text(
                            text = if (inStock) "Stock $availableStock" else "Out",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (inStock) SuccessGreen else DeepOrange,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = priceLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = DeepOrange,
                        fontWeight = FontWeight.ExtraBold
                    )
                    BaraBoxQuantitySelector(
                        quantity = quantity,
                        onIncrement = onIncrement,
                        onDecrement = onDecrement,
                        maxQuantity = availableStock
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryItemRow(
    title: String,
    unitPrice: Int,
    quantity: Int,
    maxStock: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = CurrencyUtils.formatRupiah(unitPrice * quantity),
                    style = MaterialTheme.typography.labelMedium,
                    color = PrimaryOrange,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                BaraBoxQuantitySelector(
                    quantity = quantity,
                    onIncrement = onIncrement,
                    onDecrement = onDecrement,
                    maxQuantity = maxStock
                )
                IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove",
                        tint = ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BuilderPriceRow(label: String, amount: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
        Text(
            text = CurrencyUtils.formatRupiah(amount),
            style = MaterialTheme.typography.bodySmall,
            color = PrimaryText,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun CustomBuilderPreview() {
    BaraboxTheme {
        CustomBuilderContent(
            equipment = BaraboxMockData.equipmentCatalog,
            foodItems = BaraboxMockData.butcherCatalog,
            selectedEquipment = mapOf("eq_grill_set" to 1, "eq_folding_chair" to 2),
            selectedFood = mapOf("food_beef_bulgogi" to 1),
            onUpdateEquipment = { _, _ -> },
            onRemoveEquipment = {},
            onUpdateFood = { _, _ -> },
            onRemoveFood = {},
            onContinueToRentalConfig = {},
            onOpenReadyMadePackages = {}
        )
    }
}

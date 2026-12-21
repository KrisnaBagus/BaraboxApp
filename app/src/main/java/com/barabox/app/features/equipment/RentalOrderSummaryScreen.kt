package com.barabox.app.features.equipment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.ErrorRedContainer
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.CurrencyUtils
import com.barabox.app.data.local.BaraboxMockData
import com.barabox.app.data.model.BbqPackage
import com.barabox.app.data.model.ButcherFoodItem
import com.barabox.app.data.model.EquipmentItem
import com.barabox.app.viewmodel.BaraboxAppViewModel
import com.barabox.app.viewmodel.RentalConfigState
import com.barabox.app.viewmodel.RentalPriceSummary

@Composable
fun RentalOrderSummaryScreen(
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onCheckoutConfirmed: (orderNumber: String) -> Unit
) {
    val equipment by appViewModel.equipment.collectAsStateWithLifecycle()
    val foodItems by appViewModel.butcherItems.collectAsStateWithLifecycle()
    val cart by appViewModel.cart.collectAsStateWithLifecycle()
    val config by appViewModel.rentalConfig.collectAsStateWithLifecycle()
    val activePackage = cart.selectedPackageId?.let { appViewModel.repository.getPackageById(it) }
    val summary = appViewModel.computeGearRentalSummary(
        selectedQuantities = cart.equipmentQuantities,
        durationDays = config.durationDays,
        selectedPackageId = cart.selectedPackageId,
        selectedFoodQuantities = cart.foodQuantities
    )
    var revalidationError by rememberSaveable { mutableStateOf<String?>(null) }

    RentalOrderSummaryContent(
        activePackage = activePackage,
        equipment = equipment,
        selectedQuantities = cart.equipmentQuantities,
        foodItems = foodItems,
        selectedFoodQuantities = cart.foodQuantities,
        config = config,
        summary = summary,
        revalidationError = revalidationError,
        onBackClick = onBackClick,
        onContinueToCheckout = {
            revalidationError = null
            appViewModel.revalidateAndConfirmGearRentalBooking(
                onConfirmed = { order -> onCheckoutConfirmed(order.orderNumber) },
                onError = { err -> revalidationError = err }
            )
        }
    )
}

@Composable
fun RentalOrderSummaryContent(
    activePackage: BbqPackage? = null,
    equipment: List<EquipmentItem>,
    selectedQuantities: Map<String, Int>,
    foodItems: List<ButcherFoodItem> = emptyList(),
    selectedFoodQuantities: Map<String, Int> = emptyMap(),
    config: RentalConfigState,
    summary: RentalPriceSummary,
    revalidationError: String? = null,
    onBackClick: () -> Unit,
    onContinueToCheckout: () -> Unit
) {
    val includedIds = activePackage?.includedEquipmentQuantities?.keys ?: emptySet()
    val selectedItems = equipment.mapNotNull { item ->
        val qty = selectedQuantities[item.id] ?: 0
        if (qty > 0 && item.id !in includedIds) item to qty else null
    }
    val selectedFood = foodItems.mapNotNull { food ->
        val qty = selectedFoodQuantities[food.id] ?: 0
        if (qty > 0) food to qty else null
    }
    val hasAnySelection = activePackage != null || selectedItems.isNotEmpty() || selectedFood.isNotEmpty()

    Scaffold(
        containerColor = HomeBackground,
        topBar = {
            BaraBoxTopBar(
                title = "Order Summary",
                subtitle = "Review equipment, schedule & total",
                onBackClick = onBackClick
            )
        },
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
                        Column {
                            Text(
                                text = "Grand Total",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                            Text(
                                text = CurrencyUtils.formatRupiah(summary.grandTotal),
                                style = MaterialTheme.typography.titleLarge,
                                color = PrimaryOrange,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Button(
                            onClick = onContinueToCheckout,
                            enabled = hasAnySelection,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryOrange,
                                contentColor = PureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = "Continue to Checkout",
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!revalidationError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRedContainer
                ) {
                    Text(
                        text = revalidationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Schedule & Destination Summary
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
                        text = "Delivery & Return Schedule",
                        style = MaterialTheme.typography.titleSmall,
                        color = PrimaryText,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = PrimaryOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${config.startDate.formatShort()} → ${config.returnDate.formatShort()} (${config.durationDays} ${if (config.durationDays == 1) "day" else "days"} • ${config.deliveryTimeSlot} / Pickup ${config.returnTimeSlot})",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = PrimaryOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = config.deliveryAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown
                        )
                    }
                }
            }

            // Ready-Made Package Card (when ordering a predefined package)
            if (activePackage != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Ready-Made BBQ Package",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "1x ${activePackage.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = CurrencyUtils.formatRupiah(summary.packageSubtotal),
                                style = MaterialTheme.typography.bodySmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Includes grill, seating, lighting & butcher pack (no duplicate gear fees).",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                    }
                }
            }

            // Selected Equipment List
            if (selectedItems.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Selected Equipment",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold
                        )
                        selectedItems.forEach { (item, qty) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${qty}x ${item.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = CurrencyUtils.formatRupiah(item.pricePerSession * qty * summary.durationDays),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Selected Food & Beverages
            if (selectedFood.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Food & Beverages",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold
                        )
                        selectedFood.forEach { (food, qty) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${qty}x ${food.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = CurrencyUtils.formatRupiah(food.price * qty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Price Breakdown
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
                        text = "Price Breakdown",
                        style = MaterialTheme.typography.titleSmall,
                        color = PrimaryText,
                        fontWeight = FontWeight.Bold
                    )
                    if (summary.packageSubtotal > 0) {
                        SummaryPriceRow(
                            label = "Ready-Made Package (${summary.durationDays} ${if (summary.durationDays == 1) "day" else "days"})",
                            value = CurrencyUtils.formatRupiah(summary.packageSubtotal)
                        )
                    }
                    if (summary.rentalSubtotal > 0) {
                        SummaryPriceRow(
                            label = "Equipment Rental (${summary.durationDays} ${if (summary.durationDays == 1) "day" else "days"})",
                            value = CurrencyUtils.formatRupiah(summary.rentalSubtotal)
                        )
                    }
                    if (summary.foodSubtotal > 0) {
                        SummaryPriceRow(
                            label = "Food & Beverages",
                            value = CurrencyUtils.formatRupiah(summary.foodSubtotal)
                        )
                    }
                    SummaryPriceRow(
                        label = "Delivery & Pickup Fee (Batu & Malang)",
                        value = CurrencyUtils.formatRupiah(summary.deliveryFee)
                    )
                    SummaryPriceRow(
                        label = "Application Service Fee",
                        value = CurrencyUtils.formatRupiah(summary.serviceFee)
                    )
                    HorizontalDivider(color = WarmDivider)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Grand Total",
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryText,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = CurrencyUtils.formatRupiah(summary.grandTotal),
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryOrange,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PrimaryOrange.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = PrimaryOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Melanjutkan akan menyimpan pesanan Anda ke database BaraBox dan membuka halaman pembayaran 2 tahap (50% DP & 50% pelunasan saat kurir tiba).",
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkBrown
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryPriceRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = PrimaryText,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun RentalOrderSummaryPreview() {
    BaraboxTheme {
        RentalOrderSummaryContent(
            equipment = BaraboxMockData.equipmentCatalog,
            selectedQuantities = mapOf("eq_grill_set" to 1, "eq_folding_chair" to 4),
            config = RentalConfigState(),
            summary = RentalPriceSummary(
                totalUnits = 5,
                productTypeCount = 2,
                singleSessionSubtotal = 145_000,
                durationDays = 1,
                rentalSubtotal = 145_000,
                deliveryFee = 25_000,
                serviceFee = 10_000,
                grandTotal = 180_000
            ),
            onBackClick = {},
            onContinueToCheckout = {}
        )
    }
}

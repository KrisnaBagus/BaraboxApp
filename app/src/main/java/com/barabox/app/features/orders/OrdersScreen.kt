package com.barabox.app.features.orders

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.GpsOff
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import com.barabox.app.core.components.BaraBoxEmptyState
import com.barabox.app.core.components.BaraBoxOrderStatusTimeline
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.ErrorRedContainer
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
import com.barabox.app.data.model.OrderStatusStep
import com.barabox.app.data.model.OrderSummary
import com.barabox.app.viewmodel.BaraboxAppViewModel

@Composable
fun OrdersScreen(
    appViewModel: BaraboxAppViewModel,
    onTrackOrder: (String) -> Unit,
    onOpenPaymentDetails: (String) -> Unit = {},
    onReorderNavigate: () -> Unit = {},
    onBrowseGear: () -> Unit
) {
    val orders by appViewModel.orders.collectAsStateWithLifecycle()
    val session by appViewModel.session.collectAsStateWithLifecycle()
    var showActiveTab by rememberSaveable { mutableStateOf(true) }
    var visibleCount by rememberSaveable { mutableIntStateOf(10) }
    var pendingCancelOrder by remember { mutableStateOf<OrderSummary?>(null) }
    var pendingReviewOrder by remember { mutableStateOf<OrderSummary?>(null) }

    // Strict user-scoped filtering & backend-status-driven Active vs History classification
    val userOrders = orders.filter { it.userId == session.userId }
    val activeOrders = userOrders.filter { it.currentStatus.isActiveStatus }
    val historyOrders = userOrders.filter { !it.currentStatus.isActiveStatus }
    val displayedOrders = if (showActiveTab) activeOrders else historyOrders
    val pagedOrders = displayedOrders.take(visibleCount)
    val hasMore = displayedOrders.size > pagedOrders.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "My Orders",
            subtitle = "Active rentals & completed order history"
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(50),
            color = SoftGray.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, WarmDivider)
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                OrderTabButton(
                    label = "Active Orders (${activeOrders.size})",
                    selected = showActiveTab,
                    onClick = { showActiveTab = true; visibleCount = 10 },
                    modifier = Modifier.weight(1f)
                )
                OrderTabButton(
                    label = "Order History (${historyOrders.size})",
                    selected = !showActiveTab,
                    onClick = { showActiveTab = false; visibleCount = 10 },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (displayedOrders.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                BaraBoxEmptyState(
                    title = if (showActiveTab) "No active orders" else "No order history yet",
                    description = "Book a Ready-Made BBQ Package or Custom BBQ Box to see your orders here.",
                    actionLabel = "Browse BBQ Gear",
                    onActionClick = onBrowseGear
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(pagedOrders, key = { it.orderNumber }) { order ->
                    OrderCardItem(
                        order = order,
                        onViewDetailsClick = { onTrackOrder(order.orderNumber) },
                        onPaymentClick = { onOpenPaymentDetails(order.orderNumber) },
                        onCancelClick = { pendingCancelOrder = order },
                        onReorderClick = {
                            if (appViewModel.reorderFromHistory(order.orderNumber)) {
                                onReorderNavigate()
                            }
                        },
                        onReviewClick = { pendingReviewOrder = order }
                    )
                }
                if (hasMore) {
                    item {
                        OutlinedButton(
                            onClick = { visibleCount += 10 },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PrimaryOrange),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Load More Orders", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    pendingCancelOrder?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingCancelOrder = null },
            containerColor = PureWhite,
            title = { Text("Cancel Order?", color = PrimaryText, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Cancel order ${target.orderNumber} (${target.packageName})? Cancellation is only permitted before preparation starts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelOrder = null }) {
                    Text("Keep Order", color = SecondaryText)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        appViewModel.cancelOrder(target.orderNumber)
                        pendingCancelOrder = null
                    }
                ) {
                    Text("Cancel Order", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    pendingReviewOrder?.let { target ->
        OrderReviewDialog(
            order = target,
            onDismiss = { pendingReviewOrder = null },
            onSubmit = { rating, comment ->
                appViewModel.submitOrderReview(target.orderNumber, rating, comment)
                pendingReviewOrder = null
            }
        )
    }
}

@Composable
private fun OrderTabButton(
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
            .padding(vertical = 10.dp),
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
private fun OrderCardItem(
    order: OrderSummary,
    onViewDetailsClick: () -> Unit,
    onPaymentClick: () -> Unit,
    onCancelClick: () -> Unit,
    onReorderClick: () -> Unit,
    onReviewClick: () -> Unit
) {
    val badgeBg = when (order.currentStatus) {
        OrderStatusStep.COMPLETED -> SuccessGreenContainer
        OrderStatusStep.CANCELLED -> ErrorRedContainer
        else -> OrangeContainer
    }
    val badgeText = when (order.currentStatus) {
        OrderStatusStep.COMPLETED -> SuccessGreen
        OrderStatusStep.CANCELLED -> ErrorRed
        else -> PrimaryOrange
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onViewDetailsClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${order.orderNumber} • ${order.orderDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText,
                    fontWeight = FontWeight.Bold
                )
                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Text(
                        text = order.currentStatus.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeText,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = order.packageName,
                style = MaterialTheme.typography.titleMedium,
                color = PrimaryText,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Start: ${order.rentalStartDate} (${order.rentalDurationDays} ${if (order.rentalDurationDays == 1) "day" else "days"})",
                style = MaterialTheme.typography.labelSmall,
                color = DarkBrown,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Delivery: ${order.deliverySchedule}\nPickup: ${order.pickupSchedule}",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
            Text(
                text = "Payment: ${order.paymentStatus.label} • DP ${CurrencyUtils.formatRupiah(order.dpAmount)} / Rem ${CurrencyUtils.formatRupiah(order.remainingAmount)}",
                style = MaterialTheme.typography.labelSmall,
                color = DarkBrown
            )

            order.userReviewRating?.let { stars ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = PrimaryOrange, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Your review: $stars/5 ${order.userReviewComment.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SuccessGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = CurrencyUtils.formatRupiah(order.totalBaraboxPayment),
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryOrange,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (order.canCancel) {
                        TextButton(
                            onClick = onCancelClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Cancel", color = ErrorRed, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (!order.currentStatus.isActiveStatus) {
                        OutlinedButton(
                            onClick = onReorderClick,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, DarkBrown),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBrown),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Reorder", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        if (order.canReview) {
                            Button(
                                onClick = onReviewClick,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange, contentColor = PureWhite),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Review", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onPaymentClick,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, PrimaryOrange),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Outlined.Receipt, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Receipt", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onViewDetailsClick,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange, contentColor = PureWhite),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Track", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderReviewDialog(
    order: OrderSummary,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit
) {
    var rating by rememberSaveable { mutableIntStateOf(5) }
    var comment by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Review ${order.packageName}", color = PrimaryText, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "$star stars",
                                tint = PrimaryOrange,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Share your BBQ experience (optional)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SecondaryText) }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(rating, comment) }) {
                Text("Submit Review", color = PrimaryOrange, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun OrderTrackingScreen(
    orderNumber: String,
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onOpenPaymentDetails: (String) -> Unit = {}
) {
    val orders by appViewModel.orders.collectAsStateWithLifecycle()
    val paymentSummaries by appViewModel.paymentSummaries.collectAsStateWithLifecycle()
    val trackingMap by appViewModel.trackingSnapshots.collectAsStateWithLifecycle()
    val returnRecords by appViewModel.returnRecords.collectAsStateWithLifecycle()
    val order = orders.find { it.orderNumber == orderNumber }
    val paymentSummary = paymentSummaries[orderNumber]
    val snapshot = trackingMap[orderNumber] ?: appViewModel.repository.getEffectiveTrackingSnapshot(orderNumber)
    val returnRecord = returnRecords[orderNumber]

    // Polling fallback while tracking an active order (cancels automatically on leave)
    LaunchedEffect(orderNumber, order?.isActive) {
        if (order?.isActive == true) {
            while (true) {
                appViewModel.pollOrderTrackingOnce(orderNumber)
                delay(10_000L)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Order Details & Tracking",
            subtitle = orderNumber,
            onBackClick = onBackClick
        )

        if (order == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                BaraBoxEmptyState(
                    title = "Order not found",
                    description = "We couldn't find order $orderNumber.",
                    actionLabel = "Go Back",
                    onActionClick = onBackClick
                )
            }
            return
        }

        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Order Header, Addresses & Payment Summary
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = DarkBrown) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = order.packageName,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Delivery Address: ${order.locationName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.88f)
                        )
                        Text(
                            text = "Pickup Address: ${order.pickupAddress}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "Schedule: ${order.deliverySchedule} → Pickup ${order.pickupSchedule}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryOrange,
                            fontWeight = FontWeight.SemiBold
                        )
                        HorizontalDivider(color = PureWhite.copy(alpha = 0.16f), modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Total: ${CurrencyUtils.formatRupiah(order.totalBaraboxPayment)} (DP ${CurrencyUtils.formatRupiah(order.dpAmount)} / Rem ${CurrencyUtils.formatRupiah(order.remainingAmount)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite
                                )
                                Text(
                                    text = "Status: ${paymentSummary?.paymentStatus?.label ?: order.paymentStatus.label} • ${if (paymentSummary?.isHandoverAllowed == true) "Handover Unlocked" else "Handover Locked"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (paymentSummary?.isHandoverAllowed == true) SuccessGreenContainer else PrimaryOrange,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onOpenPaymentDetails(order.orderNumber) },
                                shape = RoundedCornerShape(50),
                                color = PrimaryOrange
                            ) {
                                Text(
                                    text = "Receipts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Driver Arrived -> Remaining 50% Payment Prompt (Handover blocked until FULLY_PAID)
            if (snapshot?.requiresRemainingPaymentOnArrival == true) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = OrangeContainer,
                        border = BorderStroke(1.5.dp, PrimaryOrange)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = PrimaryOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Driver Arrived — Complete Remaining 50% Payment",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Please pay the remaining ${CurrencyUtils.formatRupiah(order.remainingAmount)} before equipment handover. Handover unlocks automatically once backend verifies payment.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBrown
                            )
                            Button(
                                onClick = { onOpenPaymentDetails(order.orderNumber) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange, contentColor = PureWhite),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Pay Remaining 50% (${CurrencyUtils.formatRupiah(order.remainingAmount)})",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Live Driver GPS Map (ONLY when actual verified GPS coordinates exist — never fabricated)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (order.currentStatus.isPickupPhase) "Pickup Tracking" else "Delivery Tracking",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = HomeBackground,
                                border = BorderStroke(1.dp, WarmDivider)
                            ) {
                                Text(
                                    text = snapshot?.connectionMode?.label ?: "Last Verified Status",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        snapshot?.driverInfo?.let { driver ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.LocalShipping,
                                    contentDescription = null,
                                    tint = PrimaryOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Driver: ${driver.name} (${driver.vehiclePlate}) • ${driver.phone}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = "Latest verified status: ${order.currentStatus.title} • Updated ${snapshot?.lastUpdatedAt ?: order.orderDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )

                        val liveLoc = snapshot?.verifiedLocation
                        if (snapshot?.hasLiveGps == true && liveLoc != null) {
                            LiveDriverLocationMap(
                                latitude = liveLoc.latitude,
                                longitude = liveLoc.longitude,
                                label = snapshot.driverInfo?.name ?: "BaraBox Driver",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(176.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = HomeBackground,
                                border = BorderStroke(1.dp, WarmDivider)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.GpsOff,
                                        contentDescription = null,
                                        tint = SecondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Live driver GPS is currently unavailable. Showing the latest verified order status and timestamp above.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Equipment Return & Inspection Summary Card (visible during pickup/inspection/completed)
            if (returnRecord != null || order.currentStatus.isPickupPhase) {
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Equipment Return & Inspection",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PrimaryText,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (returnRecord?.hasIssues == true) ErrorRedContainer else SuccessGreenContainer
                                ) {
                                    Text(
                                        text = returnRecord?.inspectionStatus?.label ?: order.currentStatus.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (returnRecord?.hasIssues == true) ErrorRed else SuccessGreen,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Pickup: ${order.pickupSchedule} • ${order.pickupAddress}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )

                            if (returnRecord != null) {
                                if (returnRecord.items.isNotEmpty()) {
                                    returnRecord.items.forEach { eq ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${eq.equipmentName} (exp. ${eq.expectedQuantity})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DarkBrown,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = buildString {
                                                    append("OK: ${eq.returnedUsableQuantity}")
                                                    if (eq.damagedQuantity > 0) append(" • Dmg: ${eq.damagedQuantity}")
                                                    if (eq.missingQuantity > 0) append(" • Miss: ${eq.missingQuantity}")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (eq.hasIssue) ErrorRed else SuccessGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                if (returnRecord.hasIssues) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = ErrorRedContainer) {
                                        Text(
                                            text = "Inspection flagged ${returnRecord.totalDamaged} damaged and ${returnRecord.totalMissing} missing item(s). ${returnRecord.inspectionNotes}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ErrorRed,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else if (returnRecord.inspectionNotes.isNotBlank()) {
                                    Text(
                                        text = "Inspection note: ${returnRecord.inspectionNotes}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown
                                    )
                                }
                                returnRecord.inspectedAt?.let { ts ->
                                    Text(
                                        text = "Inspected by ${returnRecord.staffResponsible ?: "BaraBox Ops"} • $ts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText
                                    )
                                }
                            } else {
                                Text(
                                    text = "Waiting for pickup collection and staff inspection before completing order.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                            }
                        }
                    }
                }
            }

            // Itemized Package / Custom Equipment Snapshot
            if (order.items.isNotEmpty()) {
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
                            Text(
                                text = "Ordered Items (${order.rentalDurationDays} ${if (order.rentalDurationDays == 1) "day" else "days"})",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold
                            )
                            order.items.forEach { line ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${line.quantity}x ${line.name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DarkBrown,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = CurrencyUtils.formatRupiah(line.unitPrice * line.quantity),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PrimaryText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Status Timeline
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Order Status Timeline",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        if (order.currentStatus == OrderStatusStep.CANCELLED) {
                            Surface(shape = RoundedCornerShape(10.dp), color = ErrorRedContainer) {
                                Text(
                                    text = "This order has been cancelled.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorRed,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            BaraBoxOrderStatusTimeline(currentStatus = order.currentStatus)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveDriverLocationMap(
    latitude: Double,
    longitude: Double,
    label: String,
    modifier: Modifier = Modifier
) {
    if (LocalInspectionMode.current) {
        Box(
            modifier = modifier.background(Color(0xFFE7EEDB)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "Driver GPS Map ($label)", style = MaterialTheme.typography.labelSmall, color = DarkBrown)
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        Configuration.getInstance().userAgentValue = context.packageName
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(15.0)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { mapView },
        update = { view ->
            view.overlays.clear()
            val point = GeoPoint(latitude, longitude)
            val marker = Marker(view).apply {
                position = point
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = label
            }
            view.overlays.add(marker)
            view.controller.animateTo(point)
            view.invalidate()
        }
    )
}

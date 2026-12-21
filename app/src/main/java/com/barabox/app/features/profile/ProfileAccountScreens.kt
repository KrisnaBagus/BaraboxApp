package com.barabox.app.features.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.barabox.app.core.components.BaraBoxPrimaryButton
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.DeepOrange
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.ErrorRedContainer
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
import com.barabox.app.data.model.PaymentStage
import com.barabox.app.data.model.TransactionStatus
import com.barabox.app.viewmodel.BaraboxAppViewModel

@Composable
fun PaymentHistoryScreen(
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onOpenOrderPayment: (String) -> Unit
) {
    // Observe paymentSummaries & orders so list stays reactive
    val summaries by appViewModel.paymentSummaries.collectAsState()
    val orders by appViewModel.orders.collectAsState()
    val allEntries = remember(summaries, orders) { appViewModel.getUserPaymentHistory() }
    var stageFilter by remember { mutableStateOf<PaymentStage?>(null) }

    val filtered = remember(allEntries, stageFilter) {
        if (stageFilter == null) allEntries else allEntries.filter { it.stage == stageFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Payment History",
            subtitle = "50% DP & Remaining Balance Transactions",
            onBackClick = onBackClick
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(null to "All", PaymentStage.DP to "50% DP", PaymentStage.REMAINING to "Remaining 50%").forEach { (stage, label) ->
                FilterChip(
                    selected = stageFilter == stage,
                    onClick = { stageFilter = stage },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrimaryOrange,
                        selectedLabelColor = PureWhite
                    )
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyProfileListState(
                title = "No Payment Records Yet",
                message = "Completed down payments and remaining balance receipts for your orders will appear here."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { "${it.orderNumber}_${it.transactionReference}" }) { entry ->
                    val isPaid = entry.status == TransactionStatus.PAID
                    val badgeBg = if (isPaid) SuccessGreenContainer else OrangeContainer
                    val badgeColor = if (isPaid) SuccessGreen else DeepOrange

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, WarmDivider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenOrderPayment(entry.orderNumber) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Receipt,
                                        contentDescription = null,
                                        tint = PrimaryOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = entry.orderNumber,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkBrown
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeBg
                                ) {
                                    Text(
                                        text = entry.status.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = entry.packageOrTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${entry.stage.label} • ${entry.method.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                                Text(
                                    text = CurrencyUtils.formatRupiah(entry.amount),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepOrange
                                )
                            }
                            Text(
                                text = "Date: ${entry.paidAt}" + (entry.receiptNumber?.let { " • Receipt: $it" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun SavedSpotsScreen(
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onOpenSpotDetail: (String) -> Unit,
    onExploreSpots: () -> Unit
) {
    val spots by appViewModel.spots.collectAsState()
    val favoriteIds by appViewModel.favoriteSpotIds.collectAsState()
    val savedSpots = remember(spots, favoriteIds) { spots.filter { it.id in favoriteIds } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Saved BBQ Spots",
            subtitle = "${savedSpots.size} bookmarked locations",
            onBackClick = onBackClick
        )

        if (savedSpots.isEmpty()) {
            EmptyProfileListState(
                title = "No Saved Spots Yet",
                message = "Bookmark villas or highland BBQ spots in Batu & Malang to access them quickly here.",
                actionLabel = "Explore BBQ Spots",
                onAction = onExploreSpots
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(savedSpots, key = { it.id }) { spot ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, WarmDivider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenSpotDetail(spot.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = spot.imageUrl,
                                contentDescription = spot.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = spot.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = PrimaryOrange,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = spot.area,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryText
                                    )
                                }
                                Text(
                                    text = spot.bbqPermissionStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            IconButton(onClick = { appViewModel.toggleFavoriteSpot(spot.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = "Remove saved spot",
                                    tint = PrimaryOrange
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritePackagesScreen(
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onOpenPackageDetail: (String) -> Unit,
    onBrowsePackages: () -> Unit
) {
    val packages by appViewModel.packages.collectAsState()
    val favoriteIds by appViewModel.favoritePackageIds.collectAsState()
    val favPackages = remember(packages, favoriteIds) { packages.filter { it.id in favoriteIds } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Favorite BBQ Packages",
            subtitle = "${favPackages.size} saved packages",
            onBackClick = onBackClick
        )

        if (favPackages.isEmpty()) {
            EmptyProfileListState(
                title = "No Favorite Packages Yet",
                message = "Tap the heart icon on any ready-made BaraBox BBQ package to save it for future trips.",
                actionLabel = "Browse BBQ Packages",
                onAction = onBrowsePackages
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favPackages, key = { it.id }) { pkg ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, WarmDivider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenPackageDetail(pkg.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = pkg.imageUrl,
                                contentDescription = pkg.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pkg.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pkg.capacityPeople} people • ${pkg.summaryHighlight}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = CurrencyUtils.formatRupiah(pkg.price),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepOrange
                                )
                            }
                            IconButton(onClick = { appViewModel.toggleFavoritePackage(pkg.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "Remove favorite package",
                                    tint = ErrorRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyProfileListState(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, WarmDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkBrown
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )
                if (!actionLabel.isNullOrBlank() && onAction != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    BaraBoxPrimaryButton(text = actionLabel, onClick = onAction)
                }
            }
        }
    }
}

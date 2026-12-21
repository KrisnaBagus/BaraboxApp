package com.barabox.app.features.spots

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.barabox.app.core.components.BaraBoxEmptyState
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.CurrencyUtils
import com.barabox.app.data.local.BaraboxMockData
import com.barabox.app.data.model.BbqSpot
import com.barabox.app.data.model.EquipmentCategory
import com.barabox.app.data.model.EquipmentItem
import com.barabox.app.features.home.NotificationsDialog
import com.barabox.app.viewmodel.AppNotification
import com.barabox.app.viewmodel.BaraboxAppViewModel

private val AreaFilterOptions = listOf("All Areas", "Batu", "Malang")
private val TypeFilterOptions = listOf("All Types", "Villa", "Hill & Forest", "Waterfalls")

@Composable
fun SpotsAndGearScreen(
    appViewModel: BaraboxAppViewModel,
    initialTab: SpotsGearTab = SpotsGearTab.SPOTS,
    onOpenSpotDetail: (String) -> Unit,
    onOpenEquipmentDetail: (String) -> Unit,
    onReviewSelectedGear: () -> Unit = {}
) {
    val spots by appViewModel.spots.collectAsStateWithLifecycle()
    val equipment by appViewModel.equipment.collectAsStateWithLifecycle()
    val cart by appViewModel.cart.collectAsStateWithLifecycle()
    val notifications by appViewModel.notifications.collectAsStateWithLifecycle()

    SpotsAndGearContent(
        spots = spots,
        equipment = equipment,
        cartEquipmentQuantities = cart.equipmentQuantities,
        notifications = notifications,
        initialTab = initialTab,
        onMarkNotificationsRead = appViewModel::markAllNotificationsRead,
        onOpenSpotDetail = onOpenSpotDetail,
        onOpenEquipmentDetail = onOpenEquipmentDetail,
        onUpdateEquipmentQuantity = { id, delta ->
            appViewModel.addEquipmentToCart(id, delta)
        },
        onReviewSelectedGear = onReviewSelectedGear
    )
}

@Composable
fun SpotsAndGearContent(
    spots: List<BbqSpot>,
    equipment: List<EquipmentItem>,
    cartEquipmentQuantities: Map<String, Int>,
    notifications: List<AppNotification>,
    initialTab: SpotsGearTab = SpotsGearTab.SPOTS,
    onMarkNotificationsRead: () -> Unit,
    onOpenSpotDetail: (String) -> Unit,
    onOpenEquipmentDetail: (String) -> Unit,
    onUpdateEquipmentQuantity: (String, Int) -> Unit,
    onReviewSelectedGear: () -> Unit = {}
) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedAreaFilter by rememberSaveable { mutableStateOf("All Areas") }
    var selectedTypeFilter by rememberSaveable { mutableStateOf("All Types") }
    var selectedGearFilter by rememberSaveable { mutableStateOf(EquipmentCategory.ALL.label) }
    var showNotificationsDialog by rememberSaveable { mutableStateOf(false) }
    var showExpandedMapDialog by rememberSaveable { mutableStateOf(false) }

    val trimmedQuery = searchQuery.trim()
    val hasUnread = notifications.any { !it.isRead }

    // Combined filtering: Area + Type + Search query
    val filteredSpots = spots.filter { spot ->
        val matchesArea = when (selectedAreaFilter) {
            "All Areas" -> true
            "Batu" -> spot.area.contains("Batu", ignoreCase = true)
            "Malang" -> spot.area.contains("Malang", ignoreCase = true)
            else -> true
        }
        val matchesType = when (selectedTypeFilter) {
            "All Types" -> true
            "Villa" -> spot.isVilla
            "Hill & Forest" -> !spot.isVilla && (
                spot.category.contains("Hill", ignoreCase = true) ||
                    spot.category.contains("Pine", ignoreCase = true) ||
                    spot.category.contains("Forest", ignoreCase = true)
                )
            "Waterfalls" -> spot.category.contains("Waterfall", ignoreCase = true) ||
                spot.name.contains("Coban", ignoreCase = true)
            else -> true
        }
        val matchesQuery = trimmedQuery.isEmpty() ||
            spot.name.contains(trimmedQuery, ignoreCase = true) ||
            spot.area.contains(trimmedQuery, ignoreCase = true) ||
            spot.category.contains(trimmedQuery, ignoreCase = true) ||
            spot.bbqPermissionStatus.contains(trimmedQuery, ignoreCase = true) ||
            spot.facilities.any { it.contains(trimmedQuery, ignoreCase = true) }

        matchesArea && matchesType && matchesQuery
    }

    val filteredGear = equipment.filter { item ->
        val matchesCategory = selectedGearFilter == EquipmentCategory.ALL.label ||
            item.category.label.equals(selectedGearFilter, ignoreCase = true)
        val matchesQuery = trimmedQuery.isEmpty() ||
            item.name.contains(trimmedQuery, ignoreCase = true) ||
            item.description.contains(trimmedQuery, ignoreCase = true)
        matchesCategory && matchesQuery
    }

    // Compute live selected gear totals
    val equipmentById = equipment.associateBy { it.id }
    val selectedEntries = cartEquipmentQuantities.filterValues { it > 0 }
    val totalSelectedUnits = selectedEntries.values.sum()
    val totalProductTypes = selectedEntries.size
    val totalRentalSubtotal = selectedEntries.entries.sumOf { (id, qty) ->
        (equipmentById[id]?.pricePerSession ?: 0) * qty
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (totalSelectedUnits > 0) 96.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SpotsAndGearHeader(
                    hasUnreadNotifications = hasUnread,
                    onNotificationClick = { showNotificationsDialog = true }
                )
            }

            item {
                SpotsCapsuleSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it }
                )
            }

            item {
                SpotsGearSegmentedTabs(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
            }

            if (selectedTab == SpotsGearTab.SPOTS) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpotsFilterChipRow(
                            filters = AreaFilterOptions,
                            selectedFilter = selectedAreaFilter,
                            onSelectFilter = { selectedAreaFilter = it }
                        )
                        SpotsFilterChipRow(
                            filters = TypeFilterOptions,
                            selectedFilter = selectedTypeFilter,
                            onSelectFilter = { selectedTypeFilter = it }
                        )
                    }
                }

                item {
                    BatuMalangMapPreviewCard(
                        spots = filteredSpots,
                        onPinClick = onOpenSpotDetail,
                        onExpandMapClick = { showExpandedMapDialog = true }
                    )
                }

                item {
                    SpotsCuratedNoticeBanner(
                        text = "Estimasi HTM & perizinan BBQ dibayarkan langsung di lokasi masing-masing."
                    )
                }

                item {
                    Text(
                        text = "Daftar Tempat (${filteredSpots.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryText,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                if (filteredSpots.isEmpty()) {
                    item {
                        BaraBoxEmptyState(
                            title = "Tidak ada spot ditemukan",
                            description = "Coba ubah kombinasi filter area/tipe atau kata kunci pencarian.",
                            actionLabel = "Reset Filter",
                            onActionClick = {
                                selectedAreaFilter = "All Areas"
                                selectedTypeFilter = "All Types"
                                searchQuery = ""
                            }
                        )
                    }
                } else {
                    val spotRows = filteredSpots.chunked(2)
                    items(spotRows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CompactGridSpotCard(
                                spot = pair[0],
                                onViewSpotClick = { onOpenSpotDetail(pair[0].id) },
                                modifier = Modifier.weight(1f)
                            )
                            if (pair.size > 1) {
                                CompactGridSpotCard(
                                    spot = pair[1],
                                    onViewSpotClick = { onOpenSpotDetail(pair[1].id) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                item {
                    SpotsFilterChipRow(
                        filters = EquipmentCategory.entries.map { it.label },
                        selectedFilter = selectedGearFilter,
                        onSelectFilter = { selectedGearFilter = it }
                    )
                }

                item {
                    SpotsCuratedNoticeBanner(
                        text = "Seluruh perlengkapan BBQ dimiliki, disterilkan, diantar, dan dijemput langsung oleh tim BaraBox."
                    )
                }

                if (filteredGear.isEmpty()) {
                    item {
                        BaraBoxEmptyState(
                            title = "Perlengkapan tidak ditemukan",
                            description = "Coba pilih kategori lain atau hapus kata kunci pencarian.",
                            actionLabel = "Reset Filter",
                            onActionClick = {
                                selectedGearFilter = EquipmentCategory.ALL.label
                                searchQuery = ""
                            }
                        )
                    }
                } else {
                    items(filteredGear, key = { it.id }) { item ->
                        val qty = cartEquipmentQuantities[item.id] ?: 0
                        GearRentalCard(
                            item = item,
                            quantity = qty,
                            onIncrement = { onUpdateEquipmentQuantity(item.id, 1) },
                            onDecrement = { onUpdateEquipmentQuantity(item.id, -1) },
                            onCardClick = { onOpenEquipmentDetail(item.id) }
                        )
                    }
                }
            }
        }

        // Sticky Gear Selection Bar above Bottom Navigation when >= 1 item selected
        if (totalSelectedUnits > 0) {
            StickyGearSelectionBar(
                totalUnits = totalSelectedUnits,
                productTypeCount = totalProductTypes,
                subtotal = totalRentalSubtotal,
                onReviewClick = onReviewSelectedGear,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }

    if (showNotificationsDialog) {
        NotificationsDialog(
            notifications = notifications,
            onMarkAllRead = onMarkNotificationsRead,
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showExpandedMapDialog) {
        ExpandedBatuMalangMapDialog(
            spots = filteredSpots,
            onSelectSpot = onOpenSpotDetail,
            onDismiss = { showExpandedMapDialog = false }
        )
    }
}

@Composable
private fun StickyGearSelectionBar(
    totalUnits: Int,
    productTypeCount: Int,
    subtotal: Int,
    onReviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DarkBrown,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, WarmDivider.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$totalUnits items • $productTypeCount ${if (productTypeCount == 1) "type" else "types"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite.copy(alpha = 0.82f)
                )
                Text(
                    text = CurrencyUtils.formatRupiah(subtotal),
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = onReviewClick,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryOrange,
                    contentColor = PureWhite
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.height(40.dp)
            ) {
                Text(
                    text = "Review Selected Gear",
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

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SpotsAndGearPreview() {
    BaraboxTheme {
        SpotsAndGearContent(
            spots = BaraboxMockData.bbqSpots,
            equipment = BaraboxMockData.equipmentCatalog,
            cartEquipmentQuantities = mapOf("eq_grill_set" to 1, "eq_folding_chair" to 2),
            notifications = emptyList(),
            initialTab = SpotsGearTab.GEAR,
            onMarkNotificationsRead = {},
            onOpenSpotDetail = {},
            onOpenEquipmentDetail = {},
            onUpdateEquipmentQuantity = { _, _ -> },
            onReviewSelectedGear = {}
        )
    }
}

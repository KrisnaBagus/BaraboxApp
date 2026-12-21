package com.barabox.app.features.home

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.OrangeContainer
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.data.local.BaraboxMockData
import com.barabox.app.data.model.BbqPackage
import com.barabox.app.data.model.BbqSpot
import com.barabox.app.data.model.EquipmentItem
import com.barabox.app.features.spots.spotDrawableFor
import com.barabox.app.viewmodel.AppNotification
import com.barabox.app.viewmodel.BaraboxAppViewModel

@Composable
fun HomeDashboardScreen(
    appViewModel: BaraboxAppViewModel,
    onNavigateToPackages: () -> Unit,
    onOpenPackageDetail: (String) -> Unit,
    onOpenSpotDiscovery: () -> Unit,
    onOpenSpotDetail: (String) -> Unit,
    onOpenEquipmentCatalog: () -> Unit,
    onOpenEquipmentDetail: (String) -> Unit,
    onStartCustomBuilder: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenOrderDetail: (String) -> Unit
) {
    val packages by appViewModel.packages.collectAsStateWithLifecycle()
    val spots by appViewModel.spots.collectAsStateWithLifecycle()
    val equipment by appViewModel.equipment.collectAsStateWithLifecycle()
    val notifications by appViewModel.notifications.collectAsStateWithLifecycle()
    val showNavigationGuide by appViewModel.showNavigationGuidePopup.collectAsStateWithLifecycle()
    val session by appViewModel.session.collectAsStateWithLifecycle()
    val profile by appViewModel.userProfile.collectAsStateWithLifecycle()
    val displayName = profile.fullName.ifBlank { session.userName }

    HomeDashboardContent(
        userName = displayName,
        packages = packages,
        spots = spots,
        equipment = equipment,
        notifications = notifications,
        onMarkNotificationsRead = appViewModel::markAllNotificationsRead,
        onNavigateToPackages = onNavigateToPackages,
        onOpenPackageDetail = onOpenPackageDetail,
        onOpenSpotDiscovery = onOpenSpotDiscovery,
        onOpenSpotDetail = onOpenSpotDetail,
        onOpenEquipmentCatalog = onOpenEquipmentCatalog,
        onOpenEquipmentDetail = onOpenEquipmentDetail,
        onStartCustomBuilder = onStartCustomBuilder,
        onOpenOrders = onOpenOrders
    )
    // Navigation spotlight walkthrough is rendered at BaraboxAppRoot over the bottom nav bar
    val unusedFlag = showNavigationGuide
    if (unusedFlag && false) { /* handled at root */ }
}

@Composable
fun HomeDashboardContent(
    userName: String = "",
    packages: List<BbqPackage>,
    spots: List<BbqSpot>,
    equipment: List<EquipmentItem>,
    notifications: List<AppNotification>,
    onMarkNotificationsRead: () -> Unit,
    onNavigateToPackages: () -> Unit,
    onOpenPackageDetail: (String) -> Unit,
    onOpenSpotDiscovery: () -> Unit,
    onOpenSpotDetail: (String) -> Unit,
    onOpenEquipmentCatalog: () -> Unit,
    onOpenEquipmentDetail: (String) -> Unit,
    onStartCustomBuilder: () -> Unit,
    onOpenOrders: () -> Unit
) {
    var showNotificationsDialog by rememberSaveable { mutableStateOf(false) }
    val hasUnread = notifications.any { !it.isRead }
    val featuredPackage = packages.firstOrNull()
    val recommendedSpotRows = spots.take(4).chunked(2)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top App Bar (Brand Logo + Bell Icon)
        item {
            HomeTopBrandBar(
                hasUnreadNotifications = hasUnread,
                onNotificationClick = { showNotificationsDialog = true }
            )
        }

        // 2. Greeting Section
        item {
            HomeGreetingSection(userName = userName)
        }

        // 3. Hero Banner Card ("Plan Your Perfect BBQ Getaway!")
        item {
            HomeHeroGetawayCard(onExploreNowClick = onNavigateToPackages)
        }

        // 4. 4-Column Quick Navigation Grid
        item {
            HomeQuickNavGrid(
                onPackagesClick = onNavigateToPackages,
                onSpotsAndGearClick = onOpenSpotDiscovery,
                onCustomBuilderClick = onStartCustomBuilder,
                onOrdersClick = onOpenOrders
            )
        }

        // 5. Featured Horizontal Banner (Auto-Rotating Animated Package Carousel)
        item {
            HomeButcherPackSplitBanner(
                packages = packages,
                onOpenPackageDetail = onOpenPackageDetail
            )
        }

        // 6. Recommended Spots Section (2-column grid + "See All →")
        item {
            HomeSectionHeaderRow(
                title = "Recommended Spots",
                actionLabel = "See All →",
                onActionClick = onOpenSpotDiscovery
            )
        }

        items(recommendedSpotRows, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeRecommendedSpotGridCard(
                    spot = pair[0],
                    fallbackRes = spotDrawableFor(pair[0]),
                    onClick = { onOpenSpotDetail(pair[0].id) },
                    modifier = Modifier.weight(1f)
                )
                if (pair.size > 1) {
                    HomeRecommendedSpotGridCard(
                        spot = pair[1],
                        fallbackRes = spotDrawableFor(pair[1]),
                        onClick = { onOpenSpotDetail(pair[1].id) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // 7. Popular BBQ Gear Section (Title + Subtitle + Compact Horizontal Strip)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeSectionHeaderRow(
                    title = "Popular BBQ Gear",
                    subtitle = "Explore equipment for your next BBQ experience.",
                    actionLabel = "See All →",
                    onActionClick = onOpenEquipmentCatalog
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(equipment, key = { it.id }) { gear ->
                        HomeCompactGearCard(
                            item = gear,
                            onClick = { onOpenEquipmentDetail(gear.id) }
                        )
                    }
                }
            }
        }
    }

    if (showNotificationsDialog) {
        NotificationsDialog(
            notifications = notifications,
            onMarkAllRead = onMarkNotificationsRead,
            onDismiss = { showNotificationsDialog = false }
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun HomeDashboardPreview() {
    BaraboxTheme {
        HomeDashboardContent(
            packages = BaraboxMockData.readyMadePackages,
            spots = BaraboxMockData.bbqSpots,
            equipment = BaraboxMockData.equipmentCatalog,
            notifications = listOf(
                AppNotification("1", "Delivery On The Way", "Your BBQ box is arriving soon.", "10m ago", false)
            ),
            onMarkNotificationsRead = {},
            onNavigateToPackages = {},
            onOpenPackageDetail = {},
            onOpenSpotDiscovery = {},
            onOpenSpotDetail = {},
            onOpenEquipmentCatalog = {},
            onOpenEquipmentDetail = {},
            onStartCustomBuilder = {},
            onOpenOrders = {}
        )
    }
}

package com.barabox.app.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.barabox.app.core.components.BaraBoxBottomNavigation
import com.barabox.app.core.components.BaraBoxLogo
import com.barabox.app.core.components.BaraBoxNavItem
import com.barabox.app.core.components.BaraBoxPrimaryButton
import com.barabox.app.core.components.BaraBoxSecondaryButton
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.CharcoalBlack
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.EmberRed
import com.barabox.app.core.theme.MutedText
import com.barabox.app.core.theme.OrangeContainer
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.WarmCream
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.features.address.AddressFormScreen
import com.barabox.app.features.address.SavedAddressesScreen
import com.barabox.app.features.auth.AuthViewModel
import com.barabox.app.features.auth.ForgotPasswordScreen
import com.barabox.app.features.auth.LoginScreen
import com.barabox.app.features.auth.RegisterScreen
import com.barabox.app.features.builder.CustomBuilderScreen
import com.barabox.app.features.checkout.TwoStagePaymentScreen
import com.barabox.app.features.equipment.EquipmentDetailScreen
import com.barabox.app.features.equipment.GearSelectionScreen
import com.barabox.app.features.equipment.RentalConfigScreen
import com.barabox.app.features.equipment.RentalOrderSummaryScreen
import com.barabox.app.features.home.HomeDashboardScreen
import com.barabox.app.features.orders.OrderTrackingScreen
import com.barabox.app.features.orders.OrdersScreen
import com.barabox.app.features.packages.PackageDetailScreen
import com.barabox.app.features.packages.PackagesCatalogScreen
import com.barabox.app.features.profile.CompleteProfileScreen
import com.barabox.app.features.profile.ContactUsScreen
import com.barabox.app.features.profile.EditProfileScreen
import com.barabox.app.features.profile.FaqScreen
import com.barabox.app.features.profile.FavoritePackagesScreen
import com.barabox.app.features.profile.HelpCenterScreen
import com.barabox.app.features.profile.LegalDocumentScreen
import com.barabox.app.features.profile.NotificationSettingsScreen
import com.barabox.app.features.profile.PaymentHistoryScreen
import com.barabox.app.features.profile.PrivacyAndSecurityScreen
import com.barabox.app.features.profile.ProfileScreen
import com.barabox.app.features.profile.SavedSpotsScreen
import com.barabox.app.features.spots.SpotDetailsScreen
import com.barabox.app.features.spots.SpotsAndGearScreen
import com.barabox.app.features.spots.SpotsGearTab
import com.barabox.app.viewmodel.BaraboxAppViewModel

@Composable
fun BaraboxAppRoot(
    appViewModel: BaraboxAppViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute in BaraboxRoutes.bottomNavRoutes
    val selectedTab = when (currentRoute) {
        BaraboxRoutes.HOME -> BaraBoxNavItem.HOME
        BaraboxRoutes.SPOT_DISCOVERY, BaraboxRoutes.EQUIPMENT_CATALOG -> BaraBoxNavItem.SPOTS_GEAR
        BaraboxRoutes.BUILDER_STEP_1 -> BaraBoxNavItem.BUILDER
        BaraboxRoutes.MY_ORDERS -> BaraBoxNavItem.ORDERS
        BaraboxRoutes.PROFILE -> BaraBoxNavItem.PROFILE
        else -> BaraBoxNavItem.HOME
    }

    val showNavigationGuide by appViewModel.showNavigationGuidePopup.collectAsState()
    val session by appViewModel.session.collectAsState()
    val profile by appViewModel.userProfile.collectAsState()
    val displayName = profile.fullName.ifBlank { session.userName }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = WarmCream,
            bottomBar = {
                if (showBottomBar) {
                    BaraBoxBottomNavigation(
                        selectedItem = selectedTab,
                        onItemSelected = { item ->
                            val destination = when (item) {
                                BaraBoxNavItem.HOME -> BaraboxRoutes.HOME
                                BaraBoxNavItem.SPOTS_GEAR -> BaraboxRoutes.SPOT_DISCOVERY
                                BaraBoxNavItem.BUILDER -> BaraboxRoutes.BUILDER_STEP_1
                                BaraBoxNavItem.ORDERS -> BaraboxRoutes.MY_ORDERS
                                BaraBoxNavItem.PROFILE -> BaraboxRoutes.PROFILE
                            }
                            navController.navigateSingleTop(destination)
                        }
                    )
                }
            }
        ) { innerPadding ->
            BaraboxNavHost(
                navController = navController,
                appViewModel = appViewModel,
                modifier = Modifier.padding(innerPadding)
            )
        }

        if (showNavigationGuide && showBottomBar) {
            BottomNavSpotlightGuideOverlay(
                userName = displayName,
                onFinish = appViewModel::dismissNavigationGuidePopup
            )
        }
    }
}

private data class NavSpotlightStep(
    val navItem: BaraBoxNavItem,
    val icon: ImageVector,
    val title: String,
    val summary: String,
    val howToUse: List<String>
)

@Composable
private fun BottomNavSpotlightGuideOverlay(
    userName: String,
    onFinish: () -> Unit
) {
    val steps = remember {
        listOf(
            NavSpotlightStep(
                navItem = BaraBoxNavItem.HOME,
                icon = Icons.Outlined.Home,
                title = "Home (Beranda)",
                summary = "Pusat akses cepat paket BBQ siap pakai, rekomendasi spot, & notifikasi pesanan.",
                howToUse = listOf(
                    "Ketuk kartu 'Butcher & Grill Pack' atau 'BBQ Packages' untuk lihat paket siap pakai.",
                    "Ketuk ikon lonceng di kanan atas untuk cek notifikasi pesanan & pengiriman.",
                    "Pilih rekomendasi spot populer untuk langsung melihat detail lokasi."
                )
            ),
            NavSpotlightStep(
                navItem = BaraBoxNavItem.SPOTS_GEAR,
                icon = Icons.Outlined.Explore,
                title = "Spots & Gear",
                summary = "Cari lokasi BBQ di Batu/Malang lewat peta interaktif & sewa alat satuan.",
                howToUse = listOf(
                    "Tab BBQ Spots: filter area/tipe, klik marker peta, atau buka langsung di Google Maps.",
                    "Tab BBQ Gear: pilih alat (grill, kursi, meja, matras, lampu) lalu atur jumlah (- / +).",
                    "Tekan 'Review Selected Gear' di bawah untuk lanjut pilih tanggal sewa."
                )
            ),
            NavSpotlightStep(
                navItem = BaraBoxNavItem.BUILDER,
                icon = Icons.Outlined.Tune,
                title = "Builder (Custom BBQ)",
                summary = "Rakit sendiri paket BBQ sesuai kebutuhan acara dengan total harga otomatis.",
                howToUse = listOf(
                    "Pilih kategori peralatan, daging Butcher Pack, sosis, briket, dan minuman.",
                    "Atur jumlah tiap item (stok dicek otomatis agar tidak melebihi ketersediaan).",
                    "Lanjut ke kalender sewa, pilih slot kirim & jemput, lalu checkout."
                )
            ),
            NavSpotlightStep(
                navItem = BaraBoxNavItem.ORDERS,
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                title = "Orders (Pesanan)",
                summary = "Pantau pesanan aktif, pembayaran 50% DP & 50% pelunasan, serta riwayat sewa.",
                howToUse = listOf(
                    "Tab Active Orders: ketuk 'Receipt' untuk bayar 50% DP atau 50% pelunasan saat kurir tiba.",
                    "Ketuk 'Track' untuk melihat timeline pengiriman & inspeksi pengembalian alat.",
                    "Tab Order History: lihat pesanan selesai, pesan ulang (Reorder), atau beri ulasan."
                )
            ),
            NavSpotlightStep(
                navItem = BaraBoxNavItem.PROFILE,
                icon = Icons.Outlined.Person,
                title = "Profile (Akun Saya)",
                summary = "Kelola data diri, alamat pengiriman, riwayat pembayaran, favorit, & bantuan.",
                howToUse = listOf(
                    "Ketuk 'Edit Profile' untuk ubah foto, nama, nomor HP, atau ganti password.",
                    "Buka 'My Addresses' untuk menambah alamat & pin titik lokasi pengiriman di peta.",
                    "Akses 'Payment History', 'Saved BBQ Spots', 'Favorite Packages', atau Logout."
                )
            )
        )
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    val step = steps[currentIndex]
    val isLast = currentIndex == steps.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { /* consume backdrop taps */ }
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Tooltip Explanation Card right above the highlighted nav bar
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhite,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, PrimaryOrange.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = OrangeContainer
                        ) {
                            Text(
                                text = "Panduan Fitur ${currentIndex + 1}/${steps.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryOrange,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (currentIndex == 0 && userName.isNotBlank()) {
                            Text(
                                text = "Halo, $userName!",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = DarkBrown
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = PrimaryOrange,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = step.title,
                                    tint = PureWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkBrown
                            )
                            Text(
                                text = step.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WarmCream,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Cara Penggunaan:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkBrown
                            )
                            step.howToUse.forEachIndexed { idx, tip ->
                                Text(
                                    text = "${idx + 1}. $tip",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                        }
                    }

                    // Progress dots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        steps.indices.forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(if (idx == currentIndex) 9.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == currentIndex) PrimaryOrange else WarmDivider)
                            )
                        }
                    }

                    // Skip on LEFT, Next / Mulai on RIGHT
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onFinish) {
                            Text(
                                text = "Skip",
                                color = SecondaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Button(
                            onClick = {
                                if (isLast) onFinish() else currentIndex += 1
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryOrange,
                                contentColor = PureWhite
                            )
                        ) {
                            Text(
                                text = if (isLast) "Mulai" else "Next",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Pointer arrow aligned directly above the active bottom-nav item
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                steps.indices.forEach { idx ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (idx == currentIndex) {
                            Text(
                                text = "▼",
                                color = PrimaryOrange,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Spotlight Bottom Navigation Bar highlighting the active feature tab
            Surface(
                color = PureWhite,
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.forEachIndexed { idx, item ->
                        val isActive = idx == currentIndex
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isActive) OrangeContainer else Color.Transparent)
                                .clickable { currentIndex = idx }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.navItem.label,
                                tint = if (isActive) PrimaryOrange else SecondaryText.copy(alpha = 0.45f),
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = item.navItem.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                color = if (isActive) PrimaryOrange else SecondaryText.copy(alpha = 0.45f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BaraboxNavHost(
    navController: NavHostController,
    appViewModel: BaraboxAppViewModel,
    modifier: Modifier = Modifier
) {
    val authViewModel: AuthViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = BaraboxRoutes.LOGIN,
        modifier = modifier
    ) {
        // Group A — Authentication (Opens directly on Login; no "Get Started" splash screen)
        composable(BaraboxRoutes.LOGIN) {
            LoginScreen(
                onNavigateToRegister = {
                    navController.navigate(BaraboxRoutes.REGISTER) {
                        launchSingleTop = true
                    }
                },
                onNavigateToForgotPassword = {
                    navController.navigate(BaraboxRoutes.FORGOT_PASSWORD) {
                        launchSingleTop = true
                    }
                },
                onLoginSuccess = { name, identifier ->
                    val authSession = authViewModel.consumeAuthSession()
                    if (authSession != null) {
                        appViewModel.applyAuthenticatedSession(
                            userId = authSession.userId,
                            name = authSession.name,
                            email = authSession.email,
                            phone = authSession.phone,
                            authToken = authSession.token
                        )
                        appViewModel.syncUserDataFromBackend()
                    } else {
                        appViewModel.signInMock(name, identifier)
                    }
                    val destination = if (appViewModel.userProfile.value.isProfileComplete) {
                        appViewModel.requestNavigationGuidePopup()
                        BaraboxRoutes.HOME
                    } else {
                        BaraboxRoutes.COMPLETE_PROFILE
                    }
                    navController.navigate(destination) {
                        popUpTo(BaraboxRoutes.LOGIN) { inclusive = true }
                    }
                },
                authViewModel = authViewModel
            )
        }
        composable(BaraboxRoutes.COMPLETE_PROFILE) {
            CompleteProfileScreen(
                appViewModel = appViewModel,
                onCompleted = {
                    appViewModel.requestNavigationGuidePopup()
                    navController.navigate(BaraboxRoutes.HOME) {
                        popUpTo(BaraboxRoutes.COMPLETE_PROFILE) { inclusive = true }
                    }
                }
            )
        }
        composable(BaraboxRoutes.REGISTER) {
            RegisterScreen(
                onNavigateToLogin = {
                    if (!navController.popBackStack(BaraboxRoutes.LOGIN, inclusive = false)) {
                        navController.navigate(BaraboxRoutes.LOGIN) {
                            launchSingleTop = true
                        }
                    }
                },
                onRegisterSuccess = { _, _ ->
                    // Return to Login screen so user genuinely signs in with their newly registered MySQL account
                    if (!navController.popBackStack(BaraboxRoutes.LOGIN, inclusive = false)) {
                        navController.navigate(BaraboxRoutes.LOGIN) {
                            launchSingleTop = true
                        }
                    }
                },
                authViewModel = authViewModel
            )
        }
        composable(BaraboxRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onBackToLogin = {
                    navController.popBackStack()
                },
                authViewModel = authViewModel
            )
        }

        // Phase 3 — Home Dashboard (Screen 04)
        composable(BaraboxRoutes.HOME) {
            HomeDashboardScreen(
                appViewModel = appViewModel,
                onNavigateToPackages = {
                    navController.navigate(BaraboxRoutes.PACKAGES_CATALOG)
                },
                onOpenPackageDetail = { packageId ->
                    navController.navigate(BaraboxRoutes.packageDetail(packageId))
                },
                onOpenSpotDiscovery = {
                    navController.navigateSingleTop(BaraboxRoutes.SPOT_DISCOVERY)
                },
                onOpenSpotDetail = { spotId ->
                    navController.navigate(BaraboxRoutes.spotDetail(spotId))
                },
                onOpenEquipmentCatalog = {
                    navController.navigate(BaraboxRoutes.EQUIPMENT_CATALOG)
                },
                onOpenEquipmentDetail = { equipmentId ->
                    navController.navigate(BaraboxRoutes.equipmentDetail(equipmentId))
                },
                onStartCustomBuilder = {
                    navController.navigateSingleTop(BaraboxRoutes.BUILDER_STEP_1)
                },
                onOpenOrders = {
                    navController.navigateSingleTop(BaraboxRoutes.MY_ORDERS)
                },
                onOpenOrderDetail = { orderNumber ->
                    navController.navigate(BaraboxRoutes.orderTracking(orderNumber))
                }
            )
        }

        // Phase 4 — Discovery & Catalog (Screens 05-10)
        composable(BaraboxRoutes.SPOT_DISCOVERY) {
            SpotsAndGearScreen(
                appViewModel = appViewModel,
                initialTab = SpotsGearTab.SPOTS,
                onOpenSpotDetail = { spotId ->
                    navController.navigate(BaraboxRoutes.spotDetail(spotId))
                },
                onOpenEquipmentDetail = { equipmentId ->
                    navController.navigate(BaraboxRoutes.equipmentDetail(equipmentId))
                },
                onReviewSelectedGear = {
                    navController.navigate(BaraboxRoutes.GEAR_SELECTION)
                }
            )
        }
        composable(BaraboxRoutes.SPOT_DETAIL) { backStackEntry ->
            val spotId = backStackEntry.arguments?.getString("spotId").orEmpty()
            SpotDetailsScreen(
                spotId = spotId,
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onPlanBbqHere = {
                    navController.navigateSingleTop(BaraboxRoutes.BUILDER_STEP_1)
                }
            )
        }
        composable(BaraboxRoutes.EQUIPMENT_CATALOG) {
            SpotsAndGearScreen(
                appViewModel = appViewModel,
                initialTab = SpotsGearTab.GEAR,
                onOpenSpotDetail = { spotId ->
                    navController.navigate(BaraboxRoutes.spotDetail(spotId))
                },
                onOpenEquipmentDetail = { equipmentId ->
                    navController.navigate(BaraboxRoutes.equipmentDetail(equipmentId))
                },
                onReviewSelectedGear = {
                    navController.navigate(BaraboxRoutes.GEAR_SELECTION)
                }
            )
        }
        composable(BaraboxRoutes.EQUIPMENT_DETAIL) { backStackEntry ->
            val equipmentId = backStackEntry.arguments?.getString("equipmentId").orEmpty()
            EquipmentDetailScreen(
                equipmentId = equipmentId,
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onReviewSelectedGear = {
                    navController.navigate(BaraboxRoutes.GEAR_SELECTION)
                }
            )
        }
        composable(BaraboxRoutes.GEAR_SELECTION) {
            GearSelectionScreen(
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onContinueToRentalConfig = {
                    navController.navigate(BaraboxRoutes.RENTAL_CONFIG)
                }
            )
        }
        composable(BaraboxRoutes.RENTAL_CONFIG) {
            RentalConfigScreen(
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onOpenSavedAddresses = {
                    navController.navigate(BaraboxRoutes.ADDRESS_PICKER)
                },
                onContinueToOrderSummary = {
                    navController.navigate(BaraboxRoutes.RENTAL_ORDER_SUMMARY)
                }
            )
        }
        composable(BaraboxRoutes.RENTAL_ORDER_SUMMARY) {
            RentalOrderSummaryScreen(
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onCheckoutConfirmed = { orderNumber ->
                    navController.navigate(BaraboxRoutes.paymentMethod(orderNumber)) {
                        popUpTo(BaraboxRoutes.SPOT_DISCOVERY) { inclusive = false }
                    }
                }
            )
        }
        composable(BaraboxRoutes.BUTCHER_CATALOG) {
            PhasePlaceholderScreen(
                title = "09 • Butcher & Grill Pack Catalog",
                phaseLabel = "Scheduled for Phase 4",
                description = "External F&B partner butcher catalog will be implemented in Phase 4.",
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(BaraboxRoutes.PACKAGES_CATALOG) {
            PackagesCatalogScreen(
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onOpenPackageDetail = { packageId ->
                    navController.navigate(BaraboxRoutes.packageDetail(packageId))
                },
                onOpenCustomBuilder = {
                    navController.navigateSingleTop(BaraboxRoutes.BUILDER_STEP_1)
                }
            )
        }
        composable(BaraboxRoutes.PACKAGE_DETAIL) { backStackEntry ->
            val packageId = backStackEntry.arguments?.getString("packageId").orEmpty()
            PackageDetailScreen(
                packageId = packageId,
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onSelectPackageAndSchedule = {
                    navController.navigate(BaraboxRoutes.RENTAL_CONFIG)
                }
            )
        }

        // Phase 5 — Custom BBQ Builder (Screens 11-14)
        composable(BaraboxRoutes.BUILDER_STEP_1) {
            CustomBuilderScreen(
                appViewModel = appViewModel,
                onContinueToRentalConfig = {
                    navController.navigate(BaraboxRoutes.RENTAL_CONFIG)
                },
                onOpenReadyMadePackages = {
                    navController.navigate(BaraboxRoutes.PACKAGES_CATALOG)
                }
            )
        }
        composable(BaraboxRoutes.BUILDER_STEP_2) {
            PhasePlaceholderScreen(
                title = "12 • Builder Step 2 — Equipment",
                phaseLabel = "Scheduled for Phase 5",
                description = "Seating and equipment selection will be implemented in Phase 5.",
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(BaraboxRoutes.BUILDER_STEP_3) {
            PhasePlaceholderScreen(
                title = "13 • Builder Step 3 — F&B Selection",
                phaseLabel = "Scheduled for Phase 5",
                description = "Butcher and grill F&B selection will be implemented in Phase 5.",
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(BaraboxRoutes.BUILDER_STEP_4) {
            PhasePlaceholderScreen(
                title = "14 • Builder Step 4 — Summary",
                phaseLabel = "Scheduled for Phase 5",
                description = "Custom package summary will be implemented in Phase 5.",
                onBackClick = { navController.popBackStack() }
            )
        }

        // Phase 6 — Booking & Orders (Screens 15-21)
        composable(BaraboxRoutes.ADDRESS_PICKER) {
            SavedAddressesScreen(
                appViewModel = appViewModel,
                selectForCheckout = true,
                onBackClick = { navController.popBackStack() },
                onAddAddress = {
                    navController.navigate(BaraboxRoutes.addressForm(null))
                },
                onEditAddress = { addressId ->
                    navController.navigate(BaraboxRoutes.addressForm(addressId))
                }
            )
        }
        composable(BaraboxRoutes.ADDRESS_FORM) { backStackEntry ->
            val addressId = backStackEntry.arguments?.getString("addressId")?.takeIf { it.isNotBlank() }
            AddressFormScreen(
                addressId = addressId,
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
        composable(BaraboxRoutes.SCHEDULER) {
            PhasePlaceholderScreen(
                title = "16 • Delivery & Pickup Scheduler",
                phaseLabel = "Scheduled for Phase 6",
                description = "Date, delivery time, and pickup scheduler will be implemented in Phase 6.",
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(BaraboxRoutes.PRICE_BREAKDOWN) {
            PhasePlaceholderScreen(
                title = "17 • Price Breakdown & Promo",
                phaseLabel = "Scheduled for Phase 6",
                description = "Checkout price breakdown and promo codes will be implemented in Phase 6.",
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(BaraboxRoutes.PAYMENT_METHOD) { backStackEntry ->
            val orderNumber = backStackEntry.arguments?.getString("orderNumber").orEmpty()
            TwoStagePaymentScreen(
                orderNumber = orderNumber,
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onOpenOrderTracking = { ord ->
                    navController.navigate(BaraboxRoutes.orderTracking(ord))
                },
                onNavigateToLogin = {
                    navController.navigate(BaraboxRoutes.LOGIN) {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(BaraboxRoutes.ORDER_CONFIRMATION) {
            PhasePlaceholderScreen(
                title = "19 • Order Confirmation",
                phaseLabel = "Scheduled for Phase 6",
                description = "Order confirmation screen will be implemented in Phase 6.",
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(BaraboxRoutes.MY_ORDERS) {
            OrdersScreen(
                appViewModel = appViewModel,
                onTrackOrder = { orderNumber ->
                    navController.navigate(BaraboxRoutes.orderTracking(orderNumber))
                },
                onOpenPaymentDetails = { orderNumber ->
                    navController.navigate(BaraboxRoutes.paymentMethod(orderNumber))
                },
                onReorderNavigate = {
                    navController.navigate(BaraboxRoutes.RENTAL_CONFIG)
                },
                onBrowseGear = {
                    navController.navigateSingleTop(BaraboxRoutes.EQUIPMENT_CATALOG)
                }
            )
        }
        composable(BaraboxRoutes.ORDER_TRACKING) { backStackEntry ->
            val orderNumber = backStackEntry.arguments?.getString("orderNumber").orEmpty()
            OrderTrackingScreen(
                orderNumber = orderNumber,
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onOpenPaymentDetails = { ord ->
                    navController.navigate(BaraboxRoutes.paymentMethod(ord))
                }
            )
        }

        // Phase 9 — User Profile & Account Settings
        composable(BaraboxRoutes.PROFILE) {
            ProfileScreen(
                appViewModel = appViewModel,
                onEditProfile = { navController.navigate(BaraboxRoutes.PROFILE_EDIT) },
                onOpenAddresses = { navController.navigate(BaraboxRoutes.ADDRESS_PICKER) },
                onOpenOrders = { navController.navigateSingleTop(BaraboxRoutes.MY_ORDERS) },
                onOpenPaymentHistory = { navController.navigate(BaraboxRoutes.PROFILE_PAYMENT_HISTORY) },
                onOpenSavedSpots = { navController.navigate(BaraboxRoutes.PROFILE_SAVED_SPOTS) },
                onOpenFavoritePackages = { navController.navigate(BaraboxRoutes.PROFILE_FAVORITE_PACKAGES) },
                onOpenNotificationSettings = { navController.navigate(BaraboxRoutes.PROFILE_NOTIFICATIONS) },
                onOpenPrivacySecurity = { navController.navigate(BaraboxRoutes.PROFILE_PRIVACY_SECURITY) },
                onOpenHelpCenter = { navController.navigate(BaraboxRoutes.PROFILE_HELP_CENTER) },
                onOpenFaq = { navController.navigate(BaraboxRoutes.PROFILE_FAQ) },
                onOpenContactUs = { navController.navigate(BaraboxRoutes.PROFILE_CONTACT_US) },
                onOpenPrivacyPolicy = { navController.navigate(BaraboxRoutes.PROFILE_PRIVACY_POLICY) },
                onOpenTerms = { navController.navigate(BaraboxRoutes.PROFILE_TERMS) },
                onLoggedOut = {
                    navController.navigate(BaraboxRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(BaraboxRoutes.PROFILE_EDIT) {
            EditProfileScreen(
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(BaraboxRoutes.PROFILE_PAYMENT_HISTORY) {
            PaymentHistoryScreen(
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onOpenOrderPayment = { orderNumber ->
                    navController.navigate(BaraboxRoutes.paymentMethod(orderNumber))
                }
            )
        }
        composable(BaraboxRoutes.PROFILE_SAVED_SPOTS) {
            SavedSpotsScreen(
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onOpenSpotDetail = { spotId ->
                    navController.navigate(BaraboxRoutes.spotDetail(spotId))
                },
                onExploreSpots = {
                    navController.navigateSingleTop(BaraboxRoutes.SPOT_DISCOVERY)
                }
            )
        }
        composable(BaraboxRoutes.PROFILE_FAVORITE_PACKAGES) {
            FavoritePackagesScreen(
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onOpenPackageDetail = { packageId ->
                    navController.navigate(BaraboxRoutes.packageDetail(packageId))
                },
                onBrowsePackages = {
                    navController.navigate(BaraboxRoutes.PACKAGES_CATALOG)
                }
            )
        }
        composable(BaraboxRoutes.PROFILE_NOTIFICATIONS) {
            NotificationSettingsScreen(
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(BaraboxRoutes.PROFILE_PRIVACY_SECURITY) {
            PrivacyAndSecurityScreen(
                appViewModel = appViewModel,
                onBackClick = { navController.popBackStack() },
                onOpenEditProfile = { navController.navigate(BaraboxRoutes.PROFILE_EDIT) }
            )
        }
        composable(BaraboxRoutes.PROFILE_HELP_CENTER) {
            HelpCenterScreen(
                onBackClick = { navController.popBackStack() },
                onOpenFaq = { navController.navigate(BaraboxRoutes.PROFILE_FAQ) },
                onOpenContactUs = { navController.navigate(BaraboxRoutes.PROFILE_CONTACT_US) }
            )
        }
        composable(BaraboxRoutes.PROFILE_FAQ) {
            FaqScreen(onBackClick = { navController.popBackStack() })
        }
        composable(BaraboxRoutes.PROFILE_CONTACT_US) {
            ContactUsScreen(onBackClick = { navController.popBackStack() })
        }
        composable(BaraboxRoutes.PROFILE_PRIVACY_POLICY) {
            LegalDocumentScreen(
                title = "Privacy Policy",
                subtitle = "BaraBox Data Protection Notice",
                sections = listOf(
                    "1. Information We Collect" to "BaraBox collects your name, email, phone number, saved delivery/pickup addresses, and order payment records solely to fulfill BBQ equipment rentals and Butcher Grill & Pack deliveries.",
                    "2. Location & Map Pins" to "GPS coordinates are only stored when you explicitly place a pin or grant location permission for delivery and pickup accuracy. BaraBox never fabricates or tracks background customer location.",
                    "3. Payment Security" to "All 50% DP and remaining balance payments are verified through our authenticated Laravel backend and payment gateway webhooks. We do not store raw card numbers.",
                    "4. Account Access & Rights" to "You may update your personal information, manage notification preferences, or request account deletion through BaraBox Customer Support."
                ),
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(BaraboxRoutes.PROFILE_TERMS) {
            LegalDocumentScreen(
                title = "Terms and Conditions",
                subtitle = "BaraBox X Butcher Grill & Pack Rental Policy",
                sections = listOf(
                    "1. Two-Stage 50% Payment Policy" to "Every confirmed order requires a 50% Down Payment (DP) before preparation begins. The remaining 50% balance must be settled and verified when our driver arrives, strictly before equipment handover.",
                    "2. Rental Duration & Calendar Logic" to "Rental periods are calculated in calendar days from the selected start date. Delivery and pickup windows are scheduled independently based on real slot capacity.",
                    "3. Equipment Care & Inspection" to "All rented grills, chairs, tables, mats, lighting, and utensils are inspected upon collection. Usable items return to inventory; damaged or missing items must be resolved before the order is marked Completed.",
                    "4. Cancellations" to "Orders may be cancelled prior to preparation dispatch. Refunds follow verified payment gateway rules."
                ),
                onBackClick = { navController.popBackStack() }
            )
        }

        // Phase 8 — Partner & Admin Portals (Screens 23-24)
        composable(BaraboxRoutes.PARTNER_DASHBOARD) {
            PhasePlaceholderScreen(
                title = "23 • F&B Partner Dashboard",
                phaseLabel = "Scheduled for Phase 8",
                description = "Partner order management and settlement dashboard will be implemented in Phase 8.",
                onBackClick = { navController.popBackStack() }
            )
        }
        composable(BaraboxRoutes.ADMIN_DASHBOARD) {
            PhasePlaceholderScreen(
                title = "24 • Barabox Admin Dashboard",
                phaseLabel = "Scheduled for Phase 8",
                description = "Admin inventory, delivery, pickup, and cleaning operations dashboard will be implemented in Phase 8.",
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

private fun NavHostController.navigateSingleTop(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun PhasePlaceholderScreen(
    title: String,
    phaseLabel: String,
    description: String,
    onBackClick: (() -> Unit)? = null,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmCream)
    ) {
        BaraBoxTopBar(
            title = title,
            subtitle = "BARABOX X BUTCHER GRILL & PACK",
            onBackClick = onBackClick
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = EmberRed
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = CharcoalBlack,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedText,
                        textAlign = TextAlign.Center
                    )
                    if (!primaryActionLabel.isNullOrBlank() && onPrimaryAction != null) {
                        Spacer(modifier = Modifier.height(16.dp))
                        BaraBoxPrimaryButton(
                            text = primaryActionLabel,
                            onClick = onPrimaryAction
                        )
                    }
                }
            }
        }
    }
}

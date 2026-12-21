package com.barabox.app.features.packages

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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OutdoorGrill
import androidx.compose.material.icons.outlined.Restaurant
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.barabox.app.R
import com.barabox.app.core.components.BaraBoxEmptyState
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.DeepOrange
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.ErrorRedContainer
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.SuccessGreenContainer
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.CurrencyUtils
import com.barabox.app.data.local.BaraboxMockData
import com.barabox.app.data.model.BbqPackage
import com.barabox.app.viewmodel.BaraboxAppViewModel

@Composable
fun PackageDetailScreen(
    packageId: String,
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onSelectPackageAndSchedule: () -> Unit
) {
    val packages by appViewModel.packages.collectAsStateWithLifecycle()
    val pkg = packages.find { it.id == packageId }
    if (pkg == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HomeBackground),
            contentAlignment = Alignment.Center
        ) {
            BaraBoxEmptyState(
                title = "Package not found",
                description = "This BBQ package is no longer available.",
                actionLabel = "Go Back",
                onActionClick = onBackClick
            )
        }
        return
    }

    val availableCount = appViewModel.repository.getAvailablePackageCount(pkg)
    val favoritePackageIds by appViewModel.favoritePackageIds.collectAsStateWithLifecycle()
    PackageDetailContent(
        bbqPackage = pkg,
        availableSets = availableCount,
        isFavorite = pkg.id in favoritePackageIds,
        onToggleFavorite = { appViewModel.toggleFavoritePackage(pkg.id) },
        onBackClick = onBackClick,
        onSelectPackage = {
            appViewModel.selectReadyMadePackage(pkg.id)
            onSelectPackageAndSchedule()
        }
    )
}

@Composable
fun PackageDetailContent(
    bbqPackage: BbqPackage,
    availableSets: Int,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onBackClick: () -> Unit,
    onSelectPackage: () -> Unit
) {
    val isAvailable = availableSets > 0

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
                        Column {
                            Text(
                                text = "Package Price / Day",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                            Text(
                                text = CurrencyUtils.formatRupiah(bbqPackage.price),
                                style = MaterialTheme.typography.titleLarge,
                                color = DeepOrange,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Button(
                            onClick = onSelectPackage,
                            enabled = isAvailable,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryOrange,
                                contentColor = PureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = if (isAvailable) "Select & Schedule" else "Out of Stock",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (isAvailable) {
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
                    model = bbqPackage.imageUrl.ifBlank { R.drawable.img_butcher_grill_pack },
                    contentDescription = bbqPackage.name,
                    placeholder = painterResource(id = R.drawable.img_butcher_grill_pack),
                    error = painterResource(id = R.drawable.img_butcher_grill_pack),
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
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.94f))
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Save to favorites",
                        tint = if (isFavorite) ErrorRed else DarkBrown,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                    shape = RoundedCornerShape(50),
                    color = if (isAvailable) SuccessGreenContainer else ErrorRedContainer
                ) {
                    Text(
                        text = if (isAvailable) "$availableSets sets available" else "Out of Stock",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAvailable) SuccessGreen else ErrorRed,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = bbqPackage.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = PrimaryText,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${bbqPackage.capacityPeople} People • ${bbqPackage.seatingStyle.label} • Configurable 1–7 calendar days",
                    style = MaterialTheme.typography.labelMedium,
                    color = PrimaryOrange,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = bbqPackage.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )

                // Included Equipment Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.OutdoorGrill,
                                contentDescription = null,
                                tint = PrimaryOrange,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Included Rental Equipment (Rp0 Extra)",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        bbqPackage.includedEquipment.forEach { eq ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = eq,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown
                                )
                            }
                        }
                    }
                }

                // Included Food & Beverages Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Restaurant,
                                contentDescription = null,
                                tint = PrimaryOrange,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Included Food & Beverages",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        bbqPackage.includedButcherItems.forEach { food ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = food,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown
                                )
                            }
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
                            text = "All equipment listed above is already included in this package and will never be charged again as individual gear.",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun PackageDetailPreview() {
    BaraboxTheme {
        PackageDetailContent(
            bbqPackage = BaraboxMockData.readyMadePackages.first(),
            availableSets = 4,
            onBackClick = {},
            onSelectPackage = {}
        )
    }
}

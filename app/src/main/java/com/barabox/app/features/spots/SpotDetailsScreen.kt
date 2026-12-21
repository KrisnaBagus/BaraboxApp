package com.barabox.app.features.spots

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.ChairAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.OutdoorGrill
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.barabox.app.core.components.BaraBoxEmptyState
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
import com.barabox.app.data.model.BbqSpot
import com.barabox.app.data.model.FuelPolicy
import com.barabox.app.viewmodel.BaraboxAppViewModel
import java.util.Locale

@Composable
fun SpotDetailsScreen(
    spotId: String,
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onPlanBbqHere: (BbqSpot) -> Unit
) {
    val favoriteIds by appViewModel.favoriteSpotIds.collectAsStateWithLifecycle()
    val spot = appViewModel.repository.getSpotById(spotId)
    if (spot == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HomeBackground),
            contentAlignment = Alignment.Center
        ) {
            BaraBoxEmptyState(
                title = "Spot tidak ditemukan",
                description = "Lokasi yang Anda pilih tidak tersedia.",
                actionLabel = "Kembali",
                onActionClick = onBackClick
            )
        }
        return
    }

    SpotDetailsContent(
        spot = spot,
        isFavorite = spot.id in favoriteIds,
        onToggleFavorite = { appViewModel.toggleFavoriteSpot(spot.id) },
        onBackClick = onBackClick,
        onPlanBbqHere = {
            appViewModel.selectSpot(spot.id)
            onPlanBbqHere(spot)
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpotDetailsContent(
    spot: BbqSpot,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBackClick: () -> Unit,
    onPlanBbqHere: () -> Unit
) {
    val context = LocalContext.current
    val fallbackRes = spotDrawableFor(spot)
    val isGasOnly = spot.fuelPolicy == FuelPolicy.PORTABLE_GAS
    var villaHostConfirmed by rememberSaveable(spot.id) { mutableStateOf(false) }

    Scaffold(
        containerColor = HomeBackground,
        bottomBar = {
            Surface(
                color = PureWhite,
                shadowElevation = 8.dp
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = WarmDivider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { openSpotInGoogleMaps(context, spot) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, DarkBrown),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBrown),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Navigation,
                                contentDescription = "Navigate",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Maps",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = onPlanBbqHere,
                            enabled = !spot.isVilla || villaHostConfirmed,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryOrange,
                                contentColor = PureWhite,
                                disabledContainerColor = WarmDivider,
                                disabledContentColor = SecondaryText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OutdoorGrill,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (spot.isVilla && !villaHostConfirmed) {
                                    "Confirm Villa Host First"
                                } else {
                                    "Plan BBQ Here"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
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
            // Header Photo Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(248.dp)
            ) {
                AsyncImage(
                    model = spot.imageUrl.ifBlank { fallbackRes },
                    contentDescription = spot.name,
                    placeholder = painterResource(id = fallbackRes),
                    error = painterResource(id = fallbackRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    DarkBrown.copy(alpha = 0.35f),
                                    Color.Transparent,
                                    DarkBrown.copy(alpha = 0.72f)
                                )
                            )
                        )
                )

                // Back button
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

                // Spot / Villa Badge + Save to Favorites button
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (spot.isVilla) PrimaryOrange else DarkBrown
                    ) {
                        Text(
                            text = if (spot.isVilla) "BBQ-Friendly Villa" else spot.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PureWhite.copy(alpha = 0.94f))
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Save to favorites",
                            tint = if (isFavorite) PrimaryOrange else DarkBrown,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Title & Rating overlay at bottom of photo
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = spot.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = PrimaryOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${spot.rating} (${spot.reviewCount} reviews)",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "•",
                            color = PureWhite.copy(alpha = 0.7f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "${spot.area} (${spot.distanceKm} km)",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Operating Hours & Description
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
                                imageVector = Icons.Outlined.AccessTime,
                                contentDescription = null,
                                tint = PrimaryOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = spot.operatingHours,
                                style = MaterialTheme.typography.titleSmall,
                                color = DarkBrown,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = spot.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText,
                            lineHeight = 20.sp
                        )
                    }
                }

                // Explicit BBQ Permission & Fuel Policy Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isGasOnly) OrangeContainer else SuccessGreenContainer
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isGasOnly) PrimaryOrange.copy(alpha = 0.35f) else SuccessGreen.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocalFireDepartment,
                                contentDescription = null,
                                tint = if (isGasOnly) DeepOrange else SuccessGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "BBQ Permission & Fuel Policy",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isGasOnly) DeepOrange else SuccessGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = spot.bbqPermissionStatus,
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryText,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PureWhite
                            ) {
                                Text(
                                    text = spot.fuelPolicy.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PureWhite
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ChairAlt,
                                        contentDescription = null,
                                        tint = PrimaryOrange,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = spot.recommendedSeating.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkBrown,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = spot.permissionNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkBrown,
                            lineHeight = 18.sp
                        )
                    }
                }

                // Interactive Villa Host Permission Checklist
                if (spot.isVilla) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(
                            1.5.dp,
                            if (villaHostConfirmed) SuccessGreen else PrimaryOrange
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { villaHostConfirmed = !villaHostConfirmed }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.HomeWork,
                                    contentDescription = null,
                                    tint = PrimaryOrange,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Villa Host Confirmation Checklist",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PrimaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = villaHostConfirmed,
                                    onCheckedChange = { villaHostConfirmed = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = SuccessGreen,
                                        uncheckedColor = PrimaryOrange
                                    )
                                )
                                Text(
                                    text = "I will confirm BBQ permission, grill area placement, and delivery gate access with the villa host/owner before BaraBox handover.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBrown,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }

                // Estimated Venue Costs (paid directly on-site)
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
                            text = if (spot.isVilla) "Villa Access & On-Site Fees" else "Estimated Venue Costs (Paid On-Site)",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold
                        )
                        VenueCostRow(
                            label = "Entrance Fee",
                            value = if (spot.estimatedEntranceFee > 0) {
                                "${CurrencyUtils.formatRupiah(spot.estimatedEntranceFee)} / person"
                            } else {
                                "Included with villa stay"
                            }
                        )
                        VenueCostRow(
                            label = "Parking Fee",
                            value = if (spot.estimatedParkingFee > 0) {
                                CurrencyUtils.formatRupiah(spot.estimatedParkingFee)
                            } else {
                                "Private villa parking"
                            }
                        )
                        VenueCostRow(
                            label = "BBQ Area Fee",
                            value = if (spot.estimatedBbqAreaFee > 0) {
                                "${CurrencyUtils.formatRupiah(spot.estimatedBbqAreaFee)} / session"
                            } else {
                                "No extra venue BBQ charge"
                            }
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PrimaryOrange.copy(alpha = 0.10f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = PrimaryOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "BaraBox only recommends locations. Venue tickets and fees are paid directly to the venue operator and are never added to your BaraBox checkout total.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                // Facilities
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Facilities",
                        style = MaterialTheme.typography.titleSmall,
                        color = PrimaryText,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        spot.facilities.forEach { facility ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PureWhite,
                                border = BorderStroke(1.dp, WarmDivider)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = facility,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DarkBrown
                                    )
                                }
                            }
                        }
                    }
                }

                // Embedded Mini osmdroid Map + Navigate via Google Maps
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Location & Map",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.4f, %.4f",
                                    spot.latitude,
                                    spot.longitude
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            BaraBoxOsmMap(
                                spots = listOf(spot),
                                centerLat = spot.latitude,
                                centerLng = spot.longitude,
                                zoomLevel = 15.0,
                                onMarkerClick = {},
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        OutlinedButton(
                            onClick = { openSpotInGoogleMaps(context, spot) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PrimaryOrange),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Navigation,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Navigate via Google Maps",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VenueCostRow(label: String, value: String) {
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
private fun SpotDetailsOutdoorPreview() {
    BaraboxTheme {
        SpotDetailsContent(
            spot = BaraboxMockData.bbqSpots.first(),
            isFavorite = true,
            onToggleFavorite = {},
            onBackClick = {},
            onPlanBbqHere = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SpotDetailsVillaPreview() {
    BaraboxTheme {
        SpotDetailsContent(
            spot = BaraboxMockData.bbqSpots.first { it.isVilla },
            isFavorite = false,
            onToggleFavorite = {},
            onBackClick = {},
            onPlanBbqHere = {}
        )
    }
}

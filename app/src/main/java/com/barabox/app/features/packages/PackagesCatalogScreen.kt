package com.barabox.app.features.packages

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.barabox.app.core.components.BaraBoxTopBar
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
fun PackagesCatalogScreen(
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onOpenPackageDetail: (String) -> Unit,
    onOpenCustomBuilder: () -> Unit
) {
    val packages by appViewModel.packages.collectAsStateWithLifecycle()
    val equipment by appViewModel.equipment.collectAsStateWithLifecycle()

    // Recompute live availability whenever equipment stock changes
    val availabilityMap = packages.associate { pkg ->
        pkg.id to appViewModel.repository.getAvailablePackageCount(pkg)
    }

    PackagesCatalogContent(
        packages = packages,
        availabilityByPackageId = availabilityMap,
        equipmentCount = equipment.size,
        onBackClick = onBackClick,
        onOpenPackageDetail = onOpenPackageDetail,
        onOpenCustomBuilder = onOpenCustomBuilder
    )
}

@Composable
fun PackagesCatalogContent(
    packages: List<BbqPackage>,
    availabilityByPackageId: Map<String, Int>,
    equipmentCount: Int,
    onBackClick: () -> Unit,
    onOpenPackageDetail: (String) -> Unit,
    onOpenCustomBuilder: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Ready-Made BBQ Packages",
            subtitle = "All-in-one grill, seating & butcher packs",
            onBackClick = onBackClick
        )

        LazyColumn(
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(packages, key = { it.id }) { pkg ->
                val availableCount = availabilityByPackageId[pkg.id] ?: 0
                val isAvailable = availableCount > 0

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenPackageDetail(pkg.id) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, WarmDivider),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        ) {
                            AsyncImage(
                                model = pkg.imageUrl.ifBlank { R.drawable.img_butcher_grill_pack },
                                contentDescription = pkg.name,
                                placeholder = painterResource(id = R.drawable.img_butcher_grill_pack),
                                error = painterResource(id = R.drawable.img_butcher_grill_pack),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, DarkBrown.copy(alpha = 0.78f))
                                        )
                                    )
                            )
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp),
                                shape = RoundedCornerShape(50),
                                color = DarkBrown.copy(alpha = 0.88f)
                            ) {
                                Text(
                                    text = "${pkg.capacityPeople} People • ${pkg.seatingStyle.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp),
                                shape = RoundedCornerShape(50),
                                color = if (isAvailable) SuccessGreenContainer else ErrorRedContainer
                            ) {
                                Text(
                                    text = if (isAvailable) "$availableCount sets available" else "Out of stock",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAvailable) SuccessGreen else ErrorRed,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = pkg.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = pkg.summaryHighlight,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = pkg.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${pkg.includedEquipment.size} gear items + ${pkg.includedButcherItems.size} F&B packs included (no double charges)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkBrown,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Per day / session",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText
                                    )
                                    Text(
                                        text = CurrencyUtils.formatRupiah(pkg.price),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = DeepOrange,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Button(
                                    onClick = { onOpenPackageDetail(pkg.id) },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PrimaryOrange,
                                        contentColor = PureWhite
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "View Details",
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

            // Custom Builder CTA Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkBrown)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Prefer to build your own BBQ?",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pick individual grills, chairs, tables, mats, lighting, food & beverages from our $equipmentCount+ rental items.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.85f)
                        )
                        OutlinedButton(
                            onClick = onOpenCustomBuilder,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, PrimaryOrange),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Open Custom Builder",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun PackagesCatalogPreview() {
    BaraboxTheme {
        PackagesCatalogContent(
            packages = BaraboxMockData.readyMadePackages,
            availabilityByPackageId = mapOf("pkg_backyard_chair" to 4, "pkg_lesehan_chill" to 8),
            equipmentCount = 7,
            onBackClick = {},
            onOpenPackageDetail = {},
            onOpenCustomBuilder = {}
        )
    }
}

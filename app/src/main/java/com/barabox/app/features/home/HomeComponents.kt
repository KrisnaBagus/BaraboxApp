package com.barabox.app.features.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OutdoorGrill
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.barabox.app.R
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.core.utils.CurrencyUtils
import com.barabox.app.data.model.BbqPackage
import com.barabox.app.data.model.BbqSpot
import com.barabox.app.data.model.EquipmentItem
import com.barabox.app.viewmodel.AppNotification

private const val HERO_TWILIGHT_CAMP_URL =
    "https://images.unsplash.com/photo-1517824806704-9040b037703b?auto=format&fit=crop&w=1080&q=80"

private const val FEATURED_STEAK_GRILL_URL =
    "https://images.unsplash.com/photo-1555939594-58d7cb561ad1?auto=format&fit=crop&w=900&q=80"

@Composable
fun HomeTopBrandBar(
    hasUnreadNotifications: Boolean,
    onNotificationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Custom BaraBox kettle-grill with orange flame + two-tone "BaraBox" title
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.OutdoorGrill,
                    contentDescription = "BaraBox Kettle Grill",
                    tint = PrimaryText,
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.BottomCenter)
                )
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = PrimaryOrange,
                    modifier = Modifier
                        .size(14.dp)
                        .align(Alignment.TopCenter)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = PrimaryText, fontWeight = FontWeight.ExtraBold)) {
                        append("Bara")
                    }
                    withStyle(SpanStyle(color = PrimaryOrange, fontWeight = FontWeight.ExtraBold)) {
                        append("Box")
                    }
                },
                fontSize = 21.sp,
                letterSpacing = (-0.3).sp
            )
        }

        // Right: Clean outline notification bell with active orange dot indicator
        Box {
            IconButton(
                onClick = onNotificationClick,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = PrimaryText,
                    modifier = Modifier.size(24.dp)
                )
            }
            if (hasUnreadNotifications) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 7.dp, end = 7.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(PrimaryOrange)
                )
            }
        }
    }
}

@Composable
fun HomeGreetingSection(
    userName: String = "",
    modifier: Modifier = Modifier
) {
    val cleanName = userName.trim().takeIf { it.isNotBlank() && !it.equals("Guest", ignoreCase = true) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Text(
            text = if (cleanName != null) "Hello, $cleanName!" else "Hello, BBQ Lovers!",
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = PrimaryText
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Ready for your next outdoor adventure?",
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = SecondaryText
        )
    }
}

@Composable
fun HomeHeroGetawayCard(
    onExploreNowClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(185.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onExploreNowClick),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = HERO_TWILIGHT_CAMP_URL,
                contentDescription = "Plan Your Perfect BBQ Getaway",
                placeholder = painterResource(id = R.drawable.img_hero_bbq_getaway),
                error = painterResource(id = R.drawable.img_hero_bbq_getaway),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Warm dark left-to-right gradient scrim for crisp left-aligned text
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                DarkBrown.copy(alpha = 0.88f),
                                DarkBrown.copy(alpha = 0.60f),
                                DarkBrown.copy(alpha = 0.14f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(0.76f)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Plan Your Perfect\nBBQ Getaway!",
                    fontSize = 21.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "Rent • Pack • Grill • Enjoy",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = PureWhite.copy(alpha = 0.92f)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onExploreNowClick,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryOrange,
                        contentColor = PureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = "Explore Now",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HomeQuickNavGrid(
    onPackagesClick: () -> Unit,
    onSpotsAndGearClick: () -> Unit,
    onCustomBuilderClick: () -> Unit,
    onOrdersClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickNavItemCard(
            label = "BBQ\nPackages",
            icon = Icons.Filled.Inventory2,
            onClick = onPackagesClick,
            modifier = Modifier.weight(1f)
        )
        QuickNavItemCard(
            label = "Spots &\nGear",
            icon = Icons.Filled.LocationOn,
            onClick = onSpotsAndGearClick,
            modifier = Modifier.weight(1f)
        )
        QuickNavItemCard(
            label = "Custom\nBuilder",
            icon = Icons.Filled.Tune,
            onClick = onCustomBuilderClick,
            modifier = Modifier.weight(1f)
        )
        QuickNavItemCard(
            label = "Orders",
            icon = Icons.Filled.ShoppingCart,
            onClick = onOrdersClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickNavItemCard(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = PrimaryOrange,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.height(26.dp)
            )
        }
    }
}

@Composable
fun HomeButcherPackSplitBanner(
    packages: List<BbqPackage>,
    onOpenPackageDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (packages.isEmpty()) return
    var activeIndex by remember(packages.size) { mutableIntStateOf(0) }

    LaunchedEffect(packages.size) {
        if (packages.size > 1) {
            while (true) {
                delay(3800L)
                activeIndex = (activeIndex + 1) % packages.size
            }
        }
    }

    val currentPkg = packages[activeIndex.coerceIn(packages.indices)]

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(152.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable { onOpenPackageDetail(currentPkg.id) },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, WarmDivider.copy(alpha = 0.7f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            AnimatedContent(
                targetState = currentPkg,
                transitionSpec = {
                    (slideInHorizontally(animationSpec = tween(420)) { it / 4 } + fadeIn(tween(420)))
                        .togetherWith(
                            slideOutHorizontally(animationSpec = tween(320)) { -it / 4 } + fadeOut(tween(320))
                        )
                },
                label = "FeaturedPackageCarousel"
            ) { pkg ->
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left content
                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight()
                            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "BUTCHER & GRILL PACK",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryOrange,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = pkg.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PrimaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${CurrencyUtils.formatRupiah(pkg.price)} • ${pkg.capacityPeople} orang",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SecondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = { onOpenPackageDetail(pkg.id) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryOrange,
                                contentColor = PureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(
                                text = "View Details",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // Right photo seamlessly blended on the left edge
                    Box(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight()
                    ) {
                        AsyncImage(
                            model = pkg.imageUrl.ifBlank { FEATURED_STEAK_GRILL_URL },
                            contentDescription = pkg.name,
                            placeholder = painterResource(id = R.drawable.img_butcher_grill_pack),
                            error = painterResource(id = R.drawable.img_butcher_grill_pack),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(26.dp)
                                .align(Alignment.CenterStart)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(PureWhite, Color.Transparent)
                                    )
                                )
                        )
                    }
                }
            }
        }

        // Animated indicator pills (tappable to switch package manually)
        if (packages.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                packages.indices.forEach { idx ->
                    val isSelected = idx == activeIndex
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 20.dp else 7.dp,
                        animationSpec = tween(260),
                        label = "CarouselDotWidth"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(7.dp)
                            .width(dotWidth)
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) PrimaryOrange else WarmDivider)
                            .clickable { activeIndex = idx }
                    )
                }
            }
        }
    }
}

@Composable
fun HomeSectionHeaderRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PrimaryText
            )
            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                Text(
                    text = actionLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryOrange,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onActionClick)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = SecondaryText
            )
        }
    }
}

@Composable
fun HomeRecommendedSpotGridCard(
    spot: BbqSpot,
    @DrawableRes fallbackRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            AsyncImage(
                model = spot.imageUrl.ifBlank { fallbackRes },
                contentDescription = spot.name,
                placeholder = painterResource(id = fallbackRes),
                error = painterResource(id = fallbackRes),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            )
            Column(modifier = Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = PrimaryOrange,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = spot.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = spot.description,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = SecondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun HomeCompactGearCard(
    item: EquipmentItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unitSuffix = if (item.unitLabel.equals("session", ignoreCase = true)) "sesi" else item.unitLabel

    Card(
        modifier = modifier
            .width(118.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, WarmDivider.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF8F5F0))
            ) {
                AsyncImage(
                    model = item.imageUrl.ifBlank { R.drawable.img_gear_portable_grill },
                    contentDescription = item.name,
                    placeholder = painterResource(id = R.drawable.img_gear_portable_grill),
                    error = painterResource(id = R.drawable.img_gear_portable_grill),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = item.name,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(28.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${CurrencyUtils.formatRupiah(item.pricePerSession)}/$unitSuffix",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PrimaryOrange,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NotificationsDialog(
    notifications: List<AppNotification>,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Text(
                text = "Notifications",
                style = MaterialTheme.typography.titleLarge,
                color = PrimaryText
            )
        },
        text = {
            if (notifications.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Belum ada notifikasi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryText
                    )
                    Text(
                        text = "Notifikasi akan muncul otomatis saat kamu membuat pesanan, menyelesaikan pembayaran, atau saat barang mulai dikirim.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    notifications.forEachIndexed { index, notification ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = notification.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (notification.isRead) PrimaryText else PrimaryOrange,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = notification.timeAgo,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = notification.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                        if (index < notifications.lastIndex) {
                            HorizontalDivider(color = WarmDivider)
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (notifications.any { !it.isRead }) {
                TextButton(onClick = onMarkAllRead) {
                    Text("Mark all read", color = SuccessGreen)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = PrimaryOrange)
            }
        }
    )
}

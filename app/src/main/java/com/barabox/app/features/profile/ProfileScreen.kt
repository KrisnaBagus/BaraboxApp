package com.barabox.app.features.profile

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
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
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.data.model.UserProfile
import com.barabox.app.viewmodel.BaraboxAppViewModel

@Composable
fun ProfileScreen(
    appViewModel: BaraboxAppViewModel,
    onEditProfile: () -> Unit,
    onOpenAddresses: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenPaymentHistory: () -> Unit,
    onOpenSavedSpots: () -> Unit,
    onOpenFavoritePackages: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenPrivacySecurity: () -> Unit,
    onOpenHelpCenter: () -> Unit,
    onOpenFaq: () -> Unit,
    onOpenContactUs: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val profile by appViewModel.userProfile.collectAsState()
    val addresses by appViewModel.addresses.collectAsState()
    val orders by appViewModel.orders.collectAsState()
    val session by appViewModel.session.collectAsState()
    val favoriteSpotIds by appViewModel.favoriteSpotIds.collectAsState()
    val favoritePackageIds by appViewModel.favoritePackageIds.collectAsState()

    val userOrderCount = orders.count { it.userId == session.userId }
    val paymentHistoryCount = appViewModel.getUserPaymentHistory().size
    var showLogoutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "My Profile",
            subtitle = "BARABOX X BUTCHER GRILL & PACK"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // A. Profile Header
            item {
                ProfileHeaderCard(
                    profile = profile,
                    onEditProfile = onEditProfile
                )
            }

            // C. My Account
            item {
                ProfileSectionCard(title = "My Account") {
                    ProfileMenuRow(
                        icon = Icons.Outlined.LocationOn,
                        title = "My Addresses",
                        subtitle = "${addresses.size} saved delivery & pickup locations",
                        onClick = onOpenAddresses
                    )
                    MenuDivider()
                    ProfileMenuRow(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        title = "My Orders",
                        subtitle = "$userOrderCount active & past BBQ rentals",
                        onClick = onOpenOrders
                    )
                    MenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = "Payment History",
                        subtitle = "$paymentHistoryCount DP & remaining transactions",
                        onClick = onOpenPaymentHistory
                    )
                    MenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Outlined.BookmarkBorder,
                        title = "Saved BBQ Spots",
                        subtitle = "${favoriteSpotIds.size} bookmarked Batu & Malang spots",
                        onClick = onOpenSavedSpots
                    )
                    MenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Outlined.FavoriteBorder,
                        title = "Favorite BBQ Packages",
                        subtitle = "${favoritePackageIds.size} saved ready-made packages",
                        onClick = onOpenFavoritePackages
                    )
                }
            }

            // D. Settings
            item {
                ProfileSectionCard(title = "Settings & Support") {
                    ProfileMenuRow(
                        icon = Icons.Outlined.Notifications,
                        title = "Notification Settings",
                        subtitle = "Order, driver arrival, payment & pickup alerts",
                        onClick = onOpenNotificationSettings
                    )
                    MenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Outlined.Security,
                        title = "Privacy & Security",
                        subtitle = "Password, email verification & data protection",
                        onClick = onOpenPrivacySecurity
                    )
                    MenuDivider()
                    ProfileMenuRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        title = "Help Center",
                        subtitle = "Guides for booking, delivery & equipment return",
                        onClick = onOpenHelpCenter
                    )
                    MenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Outlined.QuestionAnswer,
                        title = "FAQ",
                        subtitle = "50% DP policy, slots, cancellation & inspection",
                        onClick = onOpenFaq
                    )
                    MenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Outlined.SupportAgent,
                        title = "Contact Us",
                        subtitle = "WhatsApp, phone & email customer support",
                        onClick = onOpenContactUs
                    )
                    MenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Outlined.Policy,
                        title = "Privacy Policy",
                        subtitle = "How BaraBox protects your personal data",
                        onClick = onOpenPrivacyPolicy
                    )
                    MenuDivider()
                    ProfileMenuRow(
                        icon = Icons.Outlined.Description,
                        title = "Terms and Conditions",
                        subtitle = "Rental rules, 50% DP & equipment inspection policy",
                        onClick = onOpenTerms
                    )
                }
            }

            // Logout Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ErrorRedContainer,
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showLogoutDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                            contentDescription = "Logout",
                            tint = ErrorRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Log Out",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ErrorRed
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = PureWhite,
            title = {
                Text(
                    text = "Log Out of BaraBox?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText
                )
            },
            text = {
                Text(
                    text = "You will be signed out of this device and returned to the login screen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        appViewModel.signOut()
                        onLoggedOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Log Out", color = PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = SecondaryText)
                }
            }
        )
    }
}

@Composable
private fun ProfileHeaderCard(
    profile: UserProfile,
    onEditProfile: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, WarmDivider),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Warm BaraBox gradient accent banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(DarkBrown, DeepOrange, PrimaryOrange)
                        )
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatar(
                        fullName = profile.fullName,
                        avatarUri = profile.avatarUri,
                        sizeDp = 68
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.fullName.ifBlank { "BaraBox Member" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = OrangeContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = profile.membershipDate,
                                style = MaterialTheme.typography.labelMedium,
                                color = OrangeContainer
                            )
                        }
                    }
                }
            }

            // Contact details + Edit Profile action
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Email,
                        contentDescription = null,
                        tint = PrimaryOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = profile.email.ifBlank { "No email set" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryText,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.emailVerified && profile.email.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = "Verified Email",
                            tint = SuccessGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Phone,
                        contentDescription = null,
                        tint = PrimaryOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = profile.phoneNumber.ifBlank { "No phone number set" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onEditProfile,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PrimaryOrange),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = PrimaryOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Edit Profile",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryOrange
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileAvatar(
    fullName: String,
    avatarUri: String?,
    sizeDp: Int = 64
) {
    val initials = fullName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "BB" }

    Surface(
        shape = CircleShape,
        color = OrangeContainer,
        border = BorderStroke(2.dp, PureWhite),
        modifier = Modifier.size(sizeDp.dp)
    ) {
        if (!avatarUri.isNullOrBlank()) {
            AsyncImage(
                model = avatarUri,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = DeepOrange
                )
            }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = DarkBrown,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, WarmDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = PrimaryOrange,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = OrangeContainer,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryText
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = SecondaryText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun MenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = WarmDivider.copy(alpha = 0.7f)
    )
}

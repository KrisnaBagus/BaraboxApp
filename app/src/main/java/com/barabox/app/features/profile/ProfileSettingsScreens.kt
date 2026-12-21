package com.barabox.app.features.profile

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.barabox.app.core.components.BaraBoxPrimaryButton
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.OrangeContainer
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.viewmodel.BaraboxAppViewModel

@Composable
fun NotificationSettingsScreen(
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit
) {
    val prefs by appViewModel.notificationPreferences.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Notification Settings",
            subtitle = "Manage BaraBox Alerts",
            onBackClick = onBackClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FormCard(title = "Rental & Order Alerts") {
                    PreferenceToggleRow(
                        title = "Order Status Updates",
                        subtitle = "Preparing, ready for delivery, and inspection updates",
                        checked = prefs.orderStatusAlerts,
                        onCheckedChange = { checked ->
                            appViewModel.updateNotificationPreferences { it.copy(orderStatusAlerts = checked) }
                        }
                    )
                    HorizontalDivider(color = WarmDivider.copy(alpha = 0.6f))
                    PreferenceToggleRow(
                        title = "Driver Arrival Alerts",
                        subtitle = "Notifies you when delivery staff arrives for final 50% payment",
                        checked = prefs.deliveryArrivalAlerts,
                        onCheckedChange = { checked ->
                            appViewModel.updateNotificationPreferences { it.copy(deliveryArrivalAlerts = checked) }
                        }
                    )
                    HorizontalDivider(color = WarmDivider.copy(alpha = 0.6f))
                    PreferenceToggleRow(
                        title = "Payment Reminders",
                        subtitle = "50% DP and remaining balance confirmation reminders",
                        checked = prefs.paymentReminders,
                        onCheckedChange = { checked ->
                            appViewModel.updateNotificationPreferences { it.copy(paymentReminders = checked) }
                        }
                    )
                    HorizontalDivider(color = WarmDivider.copy(alpha = 0.6f))
                    PreferenceToggleRow(
                        title = "Equipment Pickup Reminders",
                        subtitle = "Alerts before your scheduled equipment pickup window",
                        checked = prefs.pickupReminders,
                        onCheckedChange = { checked ->
                            appViewModel.updateNotificationPreferences { it.copy(pickupReminders = checked) }
                        }
                    )
                }
            }

            item {
                FormCard(title = "Promotions & New Gear") {
                    PreferenceToggleRow(
                        title = "Seasonal BBQ Promos",
                        subtitle = "Weekend Batu & Malang BBQ package discounts",
                        checked = prefs.promoUpdates,
                        onCheckedChange = { checked ->
                            appViewModel.updateNotificationPreferences { it.copy(promoUpdates = checked) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PrivacyAndSecurityScreen(
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onOpenEditProfile: () -> Unit
) {
    val profile by appViewModel.userProfile.collectAsState()
    val secPrefs by appViewModel.securityPreferences.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Privacy & Security",
            subtitle = "Account Protection",
            onBackClick = onBackClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FormCard(title = "Credentials & Verification") {
                    Text(
                        text = "Verified Email: ${profile.email.ifBlank { "Not set" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (profile.emailVerified) "Status: Verified" else "Status: Verification required",
                        style = MaterialTheme.typography.bodySmall,
                        color = SuccessGreen
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenEditProfile,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PrimaryOrange),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = PrimaryOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Change Password or Email", color = PrimaryOrange)
                    }
                }
            }

            item {
                FormCard(title = "Privacy Controls") {
                    PreferenceToggleRow(
                        title = "Two-Step Email Verification",
                        subtitle = "Require verification code before changing your email",
                        checked = secPrefs.twoStepEmailVerification,
                        onCheckedChange = { checked ->
                            appViewModel.updateSecurityPreferences { it.copy(twoStepEmailVerification = checked) }
                        }
                    )
                    HorizontalDivider(color = WarmDivider.copy(alpha = 0.6f))
                    PreferenceToggleRow(
                        title = "Login Activity Alerts",
                        subtitle = "Alert when your account signs in on a new device",
                        checked = secPrefs.loginActivityAlerts,
                        onCheckedChange = { checked ->
                            appViewModel.updateSecurityPreferences { it.copy(loginActivityAlerts = checked) }
                        }
                    )
                    HorizontalDivider(color = WarmDivider.copy(alpha = 0.6f))
                    PreferenceToggleRow(
                        title = "Mask Phone Number for Drivers",
                        subtitle = "Share only masked contact relay during delivery & pickup",
                        checked = secPrefs.maskPhoneForDrivers,
                        onCheckedChange = { checked ->
                            appViewModel.updateSecurityPreferences { it.copy(maskPhoneForDrivers = checked) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun HelpCenterScreen(
    onBackClick: () -> Unit,
    onOpenFaq: () -> Unit,
    onOpenContactUs: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val topics = remember {
        listOf(
            "Booking & Rental Calendar" to "Select your start date and 1–3 day duration. Return dates are computed automatically using calendar-day logic.",
            "50% Down Payment Policy" to "Pay 50% DP to confirm preparation, then settle the remaining 50% when our driver arrives before equipment handover.",
            "Delivery & Pickup Time Slots" to "Choose separate delivery and pickup windows. Same-day pickups require at least 2 hours after delivery.",
            "Equipment Return & Inspection" to "Our team inspects returned equipment for usable condition, damage, or missing pieces before marking the order Completed."
        )
    }
    val filtered = remember(query) {
        if (query.isBlank()) topics
        else topics.filter {
            it.first.contains(query, ignoreCase = true) || it.second.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Help Center",
            subtitle = "BaraBox Customer Guides",
            onBackClick = onBackClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search help topics...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(filtered) { (title, body) ->
                FormCard(title = title) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenFaq,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, PrimaryOrange),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Read FAQ", color = PrimaryOrange)
                    }
                    OutlinedButton(
                        onClick = onOpenContactUs,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, DarkBrown),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Contact Us", color = DarkBrown)
                    }
                }
            }
        }
    }
}

@Composable
fun FaqScreen(onBackClick: () -> Unit) {
    val faqs = remember {
        listOf(
            "How does the 50% Down Payment (DP) work?" to "When you checkout, you pay 50% DP first so BaraBox reserves your equipment and prepares your Butcher Grill & Pack items. The remaining 50% is paid when the driver arrives at your address, strictly before equipment handover.",
            "Can I rent equipment without buying a ready-made package?" to "Yes! Use our Custom Builder or BBQ Gear tab to pick individual grills, chairs, tables, mats, lighting, utensils, food, and beverages.",
            "Will I be charged twice for gear already inside a package?" to "No. Equipment already included in a selected Ready-Made BBQ Package is automatically deduplicated from your cart.",
            "When is my order marked as Completed?" to "An order is only marked Completed after equipment is collected, staff finishes inspection, usable inventory is restored, and any damaged or missing item issues are resolved.",
            "Can I cancel an order?" to "Orders can be cancelled while in Pending DP or DP Paid status prior to dispatch preparation."
        )
    }
    var expandedIndex by remember { mutableStateOf<Int?>(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Frequently Asked Questions",
            subtitle = "BaraBox X Butcher Grill & Pack",
            onBackClick = onBackClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(faqs.indices.toList()) { idx ->
                val (q, a) = faqs[idx]
                val isOpen = expandedIndex == idx
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, WarmDivider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedIndex = if (isOpen) null else idx }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = q,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryText,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (isOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = PrimaryOrange
                            )
                        }
                        if (isOpen) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = a,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContactUsScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var submittedNote by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Contact Us",
            subtitle = "Batu & Malang Support Desk",
            onBackClick = onBackClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FormCard(title = "Direct Support Channels") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+6281234567890"))
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PrimaryOrange),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = null, tint = PrimaryOrange, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Call Support", color = PrimaryOrange)
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support@barabox.id"))
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DarkBrown),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Email, contentDescription = null, tint = DarkBrown, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Email Us", color = DarkBrown)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.SupportAgent,
                            contentDescription = null,
                            tint = PrimaryOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Operating Hours: 07:00 – 21:00 WIB (Daily, Batu & Malang)",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            }

            item {
                FormCard(title = "Send a Support Message") {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it; submittedNote = null },
                        label = { Text("Subject (e.g., Order #BBX-...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it; submittedNote = null },
                        label = { Text("How can we help?") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    submittedNote?.let { note ->
                        Spacer(modifier = Modifier.height(8.dp))
                        FeedbackBanner(text = note, isError = subject.isBlank() || message.isBlank())
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    BaraBoxPrimaryButton(
                        text = "Submit Inquiry",
                        onClick = {
                            if (subject.isBlank() || message.isBlank()) {
                                submittedNote = "Please fill in both subject and message."
                            } else {
                                submittedNote = "Thank you! Your inquiry has been logged for BaraBox Support."
                                subject = ""
                                message = ""
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun LegalDocumentScreen(
    title: String,
    subtitle: String,
    sections: List<Pair<String, String>>,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = title,
            subtitle = subtitle,
            onBackClick = onBackClick
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(sections) { (heading, body) ->
                FormCard(title = heading) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
                color = SecondaryText
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = PrimaryOrange,
                uncheckedTrackColor = OrangeContainer
            )
        )
    }
}

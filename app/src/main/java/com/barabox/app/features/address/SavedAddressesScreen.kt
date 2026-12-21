package com.barabox.app.features.address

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.barabox.app.core.components.BaraBoxEmptyState
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.OrangeContainer
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.SuccessGreenContainer
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.data.model.AddressLabel
import com.barabox.app.data.model.UserAddress
import com.barabox.app.viewmodel.BaraboxAppViewModel
import java.util.Locale

@Composable
fun SavedAddressesScreen(
    appViewModel: BaraboxAppViewModel,
    selectForCheckout: Boolean = true,
    onBackClick: () -> Unit,
    onAddAddress: () -> Unit,
    onEditAddress: (String) -> Unit,
    onAddressSelectedForCheckout: () -> Unit = onBackClick
) {
    val addresses by appViewModel.addresses.collectAsStateWithLifecycle()
    val rentalConfig by appViewModel.rentalConfig.collectAsStateWithLifecycle()

    SavedAddressesContent(
        addresses = addresses,
        selectedAddressId = rentalConfig.selectedAddressId,
        selectForCheckout = selectForCheckout,
        onBackClick = onBackClick,
        onAddAddress = onAddAddress,
        onEditAddress = onEditAddress,
        onDeleteAddress = appViewModel::deleteUserAddress,
        onSetDefault = appViewModel::setDefaultUserAddress,
        onSelectAddress = { addr ->
            appViewModel.selectAddressForCheckout(addr)
            if (selectForCheckout) onAddressSelectedForCheckout()
        }
    )
}

@Composable
fun SavedAddressesContent(
    addresses: List<UserAddress>,
    selectedAddressId: String?,
    selectForCheckout: Boolean,
    onBackClick: () -> Unit,
    onAddAddress: () -> Unit,
    onEditAddress: (String) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onSetDefault: (String) -> Unit,
    onSelectAddress: (UserAddress) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<UserAddress?>(null) }

    Scaffold(
        containerColor = HomeBackground,
        topBar = {
            BaraBoxTopBar(
                title = if (selectForCheckout) "Select Delivery Address" else "Saved Addresses",
                subtitle = "Pickup address defaults to delivery address",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            Surface(color = PureWhite, shadowElevation = 8.dp) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = WarmDivider)
                    Button(
                        onClick = onAddAddress,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryOrange,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddLocationAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add New Address",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (addresses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(HomeBackground),
                contentAlignment = Alignment.Center
            ) {
                BaraBoxEmptyState(
                    title = "No saved addresses",
                    description = "Add your home, kos, villa, or office address for fast BBQ gear delivery.",
                    actionLabel = "Add New Address",
                    onActionClick = onAddAddress
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(addresses, key = { it.id }) { address ->
                    val isSelected = address.id == selectedAddressId
                    AddressCard(
                        address = address,
                        isSelected = isSelected,
                        onSelectClick = { onSelectAddress(address) },
                        onSetDefaultClick = { onSetDefault(address.id) },
                        onEditClick = { onEditAddress(address.id) },
                        onDeleteClick = { pendingDelete = address }
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = PureWhite,
            title = {
                Text(
                    text = "Delete Address?",
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Remove \"${target.label.displayName} — ${target.recipientName}\" from your saved addresses?",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = SecondaryText)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAddress(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text("Delete", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun AddressCard(
    address: UserAddress,
    isSelected: Boolean,
    onSelectClick: () -> Unit,
    onSetDefaultClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelectClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.dp,
            color = if (isSelected) PrimaryOrange else WarmDivider
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = OrangeContainer
                    ) {
                        Text(
                            text = address.label.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryOrange,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    if (address.isDefault) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SuccessGreenContainer
                        ) {
                            Text(
                                text = "Default",
                                style = MaterialTheme.typography.labelSmall,
                                color = SuccessGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Selected",
                        tint = PrimaryOrange,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = "${address.recipientName} • ${address.recipientPhone}",
                style = MaterialTheme.typography.titleSmall,
                color = PrimaryText,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = address.formattedFullAddress(),
                style = MaterialTheme.typography.bodySmall,
                color = DarkBrown
            )

            if (address.locationDetails.isNotBlank()) {
                Text(
                    text = "Notes: ${address.locationDetails}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
            }

            if (address.hasPinnedCoordinates) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "Pinned: %.4f, %.4f",
                            address.latitude,
                            address.longitude
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = SuccessGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider(color = WarmDivider, modifier = Modifier.padding(vertical = 4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!address.isDefault) {
                    TextButton(
                        onClick = onSetDefaultClick,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Set Default",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onEditClick,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit",
                            tint = DarkBrown,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(
                        onClick = onDeleteClick,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete",
                            tint = ErrorRed,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelSmall,
                            color = ErrorRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SavedAddressesPreview() {
    BaraboxTheme {
        SavedAddressesContent(
            addresses = listOf(
                UserAddress(
                    id = "1",
                    label = AddressLabel.HOME,
                    recipientName = "Krisna Pratama",
                    recipientPhone = "081234567890",
                    province = "East Java",
                    city = "Kota Batu",
                    district = "Batu",
                    subdistrict = "Ngaglik",
                    postalCode = "65311",
                    streetAddress = "Jl. Abdul Gani Atas No. 18",
                    locationDetails = "Green gate near pine roundabout",
                    latitude = -7.8806,
                    longitude = 112.5152,
                    isDefault = true
                )
            ),
            selectedAddressId = "1",
            selectForCheckout = true,
            onBackClick = {},
            onAddAddress = {},
            onEditAddress = {},
            onDeleteAddress = {},
            onSetDefault = {},
            onSelectAddress = {}
        )
    }
}

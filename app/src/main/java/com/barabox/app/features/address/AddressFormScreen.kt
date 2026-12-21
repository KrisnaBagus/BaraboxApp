package com.barabox.app.features.address

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.data.model.AddressFormErrors
import com.barabox.app.data.model.AddressLabel
import com.barabox.app.data.model.AddressValidator
import com.barabox.app.data.model.UserAddress
import com.barabox.app.viewmodel.BaraboxAppViewModel
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.util.Locale

@Composable
fun AddressFormScreen(
    addressId: String?,
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit,
    onSaved: () -> Unit
) {
    val existing = remember(addressId) {
        if (addressId.isNullOrBlank()) null else appViewModel.repository.getAddressById(addressId)
    }
    val isEdit = existing != null

    AddressFormContent(
        existingAddress = existing,
        isEdit = isEdit,
        onBackClick = onBackClick,
        onSaveAddress = { draft ->
            appViewModel.saveUserAddress(
                address = draft,
                isEdit = isEdit,
                onSaved = { onSaved() }
            )
        }
    )
}

@Composable
fun AddressFormContent(
    existingAddress: UserAddress?,
    isEdit: Boolean,
    onBackClick: () -> Unit,
    onSaveAddress: (UserAddress) -> Unit
) {
    val context = LocalContext.current

    var label by rememberSaveable { mutableStateOf(existingAddress?.label ?: AddressLabel.HOME) }
    var recipientName by rememberSaveable { mutableStateOf(existingAddress?.recipientName.orEmpty()) }
    var recipientPhone by rememberSaveable { mutableStateOf(existingAddress?.recipientPhone.orEmpty()) }
    var province by rememberSaveable { mutableStateOf(existingAddress?.province ?: "East Java") }
    var city by rememberSaveable { mutableStateOf(existingAddress?.city.orEmpty()) }
    var district by rememberSaveable { mutableStateOf(existingAddress?.district.orEmpty()) }
    var subdistrict by rememberSaveable { mutableStateOf(existingAddress?.subdistrict.orEmpty()) }
    var postalCode by rememberSaveable { mutableStateOf(existingAddress?.postalCode.orEmpty()) }
    var streetAddress by rememberSaveable { mutableStateOf(existingAddress?.streetAddress.orEmpty()) }
    var locationDetails by rememberSaveable { mutableStateOf(existingAddress?.locationDetails.orEmpty()) }
    var deliveryInstructions by rememberSaveable { mutableStateOf(existingAddress?.deliveryInstructions.orEmpty()) }
    var latitude by rememberSaveable { mutableStateOf(existingAddress?.latitude) }
    var longitude by rememberSaveable { mutableStateOf(existingAddress?.longitude) }
    var isDefault by rememberSaveable { mutableStateOf(existingAddress?.isDefault ?: false) }

    var errors by remember { mutableStateOf(AddressFormErrors()) }
    var locationStatusNotice by rememberSaveable { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            val coords = readLastKnownDeviceLocation(context)
            if (coords != null) {
                latitude = coords.first
                longitude = coords.second
                locationStatusNotice = "Location pinned from device GPS."
            } else {
                locationStatusNotice = "GPS signal unavailable. Tap directly on the map to pin your location."
            }
        } else {
            locationStatusNotice = "Location permission denied. Tap directly on the map to select a pin."
        }
    }

    Scaffold(
        containerColor = HomeBackground,
        topBar = {
            BaraBoxTopBar(
                title = if (isEdit) "Edit Address" else "Add New Address",
                subtitle = "Recipient, street details & map pin",
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            Surface(color = PureWhite, shadowElevation = 8.dp) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = WarmDivider)
                    Button(
                        onClick = {
                            val draft = UserAddress(
                                id = existingAddress?.id.orEmpty(),
                                label = label,
                                recipientName = recipientName.trim(),
                                recipientPhone = recipientPhone.trim(),
                                province = province.trim(),
                                city = city.trim(),
                                district = district.trim(),
                                subdistrict = subdistrict.trim(),
                                postalCode = postalCode.trim(),
                                streetAddress = streetAddress.trim(),
                                locationDetails = locationDetails.trim(),
                                deliveryInstructions = deliveryInstructions.trim(),
                                latitude = latitude,
                                longitude = longitude,
                                isDefault = isDefault
                            )
                            val validation = AddressValidator.validate(draft)
                            errors = validation
                            if (!validation.hasErrors) {
                                onSaveAddress(draft)
                            }
                        },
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
                        Text(
                            text = if (isEdit) "Update Address" else "Save Address",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Address Label selector (Home, Kos, Office, Other)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Address Label",
                    style = MaterialTheme.typography.titleSmall,
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AddressLabel.entries.forEach { option ->
                        val selected = option == label
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { label = option },
                            shape = RoundedCornerShape(50),
                            color = if (selected) PrimaryOrange else PureWhite,
                            border = BorderStroke(1.dp, if (selected) PrimaryOrange else WarmDivider)
                        ) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) PureWhite else DarkBrown,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Recipient Information
            AddressFormField(
                label = "Recipient Name *",
                value = recipientName,
                onValueChange = { recipientName = it; errors = errors.copy(recipientName = null) },
                error = errors.recipientName
            )
            AddressFormField(
                label = "Recipient Phone Number *",
                value = recipientPhone,
                onValueChange = { recipientPhone = it; errors = errors.copy(recipientPhone = null) },
                keyboardType = KeyboardType.Phone,
                error = errors.recipientPhone
            )

            // Regional fields
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AddressFormField(
                    label = "Province *",
                    value = province,
                    onValueChange = { province = it; errors = errors.copy(province = null) },
                    error = errors.province,
                    modifier = Modifier.weight(1f)
                )
                AddressFormField(
                    label = "City *",
                    value = city,
                    onValueChange = { city = it; errors = errors.copy(city = null) },
                    error = errors.city,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AddressFormField(
                    label = "District *",
                    value = district,
                    onValueChange = { district = it; errors = errors.copy(district = null) },
                    error = errors.district,
                    modifier = Modifier.weight(1f)
                )
                AddressFormField(
                    label = "Subdistrict / Village",
                    value = subdistrict,
                    onValueChange = { subdistrict = it },
                    modifier = Modifier.weight(1f)
                )
            }
            AddressFormField(
                label = "Postal Code *",
                value = postalCode,
                onValueChange = { postalCode = it; errors = errors.copy(postalCode = null) },
                keyboardType = KeyboardType.Number,
                error = errors.postalCode
            )
            AddressFormField(
                label = "Full Street Address *",
                value = streetAddress,
                onValueChange = { streetAddress = it; errors = errors.copy(streetAddress = null) },
                singleLine = false,
                error = errors.streetAddress
            )
            AddressFormField(
                label = "Additional Location Details (optional)",
                value = locationDetails,
                onValueChange = { locationDetails = it }
            )
            AddressFormField(
                label = "Delivery Instructions (optional)",
                value = deliveryInstructions,
                onValueChange = { deliveryInstructions = it }
            )

            // Interactive OSM Map Pin Picker (Never fabricates coordinates)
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
                            text = "Map Pin Location",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold
                        )
                        if (latitude != null && longitude != null) {
                            TextButton(onClick = { latitude = null; longitude = null }) {
                                Text("Clear Pin", color = ErrorRed, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Text(
                        text = if (latitude != null && longitude != null) {
                            String.format(Locale.US, "Selected pin: %.5f, %.5f (tap map to adjust)", latitude, longitude)
                        } else {
                            "No coordinates saved yet. Tap anywhere on the map or use device GPS."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (latitude != null) SuccessGreen else SecondaryText
                    )

                    InteractiveAddressPinMap(
                        pinnedLat = latitude,
                        pinnedLng = longitude,
                        onMapTap = { lat, lng ->
                            latitude = lat
                            longitude = lng
                            locationStatusNotice = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )

                    OutlinedButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                val coords = readLastKnownDeviceLocation(context)
                                if (coords != null) {
                                    latitude = coords.first
                                    longitude = coords.second
                                    locationStatusNotice = "Location pinned from device GPS."
                                } else {
                                    locationStatusNotice = "GPS signal unavailable. Tap on the map to set your pin."
                                }
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PrimaryOrange),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryOrange),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Use My Current Location",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!locationStatusNotice.isNullOrBlank()) {
                        Text(
                            text = locationStatusNotice!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkBrown
                        )
                    }
                }
            }

            // Set as default checkbox
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isDefault = !isDefault },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = isDefault,
                    onCheckedChange = { isDefault = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = PrimaryOrange,
                        uncheckedColor = DarkBrown
                    )
                )
                Text(
                    text = "Set as default delivery address",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PrimaryText,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun InteractiveAddressPinMap(
    pinnedLat: Double?,
    pinnedLng: Double?,
    onMapTap: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    if (LocalInspectionMode.current) {
        Box(
            modifier = modifier.background(Color(0xFFE7EEDB)),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Place, contentDescription = null, tint = PrimaryOrange)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Interactive OSM Pin Picker",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkBrown
                )
            }
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val initialCenterLat = pinnedLat ?: -7.8826
    val initialCenterLng = pinnedLng ?: 112.5260

    val mapView = remember {
        Configuration.getInstance().userAgentValue = context.packageName
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(13.5)
            controller.setCenter(GeoPoint(initialCenterLat, initialCenterLng))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { mapView },
        update = { view ->
            view.overlays.clear()
            val tapOverlay = MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                    if (p != null) {
                        onMapTap(p.latitude, p.longitude)
                    }
                    return true
                }

                override fun longPressHelper(p: GeoPoint?): Boolean = false
            })
            view.overlays.add(tapOverlay)

            if (pinnedLat != null && pinnedLng != null) {
                val point = GeoPoint(pinnedLat, pinnedLng)
                val marker = Marker(view).apply {
                    position = point
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Selected Delivery Pin"
                }
                view.overlays.add(marker)
                view.controller.animateTo(point)
            }
            view.invalidate()
        }
    )
}

@SuppressLint("MissingPermission")
private fun readLastKnownDeviceLocation(context: Context): Pair<Double, Double>? {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    for (provider in providers) {
        val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        if (loc != null) {
            return loc.latitude to loc.longitude
        }
    }
    return null
}

@Composable
private fun AddressFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            isError = !error.isNullOrBlank(),
            singleLine = singleLine,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PureWhite,
                unfocusedContainerColor = PureWhite,
                focusedBorderColor = PrimaryOrange,
                unfocusedBorderColor = WarmDivider,
                errorBorderColor = ErrorRed
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!error.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = error,
                style = MaterialTheme.typography.labelSmall,
                color = ErrorRed
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AddressFormPreview() {
    BaraboxTheme {
        AddressFormContent(
            existingAddress = null,
            isEdit = false,
            onBackClick = {},
            onSaveAddress = {}
        )
    }
}

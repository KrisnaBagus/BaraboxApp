package com.barabox.app.features.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.data.model.ProfileValidationErrors
import com.barabox.app.viewmodel.BaraboxAppViewModel

/**
 * Shown right after login when a newly registered user has not completed
 * required personal data (Full Name + Phone Number). Saves directly to Laravel MySQL.
 */
@Composable
fun CompleteProfileScreen(
    appViewModel: BaraboxAppViewModel,
    onCompleted: () -> Unit
) {
    val profile by appViewModel.userProfile.collectAsState()
    val context = LocalContext.current

    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var phoneNumber by remember(profile.phoneNumber) { mutableStateOf(profile.phoneNumber) }
    var errors by remember { mutableStateOf(ProfileValidationErrors()) }
    var avatarFeedback by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val (ok, err) = appViewModel.updateProfilePicture(uri.toString(), mime, null)
            avatarFeedback = if (ok) "Foto profil dipilih." else err
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Lengkapi Data Diri",
            subtitle = "Langkah terakhir sebelum mulai memesan BBQ"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, WarmDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Halo! Lengkapi profil akunmu dulu ya",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkBrown
                    )
                    Text(
                        text = "Nomor telepon aktif diperlukan agar kurir BaraBox dapat menghubungi kamu saat pengiriman dan penjemputan peralatan BBQ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(
                            fullName = fullName.ifBlank { profile.fullName },
                            avatarUri = profile.avatarUri,
                            sizeDp = 64
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PrimaryOrange)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CameraAlt,
                                contentDescription = null,
                                tint = PrimaryOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pilih Foto (Opsional)", color = PrimaryOrange)
                        }
                    }

                    avatarFeedback?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            errors = errors.copy(fullNameError = null)
                        },
                        label = { Text("Nama Lengkap") },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        isError = errors.fullNameError != null,
                        supportingText = errors.fullNameError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = {
                            phoneNumber = it
                            errors = errors.copy(phoneError = null)
                        },
                        label = { Text("Nomor Telepon / WhatsApp") },
                        placeholder = { Text("Contoh: 081234567890") },
                        leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                        isError = errors.phoneError != null,
                        supportingText = errors.phoneError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    BaraBoxPrimaryButton(
                        text = "Simpan & Lanjutkan",
                        onClick = {
                            val (ok, validationErrors) = appViewModel.updateProfileInfo(fullName, phoneNumber)
                            errors = validationErrors
                            if (ok) {
                                onCompleted()
                            }
                        }
                    )
                }
            }
        }
    }
}

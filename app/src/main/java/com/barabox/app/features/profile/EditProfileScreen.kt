package com.barabox.app.features.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.barabox.app.core.components.BaraBoxPrimaryButton
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.DarkBrown
import com.barabox.app.core.theme.ErrorRed
import com.barabox.app.core.theme.ErrorRedContainer
import com.barabox.app.core.theme.HomeBackground
import com.barabox.app.core.theme.OrangeContainer
import com.barabox.app.core.theme.PrimaryOrange
import com.barabox.app.core.theme.PrimaryText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SecondaryText
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.SuccessGreenContainer
import com.barabox.app.core.theme.WarmDivider
import com.barabox.app.data.model.ProfileValidationErrors
import com.barabox.app.viewmodel.BaraboxAppViewModel

@Composable
fun EditProfileScreen(
    appViewModel: BaraboxAppViewModel,
    onBackClick: () -> Unit
) {
    val profile by appViewModel.userProfile.collectAsState()
    val context = LocalContext.current

    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var phoneNumber by remember(profile.phoneNumber) { mutableStateOf(profile.phoneNumber) }
    var basicErrors by remember { mutableStateOf(ProfileValidationErrors()) }
    var basicMessage by remember { mutableStateOf<String?>(null) }

    // Secure email change state
    var newEmail by remember { mutableStateOf("") }
    var verificationCode by remember { mutableStateOf("") }
    var emailStatusMessage by remember { mutableStateOf<String?>(null) }
    var emailStatusIsError by remember { mutableStateOf(false) }

    // Password change state
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }
    var passwordErrors by remember { mutableStateOf(ProfileValidationErrors()) }
    var passwordMessage by remember { mutableStateOf<String?>(null) }

    var avatarFeedback by remember { mutableStateOf<String?>(null) }
    var avatarIsError by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val (ok, err) = appViewModel.updateProfilePicture(uri.toString(), mimeType, null)
            avatarIsError = !ok
            avatarFeedback = if (ok) "Profile photo updated." else err
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBackground)
    ) {
        BaraBoxTopBar(
            title = "Edit Profile",
            subtitle = "Personal Information & Security",
            onBackClick = onBackClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Profile Picture
            item {
                FormCard(title = "Profile Picture") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(
                            fullName = profile.fullName,
                            avatarUri = profile.avatarUri,
                            sizeDp = 72
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "JPG, PNG, or WEBP up to 2 MB",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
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
                                Text("Change Photo", color = PrimaryOrange)
                            }
                        }
                    }
                    avatarFeedback?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        FeedbackBanner(text = msg, isError = avatarIsError)
                    }
                }
            }

            // 2. Basic Info (Name & Phone)
            item {
                FormCard(title = "Personal Details") {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            basicErrors = basicErrors.copy(fullNameError = null)
                            basicMessage = null
                        },
                        label = { Text("Full Name") },
                        isError = basicErrors.fullNameError != null,
                        supportingText = basicErrors.fullNameError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = {
                            phoneNumber = it
                            basicErrors = basicErrors.copy(phoneError = null)
                            basicMessage = null
                        },
                        label = { Text("Phone Number") },
                        isError = basicErrors.phoneError != null,
                        supportingText = basicErrors.phoneError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    basicMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        FeedbackBanner(text = msg, isError = false)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    BaraBoxPrimaryButton(
                        text = "Save Personal Info",
                        onClick = {
                            val (ok, errs) = appViewModel.updateProfileInfo(fullName, phoneNumber)
                            basicErrors = errs
                            basicMessage = if (ok) "Profile information updated." else null
                        }
                    )
                }
            }

            // 3. Secure Email Update
            item {
                FormCard(title = "Update Email (Verified)") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.MarkEmailRead,
                            contentDescription = null,
                            tint = PrimaryOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Current: ${profile.email.ifBlank { "Not set" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryText
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newEmail,
                        onValueChange = { newEmail = it },
                        label = { Text("New Email Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val (ok, msg) = appViewModel.requestEmailChange(newEmail)
                            emailStatusIsError = !ok
                            emailStatusMessage = msg
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryOrange),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send Verification Code", color = PureWhite)
                    }

                    if (!profile.pendingEmail.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = verificationCode,
                            onValueChange = { verificationCode = it },
                            label = { Text("6-Digit Verification Code") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val (ok, msg) = appViewModel.verifyEmailChange(verificationCode)
                                emailStatusIsError = !ok
                                emailStatusMessage = msg
                                if (ok) {
                                    newEmail = ""
                                    verificationCode = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SuccessGreen),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Verify & Update Email", color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    emailStatusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        FeedbackBanner(text = msg, isError = emailStatusIsError)
                    }
                }
            }

            // 4. Change Password
            item {
                FormCard(title = "Change Password") {
                    val visual = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation()
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = {
                            currentPassword = it
                            passwordErrors = passwordErrors.copy(currentPasswordError = null)
                            passwordMessage = null
                        },
                        label = { Text("Current Password") },
                        visualTransformation = visual,
                        trailingIcon = {
                            IconButton(onClick = { showPasswords = !showPasswords }) {
                                Icon(
                                    imageVector = if (showPasswords) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        isError = passwordErrors.currentPasswordError != null,
                        supportingText = passwordErrors.currentPasswordError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            passwordErrors = passwordErrors.copy(newPasswordError = null)
                            passwordMessage = null
                        },
                        label = { Text("New Password (min 8 chars)") },
                        visualTransformation = visual,
                        isError = passwordErrors.newPasswordError != null,
                        supportingText = passwordErrors.newPasswordError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            passwordErrors = passwordErrors.copy(confirmPasswordError = null)
                            passwordMessage = null
                        },
                        label = { Text("Confirm New Password") },
                        visualTransformation = visual,
                        isError = passwordErrors.confirmPasswordError != null,
                        supportingText = passwordErrors.confirmPasswordError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    passwordMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        FeedbackBanner(text = msg, isError = false)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val (ok, errs) = appViewModel.changePassword(
                                currentPassword,
                                newPassword,
                                confirmPassword
                            )
                            passwordErrors = errs
                            if (ok) {
                                currentPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                                passwordMessage = "Password changed securely."
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkBrown),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Update Password", color = PureWhite)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
internal fun FormCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, WarmDivider),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkBrown
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
internal fun FeedbackBanner(text: String, isError: Boolean) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isError) ErrorRedContainer else SuccessGreenContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = if (isError) ErrorRed else SuccessGreen,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

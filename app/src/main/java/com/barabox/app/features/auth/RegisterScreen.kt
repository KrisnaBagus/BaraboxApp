package com.barabox.app.features.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.barabox.app.core.components.BaraBoxPrimaryButton
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.EmberRed
import com.barabox.app.core.theme.MutedText
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.SuccessGreenContainer
import com.barabox.app.core.theme.WarmCream

@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit,
    onRegisterSuccess: (name: String, identifier: String) -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()

    RegisterScreenContent(
        uiState = uiState,
        onNameChange = authViewModel::onRegisterNameChange,
        onIdentifierChange = authViewModel::onRegisterIdentifierChange,
        onPasswordChange = authViewModel::onRegisterPasswordChange,
        onConfirmPasswordChange = authViewModel::onRegisterConfirmPasswordChange,
        onTogglePasswordVisibility = authViewModel::toggleRegisterPasswordVisibility,
        onToggleConfirmVisibility = authViewModel::toggleRegisterConfirmVisibility,
        onRegisterClick = { authViewModel.submitRegister(onRegisterSuccess) },
        onNavigateToLogin = onNavigateToLogin
    )
}

@Composable
fun RegisterScreenContent(
    uiState: AuthUiState,
    onNameChange: (String) -> Unit,
    onIdentifierChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onToggleConfirmVisibility: () -> Unit,
    onRegisterClick: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmCream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        AuthBrandHeroCard()

        Spacer(modifier = Modifier.height(18.dp))

        AuthModeTabs(
            isLoginSelected = false,
            onLoginClick = onNavigateToLogin,
            onRegisterClick = {}
        )

        Spacer(modifier = Modifier.height(18.dp))

        if (!uiState.registerSuccessMessage.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = SuccessGreenContainer
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = uiState.registerSuccessMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = SuccessGreen,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        BaraBoxTextField(
            label = "Full Name",
            value = uiState.registerName,
            onValueChange = onNameChange,
            placeholder = "Enter your full name",
            leadingIcon = Icons.Outlined.Person,
            errorMessage = uiState.registerNameError,
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Next
        )

        Spacer(modifier = Modifier.height(12.dp))

        BaraBoxTextField(
            label = "Email / Phone Number",
            value = uiState.registerIdentifier,
            onValueChange = onIdentifierChange,
            placeholder = "name@email.com or 0812xxxx",
            leadingIcon = Icons.Outlined.Email,
            errorMessage = uiState.registerIdentifierError,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        )

        Spacer(modifier = Modifier.height(12.dp))

        BaraBoxTextField(
            label = "Password",
            value = uiState.registerPassword,
            onValueChange = onPasswordChange,
            placeholder = "Minimum 6 characters",
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            passwordVisible = uiState.registerPasswordVisible,
            onTogglePasswordVisibility = onTogglePasswordVisibility,
            errorMessage = uiState.registerPasswordError,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Next
        )

        Spacer(modifier = Modifier.height(12.dp))

        BaraBoxTextField(
            label = "Confirm Password",
            value = uiState.registerConfirmPassword,
            onValueChange = onConfirmPasswordChange,
            placeholder = "Re-enter your password",
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            passwordVisible = uiState.registerConfirmVisible,
            onTogglePasswordVisibility = onToggleConfirmVisibility,
            errorMessage = uiState.registerConfirmError,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        )

        Spacer(modifier = Modifier.height(20.dp))

        BaraBoxPrimaryButton(
            text = "Register Now",
            onClick = onRegisterClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Already have an account? ",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedText
            )
            Text(
                text = "Login",
                style = MaterialTheme.typography.labelLarge,
                color = EmberRed,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onNavigateToLogin)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun RegisterScreenPreview() {
    BaraboxTheme {
        RegisterScreenContent(
            uiState = AuthUiState(
                registerName = "Krisna Pratama",
                registerIdentifier = "krisna@barabox.id",
                registerPassword = "password123",
                registerConfirmPassword = "password123"
            ),
            onNameChange = {},
            onIdentifierChange = {},
            onPasswordChange = {},
            onConfirmPasswordChange = {},
            onTogglePasswordVisibility = {},
            onToggleConfirmVisibility = {},
            onRegisterClick = {},
            onNavigateToLogin = {}
        )
    }
}

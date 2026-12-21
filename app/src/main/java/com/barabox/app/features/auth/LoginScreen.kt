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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.HorizontalDivider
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
import com.barabox.app.core.theme.WarmDivider

@Composable
fun LoginScreen(
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    onLoginSuccess: (name: String, identifier: String) -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()

    LoginScreenContent(
        uiState = uiState,
        onIdentifierChange = authViewModel::onLoginIdentifierChange,
        onPasswordChange = authViewModel::onLoginPasswordChange,
        onTogglePasswordVisibility = authViewModel::toggleLoginPasswordVisibility,
        onLoginClick = { authViewModel.submitLogin(onLoginSuccess) },
        onGoogleSignInClick = { authViewModel.submitGoogleSignIn(onLoginSuccess) },
        onNavigateToRegister = onNavigateToRegister,
        onNavigateToForgotPassword = onNavigateToForgotPassword
    )
}

@Composable
fun LoginScreenContent(
    uiState: AuthUiState,
    onIdentifierChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onLoginClick: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit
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
            isLoginSelected = true,
            onLoginClick = {},
            onRegisterClick = onNavigateToRegister
        )

        Spacer(modifier = Modifier.height(18.dp))

        BaraBoxTextField(
            label = "Email / Phone Number",
            value = uiState.loginIdentifier,
            onValueChange = onIdentifierChange,
            placeholder = "name@email.com or 0812xxxx",
            leadingIcon = Icons.Outlined.Email,
            errorMessage = uiState.loginIdentifierError,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        )

        Spacer(modifier = Modifier.height(14.dp))

        BaraBoxTextField(
            label = "Password",
            value = uiState.loginPassword,
            onValueChange = onPasswordChange,
            placeholder = "Enter your password",
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            passwordVisible = uiState.loginPasswordVisible,
            onTogglePasswordVisibility = onTogglePasswordVisibility,
            errorMessage = uiState.loginPasswordError,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "Forgot password?",
                style = MaterialTheme.typography.labelMedium,
                color = EmberRed,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onNavigateToForgotPassword)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!uiState.loginInfoMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SuccessGreenContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = uiState.loginInfoMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = SuccessGreen,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        BaraBoxPrimaryButton(
            text = if (uiState.isSubmittingAuth) "Signing In..." else "Login Now",
            onClick = onLoginClick
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun LoginScreenPreview() {
    BaraboxTheme {
        LoginScreenContent(
            uiState = AuthUiState(
                loginIdentifier = "krisna@barabox.id",
                loginPassword = "password123"
            ),
            onIdentifierChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onLoginClick = {},
            onGoogleSignInClick = {},
            onNavigateToRegister = {},
            onNavigateToForgotPassword = {}
        )
    }
}

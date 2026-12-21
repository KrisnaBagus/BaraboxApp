package com.barabox.app.features.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.barabox.app.core.components.BaraBoxPrimaryButton
import com.barabox.app.core.components.BaraBoxSecondaryButton
import com.barabox.app.core.components.BaraBoxTopBar
import com.barabox.app.core.theme.BaraboxTheme
import com.barabox.app.core.theme.CharcoalBlack
import com.barabox.app.core.theme.EmberRed
import com.barabox.app.core.theme.FireOrange
import com.barabox.app.core.theme.MutedText
import com.barabox.app.core.theme.PureWhite
import com.barabox.app.core.theme.SuccessGreen
import com.barabox.app.core.theme.SuccessGreenContainer
import com.barabox.app.core.theme.WarmCream

@Composable
fun ForgotPasswordScreen(
    onBackToLogin: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()

    ForgotPasswordScreenContent(
        uiState = uiState,
        onIdentifierChange = authViewModel::onForgotIdentifierChange,
        onSendResetClick = authViewModel::submitForgotPassword,
        onBackToLogin = onBackToLogin
    )
}

@Composable
fun ForgotPasswordScreenContent(
    uiState: AuthUiState,
    onIdentifierChange: (String) -> Unit,
    onSendResetClick: () -> Unit,
    onBackToLogin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmCream)
    ) {
        BaraBoxTopBar(
            title = "Forgot Password",
            subtitle = "BARABOX X BUTCHER GRILL & PACK",
            onBackClick = onBackToLogin
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(FireOrange, EmberRed)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.16f))
                )
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = "Reset Password",
                        tint = PureWhite,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Reset your password",
                style = MaterialTheme.typography.headlineMedium,
                color = CharcoalBlack
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Enter your registered email address or phone number. We will send password reset instructions to your account.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedText
            )

            Spacer(modifier = Modifier.height(20.dp))

            BaraBoxTextField(
                label = "Email / Phone Number",
                value = uiState.forgotIdentifier,
                onValueChange = onIdentifierChange,
                placeholder = "name@email.com or 0812xxxx",
                leadingIcon = Icons.Outlined.Email,
                errorMessage = uiState.forgotIdentifierError,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done
            )

            Spacer(modifier = Modifier.height(18.dp))

            BaraBoxPrimaryButton(
                text = "Send Reset Instructions",
                onClick = onSendResetClick
            )

            if (!uiState.resetSentTo.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(18.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = SuccessGreenContainer,
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Reset instructions sent",
                                style = MaterialTheme.typography.titleSmall,
                                color = SuccessGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Simulated reset link has been sent to ${uiState.resetSentTo}. Please check your inbox or SMS.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalBlack
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                BaraBoxSecondaryButton(
                    text = "Back to Login",
                    onClick = onBackToLogin
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ForgotPasswordScreenPreview() {
    BaraboxTheme {
        ForgotPasswordScreenContent(
            uiState = AuthUiState(
                forgotIdentifier = "krisna@barabox.id",
                resetSentTo = "krisna@barabox.id"
            ),
            onIdentifierChange = {},
            onSendResetClick = {},
            onBackToLogin = {}
        )
    }
}

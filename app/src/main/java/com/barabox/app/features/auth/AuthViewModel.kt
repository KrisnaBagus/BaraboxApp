package com.barabox.app.features.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.barabox.app.data.remote.AuthApiClient
import com.barabox.app.data.remote.AuthApiResult
import com.barabox.app.data.remote.AuthSessionResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    // Login
    val loginIdentifier: String = "",
    val loginPassword: String = "",
    val loginPasswordVisible: Boolean = false,
    val loginIdentifierError: String? = null,
    val loginPasswordError: String? = null,
    val loginInfoMessage: String? = null,
    val isSubmittingAuth: Boolean = false,

    // Register
    val registerName: String = "",
    val registerIdentifier: String = "",
    val registerPassword: String = "",
    val registerConfirmPassword: String = "",
    val registerPasswordVisible: Boolean = false,
    val registerConfirmVisible: Boolean = false,
    val registerNameError: String? = null,
    val registerIdentifierError: String? = null,
    val registerPasswordError: String? = null,
    val registerConfirmError: String? = null,
    val registerSuccessMessage: String? = null,

    // Forgot Password
    val forgotIdentifier: String = "",
    val forgotIdentifierError: String? = null,
    val resetSentTo: String? = null
)

class AuthViewModel(
    private val authApiClient: AuthApiClient = AuthApiClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var latestAuthSession: AuthSessionResponse? = null

    fun consumeAuthSession(): AuthSessionResponse? {
        val current = latestAuthSession
        latestAuthSession = null
        return current
    }

    // --- Login Actions ---

    fun onLoginIdentifierChange(value: String) {
        _uiState.update { it.copy(loginIdentifier = value, loginIdentifierError = null) }
    }

    fun onLoginPasswordChange(value: String) {
        _uiState.update { it.copy(loginPassword = value, loginPasswordError = null) }
    }

    fun toggleLoginPasswordVisibility() {
        _uiState.update { it.copy(loginPasswordVisible = !it.loginPasswordVisible) }
    }

    fun submitLogin(onSuccess: (name: String, identifier: String) -> Unit) {
        val state = _uiState.value
        val identifier = state.loginIdentifier.trim()
        val identifierError = validateIdentifier(identifier)
        val passwordError = if (state.loginPassword.length < 6) {
            "Password must be at least 6 characters"
        } else {
            null
        }

        if (identifierError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    loginIdentifierError = identifierError,
                    loginPasswordError = passwordError
                )
            }
            return
        }

        _uiState.update { it.copy(isSubmittingAuth = true, loginPasswordError = null, loginInfoMessage = null) }
        viewModelScope.launch {
            when (val res = authApiClient.login(identifier, state.loginPassword)) {
                is AuthApiResult.Success -> {
                    latestAuthSession = res.session
                    _uiState.update { it.copy(isSubmittingAuth = false, loginPassword = "") }
                    onSuccess(res.session.name, res.session.email.ifBlank { identifier })
                }
                is AuthApiResult.Error -> {
                    latestAuthSession = null
                    val message = res.message.ifBlank {
                        "Tidak dapat terhubung ke server BaraBox. Periksa koneksi internet Anda lalu coba lagi."
                    }
                    _uiState.update { it.copy(isSubmittingAuth = false, loginPasswordError = message) }
                }
            }
        }
    }

    fun submitGoogleSignIn(onSuccess: (name: String, identifier: String) -> Unit) {
        _uiState.update {
            it.copy(
                loginPasswordError = "Google Sign-In memerlukan konfigurasi OAuth Google Cloud. Silakan Login atau Register dengan Email & Password Anda."
            )
        }
    }

    // --- Register Actions ---

    fun onRegisterNameChange(value: String) {
        _uiState.update { it.copy(registerName = value, registerNameError = null, registerSuccessMessage = null) }
    }

    fun onRegisterIdentifierChange(value: String) {
        _uiState.update { it.copy(registerIdentifier = value, registerIdentifierError = null, registerSuccessMessage = null) }
    }

    fun onRegisterPasswordChange(value: String) {
        _uiState.update { it.copy(registerPassword = value, registerPasswordError = null, registerSuccessMessage = null) }
    }

    fun onRegisterConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(registerConfirmPassword = value, registerConfirmError = null, registerSuccessMessage = null) }
    }

    fun toggleRegisterPasswordVisibility() {
        _uiState.update { it.copy(registerPasswordVisible = !it.registerPasswordVisible) }
    }

    fun toggleRegisterConfirmVisibility() {
        _uiState.update { it.copy(registerConfirmVisible = !it.registerConfirmVisible) }
    }

    fun submitRegister(onSuccess: (name: String, identifier: String) -> Unit) {
        val state = _uiState.value
        val name = state.registerName.trim()
        val identifier = state.registerIdentifier.trim()

        val nameError = if (name.length < 2) "Please enter your full name" else null
        val identifierError = validateIdentifier(identifier)
        val passwordError = if (state.registerPassword.length < 6) {
            "Password must be at least 6 characters"
        } else {
            null
        }
        val confirmError = if (state.registerConfirmPassword != state.registerPassword) {
            "Passwords do not match"
        } else {
            null
        }

        if (nameError != null || identifierError != null || passwordError != null || confirmError != null) {
            _uiState.update {
                it.copy(
                    registerNameError = nameError,
                    registerIdentifierError = identifierError,
                    registerPasswordError = passwordError,
                    registerConfirmError = confirmError
                )
            }
            return
        }

        _uiState.update { it.copy(isSubmittingAuth = true, registerIdentifierError = null, registerSuccessMessage = null) }
        viewModelScope.launch {
            when (val res = authApiClient.register(name, identifier, state.registerPassword)) {
                is AuthApiResult.Success -> {
                    // Do NOT auto-enter dashboard on register: pre-fill Login screen so user genuinely signs in
                    latestAuthSession = null
                    val registeredEmail = res.session.email.ifBlank { identifier }
                    _uiState.update {
                        it.copy(
                            isSubmittingAuth = false,
                            registerName = "",
                            registerIdentifier = "",
                            registerPassword = "",
                            registerConfirmPassword = "",
                            loginIdentifier = registeredEmail,
                            loginPassword = "",
                            loginPasswordError = null,
                            loginInfoMessage = "Akun Berhasil Dibuat"
                        )
                    }
                    onSuccess(res.session.name, registeredEmail)
                }
                is AuthApiResult.Error -> {
                    latestAuthSession = null
                    val message = res.message.ifBlank {
                        "Tidak dapat terhubung ke server BaraBox. Periksa koneksi internet Anda lalu coba lagi."
                    }
                    _uiState.update { it.copy(isSubmittingAuth = false, registerIdentifierError = message) }
                }
            }
        }
    }

    // --- Forgot Password Actions ---

    fun onForgotIdentifierChange(value: String) {
        _uiState.update { it.copy(forgotIdentifier = value, forgotIdentifierError = null, resetSentTo = null) }
    }

    fun submitForgotPassword() {
        val identifier = _uiState.value.forgotIdentifier.trim()
        val error = validateIdentifier(identifier)
        if (error != null) {
            _uiState.update { it.copy(forgotIdentifierError = error, resetSentTo = null) }
            return
        }
        _uiState.update { it.copy(forgotIdentifierError = null, resetSentTo = identifier) }
    }

    // --- Validation Helpers ---

    private fun validateIdentifier(value: String): String? {
        if (value.isBlank()) return "Email or phone number is required"
        val isEmail = value.contains("@")
        return if (isEmail) {
            if (!Patterns.EMAIL_ADDRESS.matcher(value).matches()) {
                "Enter a valid email address"
            } else {
                null
            }
        } else {
            val digits = value.filter { it.isDigit() }
            if (digits.length < 9) {
                "Enter a valid phone number (min 9 digits) or email"
            } else {
                null
            }
        }
    }

    private fun deriveDisplayName(identifier: String): String {
        return if (identifier.contains("@")) {
            identifier.substringBefore("@")
                .replace(".", " ")
                .replace("_", " ")
                .split(" ")
                .filter { it.isNotBlank() }
                .joinToString(" ") { part ->
                    part.replaceFirstChar { c -> c.uppercaseChar() }
                }
                .ifBlank { "Barabox Member" }
        } else {
            "Barabox Member"
        }
    }
}

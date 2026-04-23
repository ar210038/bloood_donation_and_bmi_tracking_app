package com.example.bloood.model

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import com.example.bloood.Repo.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    // ── UI state ──────────────────────────────────────────────────────────

    sealed class AuthUiState {
        object Idle : AuthUiState()
        object Loading : AuthUiState()
        object Success : AuthUiState()
        /** New user: send to onboarding */
        object NewUser : AuthUiState()
        /** Existing user with complete profile: send to main */
        object ExistingUser : AuthUiState()
        data class OtpSent(val verificationId: String) : AuthUiState()
        data class Error(val message: String) : AuthUiState()
    }

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    // OTP verification ID stored between send and verify steps
    private var storedVerificationId: String? = null

    // ── Email auth ────────────────────────────────────────────────────────

    fun registerWithEmail(email: String, password: String, confirmPassword: String) {
        if (!validateEmailPassword(email, password, confirmPassword)) return
        _uiState.value = AuthUiState.Loading
        viewModelScope.launch {
            authRepository.registerWithEmail(email, password)
                .onSuccess { _uiState.value = AuthUiState.NewUser }
                .onFailure { _uiState.value = AuthUiState.Error(friendlyError(it)) }
        }
    }

    fun loginWithEmail(email: String, password: String) {
        if (email.isBlank()) { _uiState.value = AuthUiState.Error("Enter your email"); return }
        if (password.isBlank()) { _uiState.value = AuthUiState.Error("Enter your password"); return }
        _uiState.value = AuthUiState.Loading
        viewModelScope.launch {
            authRepository.loginWithEmail(email, password)
                .onSuccess { user ->
                    // Check if onboarding was already completed
                    val profileComplete = authRepository.isProfileComplete(user.uid)
                    _uiState.value = if (profileComplete) AuthUiState.ExistingUser
                    else AuthUiState.NewUser
                }
                .onFailure { _uiState.value = AuthUiState.Error(friendlyError(it)) }
        }
    }

    // ── Phone OTP auth ────────────────────────────────────────────────────

    fun sendOtp(phone: String, activity: Activity) {
        val formatted = formatPhoneNumber(phone)
        if (formatted == null) {
            _uiState.value = AuthUiState.Error("Enter a valid phone number (e.g. 01XXXXXXXXX)")
            return
        }
        _uiState.value = AuthUiState.Loading

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                // Auto-retrieved OTP (rare on real devices)
                viewModelScope.launch { signInWithCredential(credential) }
            }
            override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                _uiState.value = AuthUiState.Error(friendlyError(e))
            }
            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                storedVerificationId = verificationId
                _uiState.value = AuthUiState.OtpSent(verificationId)
            }
        }
        authRepository.sendOtp(formatted, activity, callbacks)
    }

    fun verifyOtp(otp: String) {
        val vid = storedVerificationId
        if (vid == null) { _uiState.value = AuthUiState.Error("Request OTP first"); return }
        if (otp.length != 6) { _uiState.value = AuthUiState.Error("Enter the 6-digit OTP"); return }
        _uiState.value = AuthUiState.Loading
        val credential = PhoneAuthProvider.getCredential(vid, otp)
        viewModelScope.launch { signInWithCredential(credential) }
    }

    private suspend fun signInWithCredential(credential: PhoneAuthCredential) {
        authRepository.signInWithPhoneCredential(credential)
            .onSuccess { user ->
                val profileComplete = authRepository.isProfileComplete(user.uid)
                _uiState.value = if (profileComplete) AuthUiState.ExistingUser
                else AuthUiState.NewUser
            }
            .onFailure { _uiState.value = AuthUiState.Error(friendlyError(it)) }
    }

    // ── Password reset ────────────────────────────────────────────────────

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) { _uiState.value = AuthUiState.Error("Enter your email"); return }
        _uiState.value = AuthUiState.Loading
        viewModelScope.launch {
            authRepository.sendPasswordReset(email)
                .onSuccess { _uiState.value = AuthUiState.Success }
                .onFailure { _uiState.value = AuthUiState.Error(friendlyError(it)) }
        }
    }

    fun signOut() = authRepository.signOut()

    fun resetState() { _uiState.value = AuthUiState.Idle }

    // ── Helpers ───────────────────────────────────────────────────────────

    /** Format Bangladeshi phone number to E.164 (+880XXXXXXXXXX) */
    private fun formatPhoneNumber(phone: String): String? {
        val digits = phone.filter { it.isDigit() }
        return when {
            digits.startsWith("880") && digits.length == 13 -> "+$digits"
            digits.startsWith("0") && digits.length == 11   -> "+880${digits.drop(1)}"
            digits.length == 10                              -> "+880$digits"
            else -> null
        }
    }

    private fun validateEmailPassword(
        email: String, password: String, confirmPassword: String
    ): Boolean {
        if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.value = AuthUiState.Error("Enter a valid email address"); return false
        }
        if (password.length < 6) {
            _uiState.value = AuthUiState.Error("Password must be at least 6 characters"); return false
        }
        if (password != confirmPassword) {
            _uiState.value = AuthUiState.Error("Passwords do not match"); return false
        }
        return true
    }

    private fun friendlyError(e: Throwable): String = when {
        e.message?.contains("email address is already in use") == true ->
            "This email is already registered. Try logging in."
        e.message?.contains("no user record") == true ->
            "No account found with this email."
        e.message?.contains("password is invalid") == true ||
                e.message?.contains("INVALID_PASSWORD") == true ->
            "Incorrect password. Please try again."
        e.message?.contains("network") == true ->
            "Network error. Check your connection."
        e.message?.contains("blocked") == true ->
            "Too many attempts. Please wait and try again."
        else -> e.message ?: "Something went wrong. Please try again."
    }
}
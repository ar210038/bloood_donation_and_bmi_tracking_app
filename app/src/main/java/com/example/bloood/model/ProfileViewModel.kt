package com.example.bloood.model

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.example.bloood.data.User
import com.example.bloood.Repo.UserRepository
import com.example.bloood.Constants
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    val uid: String get() = auth.currentUser?.uid ?: ""

    // ── Live user profile from Firestore ─────────────────────────────────

    val userProfile: StateFlow<User?> = userRepository
        .getUserFlow(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ── UI state ──────────────────────────────────────────────────────────

    sealed class ProfileUiState {
        object Idle : ProfileUiState()
        object Loading : ProfileUiState()
        object SaveSuccess : ProfileUiState()
        data class EligibilityWarning(val daysLeft: Long) : ProfileUiState()
        data class Error(val message: String) : ProfileUiState()
    }

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Idle)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    // Upload progress 0–100, -1 = idle
    private val _uploadProgress = MutableStateFlow(-1)
    val uploadProgress: StateFlow<Int> = _uploadProgress.asStateFlow()

    // ── Onboarding: create profile ────────────────────────────────────────

    fun createProfile(user: User) {
        if (!validateProfile(user)) return
        _uiState.value = ProfileUiState.Loading
        viewModelScope.launch {
            userRepository.createProfile(uid, user.copy(uid = uid))
                .onSuccess { _uiState.value = ProfileUiState.SaveSuccess }
                .onFailure { _uiState.value = ProfileUiState.Error(it.message ?: "Failed to save profile") }
        }
    }

    // ── Dashboard: update individual fields ───────────────────────────────

    fun updatePhysicalStats(heightCm: Float, weightKg: Float) {
        _uiState.value = ProfileUiState.Loading
        viewModelScope.launch {
            userRepository.updateProfile(
                uid, mapOf("heightCm" to heightCm, "weightKg" to weightKg)
            )
                .onSuccess { _uiState.value = ProfileUiState.SaveSuccess }
                .onFailure { _uiState.value = ProfileUiState.Error(it.message ?: "Update failed") }
        }
    }

    fun updateLastDonationDate(dateMillis: Long) {
        viewModelScope.launch {
            userRepository.updateLastDonationDate(uid, dateMillis)
                .onSuccess { _uiState.value = ProfileUiState.SaveSuccess }
                .onFailure { _uiState.value = ProfileUiState.Error(it.message ?: "Update failed") }
        }
    }

    // ── Profile picture ───────────────────────────────────────────────────

    fun uploadProfilePicture(imageUri: Uri) {
        _uploadProgress.value = 0
        _uiState.value = ProfileUiState.Loading
        viewModelScope.launch {
            userRepository.uploadProfilePicture(uid, imageUri)
                .onSuccess {
                    _uploadProgress.value = -1
                    _uiState.value = ProfileUiState.SaveSuccess
                }
                .onFailure {
                    _uploadProgress.value = -1
                    _uiState.value = ProfileUiState.Error(it.message ?: "Upload failed")
                }
        }
    }

    // ── Donor toggle with 90-day eligibility check ────────────────────────

    fun toggleDonorStatus(wantsToBeDonor: Boolean) {
        val user = userProfile.value ?: return

        if (!wantsToBeDonor) {
            // Deactivating — no eligibility check needed
            deactivateDonor()
            return
        }

        // Check blood group filled in
        if (user.bloodGroup.isBlank()) {
            _uiState.value = ProfileUiState.Error("Please set your blood group in your profile first.")
            return
        }

        // Check 90-day donation gap
        val daysSince = user.daysSinceLastDonation()
        if (daysSince != null && daysSince < Constants.MIN_DONATION_GAP_DAYS) {
            val daysLeft = Constants.MIN_DONATION_GAP_DAYS - daysSince
            _uiState.value = ProfileUiState.EligibilityWarning(daysLeft)
            return
        }

        activateDonor(user)
    }

    private fun activateDonor(user: User) {
        _uiState.value = ProfileUiState.Loading
        viewModelScope.launch {
            userRepository.activateDonor(uid, user)
                .onSuccess { _uiState.value = ProfileUiState.SaveSuccess }
                .onFailure { _uiState.value = ProfileUiState.Error(it.message ?: "Failed to register as donor") }
        }
    }

    private fun deactivateDonor() {
        _uiState.value = ProfileUiState.Loading
        viewModelScope.launch {
            userRepository.deactivateDonor(uid)
                .onSuccess { _uiState.value = ProfileUiState.SaveSuccess }
                .onFailure { _uiState.value = ProfileUiState.Error(it.message ?: "Failed to update donor status") }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    fun resetState() { _uiState.value = ProfileUiState.Idle }

    private fun validateProfile(user: User): Boolean {
        return when {
            user.name.isBlank() -> {
                _uiState.value = ProfileUiState.Error("Name is required"); false
            }
            user.phone.isBlank() -> {
                _uiState.value = ProfileUiState.Error("Phone number is required"); false
            }
            user.bloodGroup.isBlank() -> {
                _uiState.value = ProfileUiState.Error("Blood group is required"); false
            }
            user.age < Constants.MIN_DONOR_AGE || user.age > Constants.MAX_DONOR_AGE -> {
                _uiState.value = ProfileUiState.Error("Age must be between ${Constants.MIN_DONOR_AGE} and ${Constants.MAX_DONOR_AGE}"); false
            }
            user.city.isBlank() -> {
                _uiState.value = ProfileUiState.Error("City is required"); false
            }
            else -> true
        }
    }
}
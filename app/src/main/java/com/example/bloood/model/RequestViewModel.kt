package com.example.bloood.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.example.bloood.data.BloodRequest
import com.example.bloood.Repo.BloodRequestRepository
import com.example.bloood.Repo.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class RequestViewModel @Inject constructor(
    private val requestRepo: BloodRequestRepository,
    private val userRepo: UserRepository,
    private val auth: FirebaseAuth
) : ViewModel() {

    // ── Feed ──────────────────────────────────────────────────────────────

    private val _allRequests = requestRepo.getActiveRequestsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Active filter — null means show all blood types
    private val _filterBloodType = MutableStateFlow<String?>(null)
    val filterBloodType: StateFlow<String?> = _filterBloodType.asStateFlow()

    /** Filtered + urgency-sorted list shown in the RecyclerView */
    val feedItems: StateFlow<List<BloodRequest>> = combine(
        _allRequests, _filterBloodType
    ) { requests, filter ->
        val filtered = if (filter == null) requests
        else requests.filter { it.bloodType == filter }
        // Critical first, then by date (Firestore already returns newest first)
        filtered.sortedWith(compareByDescending<BloodRequest> { it.isCritical }
            .thenByDescending { it.urgencyWeight })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ── Single request (detail screen) ────────────────────────────────────

    private val _detailRequest = MutableStateFlow<BloodRequest?>(null)
    val detailRequest: StateFlow<BloodRequest?> = _detailRequest.asStateFlow()

    fun loadRequestDetail(requestId: String) {
        viewModelScope.launch {
            requestRepo.getRequestFlow(requestId).collect {
                _detailRequest.value = it
            }
        }
    }

    // ── Post request UI state ─────────────────────────────────────────────

    sealed class PostUiState {
        object Idle : PostUiState()
        object Loading : PostUiState()
        data class Success(val requestId: String) : PostUiState()
        data class Error(val message: String) : PostUiState()
    }

    private val _postState = MutableStateFlow<PostUiState>(PostUiState.Idle)
    val postState: StateFlow<PostUiState> = _postState.asStateFlow()

    fun postRequest(
        bloodType: String,
        urgencyLevel: String,
        description: String,
        contactNumber: String,
        location: String,
        city: String,
        bagsRequired: Int
    ) {
        // Validation
        if (bloodType.isBlank()) {
            _postState.value = PostUiState.Error("Select a blood type"); return
        }
        if (contactNumber.isBlank() || contactNumber.length < 10) {
            _postState.value = PostUiState.Error("Enter a valid contact number"); return
        }
        if (city.isBlank()) {
            _postState.value = PostUiState.Error("Enter your city"); return
        }

        val uid = auth.currentUser?.uid ?: run {
            _postState.value = PostUiState.Error("You must be logged in to post a request")
            return
        }

        _postState.value = PostUiState.Loading

        viewModelScope.launch {
            // Fetch poster name from profile using firstOrNull to avoid hanging
            val userName = try {
                userRepo.getUserFlow(uid).firstOrNull()?.name ?: "Unknown User"
            } catch (e: Exception) { 
                Timber.e(e, "Error fetching user name")
                "" 
            }

            val request = BloodRequest(
                bloodType     = bloodType,
                urgencyLevel  = urgencyLevel,
                description   = description,
                contactNumber = contactNumber,
                location      = location,
                city          = city,
                bagsRequired  = bagsRequired,
                isCritical    = urgencyLevel == "critical",
                postedBy      = uid,
                postedByName  = userName,
                isActive      = true // Explicitly set to true
            )

            requestRepo.postRequest(request)
                .onSuccess { id -> _postState.value = PostUiState.Success(id) }
                .onFailure { _postState.value = PostUiState.Error(it.message ?: "Failed to post request") }
        }
    }

    fun closeRequest(requestId: String) {
        viewModelScope.launch {
            requestRepo.closeRequest(requestId)
                .onFailure { Timber.e(it, "closeRequest failed") }
        }
    }

    // ── Filters ───────────────────────────────────────────────────────────

    fun setBloodTypeFilter(bloodType: String?) {
        _filterBloodType.value = bloodType
    }

    fun resetPostState() { _postState.value = PostUiState.Idle }

    val isLoggedIn: Boolean get() = auth.currentUser != null
}
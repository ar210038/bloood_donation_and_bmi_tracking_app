package com.example.bloood.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bloood.data.BloodBank
import com.example.bloood.data.Donor
import com.example.bloood.Repo.SearchRepository
import com.example.bloood.Constants
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchRepository: SearchRepository
) : ViewModel() {

    // ── Donor search state ────────────────────────────────────────────────

    sealed class DonorSearchState {
        object Idle : DonorSearchState()
        object Loading : DonorSearchState()
        data class Results(val donors: List<Donor>) : DonorSearchState()
        object Empty : DonorSearchState()
        data class Error(val message: String) : DonorSearchState()
    }

    private val _donorState = MutableStateFlow<DonorSearchState>(DonorSearchState.Idle)
    val donorState: StateFlow<DonorSearchState> = _donorState.asStateFlow()

    // Track current search params for display
    private val _selectedBloodGroup = MutableStateFlow("")
    val selectedBloodGroup: StateFlow<String> = _selectedBloodGroup.asStateFlow()

    private val _selectedCity = MutableStateFlow("")
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    fun searchDonors(bloodGroup: String, city: String) {
        if (bloodGroup.isBlank()) {
            _donorState.value = DonorSearchState.Error("Please select a blood group")
            return
        }
        _selectedBloodGroup.value = bloodGroup
        _selectedCity.value = city
        _donorState.value = DonorSearchState.Loading

        viewModelScope.launch {
            searchRepository.searchDonors(bloodGroup, city).collect { donors ->
                _donorState.value = if (donors.isEmpty()) DonorSearchState.Empty
                else DonorSearchState.Results(donors)
            }
        }
    }

    fun resetDonorSearch() {
        _donorState.value = DonorSearchState.Idle
        _selectedBloodGroup.value = ""
        _selectedCity.value = ""
    }

    // ── Blood bank / map state ────────────────────────────────────────────

    sealed class BankState {
        object Loading : BankState()
        data class Ready(val banks: List<BloodBank>) : BankState()
        data class Error(val message: String) : BankState()
    }

    private val _bankState = MutableStateFlow<BankState>(BankState.Loading)
    val bankState: StateFlow<BankState> = _bankState.asStateFlow()

    private val _bankCityFilter = MutableStateFlow("")
    val bankCityFilter: StateFlow<String> = _bankCityFilter.asStateFlow()

    private var _allBanks: List<BloodBank> = emptyList()

    fun loadBloodBanks() {
        viewModelScope.launch {
            try {
                _allBanks = searchRepository.loadBloodBanks()
                _bankState.value = BankState.Ready(_allBanks)
            } catch (e: Exception) {
                _bankState.value = BankState.Error(e.message ?: "Failed to load blood banks")
            }
        }
    }

    fun filterBanksByCity(city: String) {
        _bankCityFilter.value = city
        val filtered = if (city.isBlank()) _allBanks
        else _allBanks.filter {
            it.city.equals(city.trim(), ignoreCase = true)
        }
        _bankState.value = BankState.Ready(filtered)
    }

    val bloodGroups: List<String> = Constants.BLOOD_GROUPS

    val bangladeshiCities = listOf(
        "Dhaka", "Chittagong", "Rajshahi", "Khulna", "Sylhet",
        "Mymensingh", "Barisal", "Rangpur", "Comilla", "Cox's Bazar",
        "Gazipur", "Narayanganj", "Jessore", "Bogura"
    )
}
package com.example.bloood.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bloood.data.BmiRecord
import com.example.bloood.data.HealthTip
import com.example.bloood.Repo.HealthRepository
import com.example.bloood.data.BmiCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HealthViewModel @Inject constructor(
    private val repository: HealthRepository
) : ViewModel() {

    // ── BMI UI state ──────────────────────────────────────────────────────

    sealed class BmiUiState {
        object Idle : BmiUiState()
        object Loading : BmiUiState()
        data class Success(val result: BmiCalculator.BmiResult) : BmiUiState()
        data class Error(val message: String) : BmiUiState()
    }

    private val _bmiState = MutableStateFlow<BmiUiState>(BmiUiState.Idle)
    val bmiState: StateFlow<BmiUiState> = _bmiState.asStateFlow()

    // ── BMI history (from Room, auto-updates) ─────────────────────────────

    val bmiHistory: StateFlow<List<BmiRecord>> = repository
        .getRecentBmiRecords()
        .stateIn(viewModelScope, SharingStarted.Companion.WhileSubscribed(5_000), emptyList())

    // ── Health tips ───────────────────────────────────────────────────────

    val allTips: StateFlow<List<HealthTip>> = repository
        .getAllHealthTips()
        .stateIn(viewModelScope, SharingStarted.Companion.WhileSubscribed(5_000), emptyList())

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    val filteredTips: StateFlow<List<HealthTip>> get() = allTips  // filtering done in fragment

    // ── Actions ───────────────────────────────────────────────────────────

    fun calculateBmi(heightCmStr: String, weightKgStr: String) {
        val heightCm = heightCmStr.toFloatOrNull()
        val weightKg = weightKgStr.toFloatOrNull()

        if (heightCm == null || heightCm <= 0) {
            _bmiState.value = BmiUiState.Error("Enter a valid height (cm)")
            return
        }
        if (weightKg == null || weightKg <= 0) {
            _bmiState.value = BmiUiState.Error("Enter a valid weight (kg)")
            return
        }
        if (heightCm < 50 || heightCm > 280) {
            _bmiState.value = BmiUiState.Error("Height must be between 50 and 280 cm")
            return
        }
        if (weightKg < 10 || weightKg > 500) {
            _bmiState.value = BmiUiState.Error("Weight must be between 10 and 500 kg")
            return
        }

        _bmiState.value = BmiUiState.Loading
        viewModelScope.launch {
            try {
                val result = BmiCalculator.calculate(heightCm, weightKg)
                repository.saveBmiRecord(heightCm, weightKg)
                _bmiState.value = BmiUiState.Success(result)
            } catch (e: Exception) {
                _bmiState.value = BmiUiState.Error("Calculation failed: ${e.message}")
            }
        }
    }

    fun resetBmiState() {
        _bmiState.value = BmiUiState.Idle
    }

    fun selectCategory(category: String?) {
        _selectedCategory.value = category
    }
}
package com.example.bloood.fragment

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.bloood.R
import com.example.bloood.data.BmiCalculator
import com.example.bloood.databinding.FragmentBmiCalculatorBinding
import com.example.bloood.model.HealthViewModel
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class BmiCalculatorFragment : Fragment() {

    private var _binding: FragmentBmiCalculatorBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HealthViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBmiCalculatorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupToolbar()
        setupClickListeners()
        setupBmiScale()
        observeState()
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupClickListeners() {
        binding.btnCalculate.setOnClickListener {
            val height = binding.etHeight.text.toString().trim()
            val weight = binding.etWeight.text.toString().trim()
            viewModel.calculateBmi(height, weight)
        }
        binding.btnReset.setOnClickListener {
            binding.etHeight.text?.clear()
            binding.etWeight.text?.clear()
            viewModel.resetBmiState()
        }
    }

    private fun setupBmiScale() {
        // Initialize the rows at the bottom
        binding.rowUnderweight.apply {
            tvScaleCategory.text = "Underweight"
            tvScaleRange.text = "< 18.5"
            viewDot.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), R.color.bmi_underweight)
            )
        }
        binding.rowNormal.apply {
            tvScaleCategory.text = "Normal"
            tvScaleRange.text = "18.5 – 24.9"
            viewDot.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), R.color.bmi_normal)
            )
        }
        binding.rowOverweight.apply {
            tvScaleCategory.text = "Overweight"
            tvScaleRange.text = "25.0 – 29.9"
            viewDot.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), R.color.bmi_overweight)
            )
        }
        binding.rowObese.apply {
            tvScaleCategory.text = "Obese"
            tvScaleRange.text = "≥ 30.0"
            viewDot.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), R.color.bmi_obese)
            )
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.bmiState.collect { state ->
                    when (state) {
                        is HealthViewModel.BmiUiState.Idle -> showIdle()
                        is HealthViewModel.BmiUiState.Loading -> showLoading()
                        is HealthViewModel.BmiUiState.Success -> showResult(state.result)
                        is HealthViewModel.BmiUiState.Error -> showError(state.message)
                    }
                }
            }
        }
    }

    private fun showIdle() {
        binding.resultCard.isVisible = false
        binding.progressIndicator.isVisible = false
    }

    private fun showLoading() {
        binding.progressIndicator.isVisible = true
        binding.resultCard.isVisible = false
    }

    private fun showResult(result: BmiCalculator.BmiResult) {
        binding.progressIndicator.isVisible = false
        binding.resultCard.isVisible = true

        binding.tvBmiValue.text = String.format("%.1f", result.bmi)
        binding.tvBmiCategory.text = result.category.label
        binding.tvBmiAdvice.text = result.advice

        // Colour the category chip based on result
        val colorRes = when (result.category) {
            BmiCalculator.Category.NORMAL                            -> R.color.bmi_normal
            BmiCalculator.Category.UNDERWEIGHT,
            BmiCalculator.Category.SEVERELY_UNDERWEIGHT             -> R.color.bmi_underweight
            BmiCalculator.Category.OVERWEIGHT                        -> R.color.bmi_overweight
            BmiCalculator.Category.OBESE_I,
            BmiCalculator.Category.OBESE_II,
            BmiCalculator.Category.OBESE_III                        -> R.color.bmi_obese
        }
        binding.tvBmiCategory.setTextColor(
            ContextCompat.getColor(requireContext(), colorRes)
        )

        // Show donation eligibility hint
        binding.tvDonationHint.isVisible = true
        binding.tvDonationHint.text = if (result.category.eligibleToDonate) {
            "✓ BMI is within donation-eligible range"
        } else {
            "✗ BMI is outside donation-eligible range"
        }

        // Show ideal weight range
        val (low, high) = BmiCalculator.idealWeightRange(
            binding.etHeight.text.toString().toFloatOrNull() ?: 0f
        )
        binding.tvIdealWeight.isVisible = low > 0
        binding.tvIdealWeight.text = "Ideal weight for your height: ${low}–${high} kg"
    }

    private fun showError(message: String) {
        binding.progressIndicator.isVisible = false
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
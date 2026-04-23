package com.example.bloood.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.example.bloood.R
import com.example.bloood.data.User
import com.example.bloood.databinding.FragmentOnboardingBinding
import com.example.bloood.Constants
import com.example.bloood.model.ProfileViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()

    @Inject
    lateinit var auth: FirebaseAuth

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupDropdowns()
        setupSaveButton()
        observeState()
    }

    private fun setupDropdowns() {
        // Blood group dropdown
        val bloodAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            Constants.BLOOD_GROUPS
        )
        binding.actvBloodGroup.setAdapter(bloodAdapter)

        // Gender dropdown
        val genders = listOf("Male", "Female", "Other")
        val genderAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            genders
        )
        binding.actvGender.setAdapter(genderAdapter)
    }

    private fun setupSaveButton() {
        binding.btnSaveProfile.setOnClickListener {
            val ageStr = binding.etAge.text.toString().trim()
            val heightStr = binding.etHeight.text.toString().trim()
            val weightStr = binding.etWeight.text.toString().trim()

            val user = User(
                uid        = auth.currentUser?.uid ?: "",
                name       = binding.etName.text.toString().trim(),
                phone      = binding.etPhone.text.toString().trim(),
                email      = auth.currentUser?.email ?: "",
                address    = binding.etAddress.text.toString().trim(),
                city       = binding.etCity.text.toString().trim(),
                bloodGroup = binding.actvBloodGroup.text.toString().trim(),
                gender     = binding.actvGender.text.toString().trim(),
                age        = ageStr.toIntOrNull() ?: 0,
                heightCm   = heightStr.toFloatOrNull() ?: 0f,
                weightKg   = weightStr.toFloatOrNull() ?: 0f,
                medicalNotes = binding.etMedicalNotes.text.toString().trim()
            )
            viewModel.createProfile(user)
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressBar.visibility =
                        if (state is ProfileViewModel.ProfileUiState.Loading) View.VISIBLE else View.GONE
                    binding.btnSaveProfile.isEnabled =
                        state !is ProfileViewModel.ProfileUiState.Loading

                    when (state) {
                        is ProfileViewModel.ProfileUiState.SaveSuccess ->
                            findNavController().navigate(R.id.action_onboarding_to_main)
                        is ProfileViewModel.ProfileUiState.Error ->
                            Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                        else -> Unit
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
package com.example.bloood.fragment

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.example.bloood.R
import com.example.bloood.data.User
import com.example.bloood.databinding.FragmentDashboardBinding
import com.example.bloood.model.ProfileViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@AndroidEntryPoint
class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileViewModel by viewModels()

    // Image picker launcher
    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.uploadProfilePicture(it) }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupClickListeners()
        observeProfile()
        observeUiState()
    }

    private fun setupClickListeners() {
        // Profile picture tap
        binding.ivProfilePic.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }
        binding.btnChangePic.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        // Donor toggle
        binding.switchDonor.setOnCheckedChangeListener { _, isChecked ->
            // Only fire if the value actually changed vs what's in the profile
            val currentStatus = viewModel.userProfile.value?.isActiveDonor ?: false
            if (isChecked != currentStatus) {
                viewModel.toggleDonorStatus(isChecked)
            }
        }

        // Update physical stats
        binding.btnUpdateStats.setOnClickListener {
            val height = binding.etHeight.text.toString().toFloatOrNull()
            val weight = binding.etWeight.text.toString().toFloatOrNull()
            if (height != null && weight != null) {
                viewModel.updatePhysicalStats(height, weight)
            } else {
                Snackbar.make(binding.root, "Enter valid height and weight", Snackbar.LENGTH_SHORT).show()
            }
        }

        // Log last donation date
        binding.btnLogDonation.setOnClickListener {
            showDatePicker()
        }
    }

    private fun observeProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.userProfile.collect { user ->
                    user?.let { bindProfile(it) }
                }
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressBar.isVisible =
                        state is ProfileViewModel.ProfileUiState.Loading

                    when (state) {
                        is ProfileViewModel.ProfileUiState.EligibilityWarning -> {
                            // Snap the toggle back — user is NOT eligible yet
                            binding.switchDonor.isChecked = false
                            showEligibilityDialog(state.daysLeft)
                            viewModel.resetState()
                        }
                        is ProfileViewModel.ProfileUiState.Error -> {
                            Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                            viewModel.resetState()
                        }
                        is ProfileViewModel.ProfileUiState.SaveSuccess -> {
                            Snackbar.make(binding.root, "Saved!", Snackbar.LENGTH_SHORT).show()
                            viewModel.resetState()
                        }
                        else -> Unit
                    }
                }
            }
        }
    }

    private fun bindProfile(user: User) {
        binding.tvUserName.text = user.name.ifBlank { "—" }
        binding.tvUserBloodGroup.text = user.bloodGroup.ifBlank { "—" }
        binding.tvUserCity.text = user.city.ifBlank { "—" }
        binding.tvUserPhone.text = user.phone.ifBlank { "—" }

        // Physical stats in input fields for editing
        if (user.heightCm > 0) binding.etHeight.setText(user.heightCm.toString())
        if (user.weightKg > 0) binding.etWeight.setText(user.weightKg.toString())

        // Last donation date
        val lastDonation = user.lastDonationDate
        binding.tvLastDonation.text = if (lastDonation != null) {
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            "Last donation: ${sdf.format(lastDonation)}"
        } else {
            "No donation recorded"
        }

        // Donor switch — set without triggering listener
        binding.switchDonor.setOnCheckedChangeListener(null)
        binding.switchDonor.isChecked = user.isActiveDonor
        binding.switchDonor.setOnCheckedChangeListener { _, isChecked ->
            val currentStatus = viewModel.userProfile.value?.isActiveDonor ?: false
            if (isChecked != currentStatus) viewModel.toggleDonorStatus(isChecked)
        }

        // Donor status label
        binding.tvDonorStatus.text = if (user.isActiveDonor)
            getString(R.string.donor_toggle_on)
        else
            getString(R.string.donor_toggle_off)

        // Eligibility chip
        val eligible = user.isEligibleByDonationGap()
        binding.chipEligibility.isVisible = lastDonation != null
        binding.chipEligibility.text = if (eligible) "Eligible to donate" else "Not yet eligible"

        // Profile picture
        if (user.profilePicUrl.isNotBlank()) {
            Glide.with(this)
                .load(user.profilePicUrl)
                .placeholder(R.drawable.ic_person_placeholder)
                .circleCrop()
                .into(binding.ivProfilePic)
        }
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                cal.set(year, month, day)
                viewModel.updateLastDonationDate(cal.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            // Cannot set future date as donation date
            datePicker.maxDate = System.currentTimeMillis()
        }.show()
    }

    private fun showEligibilityDialog(daysLeft: Long) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Not eligible yet")
            .setMessage(
                getString(R.string.donor_eligibility_warning, daysLeft)
            )
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
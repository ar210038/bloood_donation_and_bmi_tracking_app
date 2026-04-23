package com.example.bloood.fragment


import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayout
import com.example.bloood.R
import com.example.bloood.databinding.FragmentLoginBinding
import com.example.bloood.model.AuthViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AuthViewModel by viewModels()

    // Track which tab is active: 0 = Email, 1 = Phone
    private var activeTab = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupTabs()
        setupClickListeners()
        observeState()
    }

    private fun setupTabs() {
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                activeTab = tab.position
                binding.layoutEmailLogin.visibility =
                    if (activeTab == 0) View.VISIBLE else View.GONE
                binding.layoutPhoneLogin.visibility =
                    if (activeTab == 1) View.VISIBLE else View.GONE
                viewModel.resetState()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: TabLayout.Tab?) = Unit
        })
    }

    private fun setupClickListeners() {
        // Email login
        binding.btnEmailLogin.setOnClickListener {
            viewModel.loginWithEmail(
                binding.etEmail.text.toString().trim(),
                binding.etPassword.text.toString()
            )
        }

        // Phone OTP — first step
        binding.btnSendOtp.setOnClickListener {
            viewModel.sendOtp(
                binding.etPhone.text.toString().trim(),
                requireActivity()
            )
        }

        // OTP verify — second step
        binding.btnVerifyOtp.setOnClickListener {
            viewModel.verifyOtp(binding.etOtp.text.toString().trim())
        }

        // Navigate to register
        binding.tvCreateAccount.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_register)
        }

        // Guest mode
        binding.btnGuestMode.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_main)
        }

        // Forgot password
        binding.tvForgotPassword.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            if (email.isNotBlank()) viewModel.sendPasswordReset(email)
            else Snackbar.make(binding.root, "Enter your email first", Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressBar.visibility =
                        if (state is AuthViewModel.AuthUiState.Loading) View.VISIBLE else View.GONE
                    setInputsEnabled(state !is AuthViewModel.AuthUiState.Loading)

                    when (state) {
                        is AuthViewModel.AuthUiState.NewUser ->
                            findNavController().navigate(R.id.action_login_to_onboarding)
                        is AuthViewModel.AuthUiState.ExistingUser ->
                            findNavController().navigate(R.id.action_login_to_main)
                        is AuthViewModel.AuthUiState.OtpSent -> {
                            binding.layoutOtpInput.visibility = View.VISIBLE
                            binding.btnSendOtp.text = "Resend OTP"
                            Snackbar.make(binding.root, "OTP sent!", Snackbar.LENGTH_SHORT).show()
                        }
                        is AuthViewModel.AuthUiState.Success ->
                            Snackbar.make(binding.root, "Password reset email sent!", Snackbar.LENGTH_LONG).show()
                        is AuthViewModel.AuthUiState.Error ->
                            Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                        else -> Unit
                    }
                }
            }
        }
    }

    private fun setInputsEnabled(enabled: Boolean) {
        binding.btnEmailLogin.isEnabled = enabled
        binding.btnSendOtp.isEnabled = enabled
        binding.btnVerifyOtp.isEnabled = enabled
        binding.btnGuestMode.isEnabled = enabled
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
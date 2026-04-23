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
import com.google.firebase.auth.FirebaseAuth
import com.example.bloood.R
import com.example.bloood.Repo.AuthRepository
import com.example.bloood.databinding.FragmentSplashBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var authRepository: AuthRepository

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            // Brief splash delay for branding
            delay(1200)

            val user = authRepository.currentUser
            if (user == null) {
                // Not logged in → login screen
                findNavController().navigate(R.id.action_splash_to_login)
            } else {
                // Logged in — check if onboarding was completed
                val profileComplete = authRepository.isProfileComplete(user.uid)
                if (profileComplete) {
                    findNavController().navigate(R.id.action_splash_to_main)
                } else {
                    // Logged in but profile not complete → onboarding
                    findNavController().navigate(R.id.action_splash_to_onboarding)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
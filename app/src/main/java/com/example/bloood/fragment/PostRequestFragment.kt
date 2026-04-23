package com.example.bloood.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.example.bloood.databinding.FragmentPostRequestBinding
import com.example.bloood.Constants
import com.example.bloood.model.RequestViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PostRequestFragment : Fragment() {

    private var _binding: FragmentPostRequestBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RequestViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPostRequestBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupDropdowns()
        setupPostButton()
        observePostState()
    }

    private fun setupDropdowns() {
        // Blood type dropdown
        val bloodAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            Constants.BLOOD_GROUPS
        )
        binding.actvBloodType.setAdapter(bloodAdapter)

        // Urgency dropdown
        val urgencies = listOf("low", "medium", "high", "critical")
        val urgencyLabels = listOf("Low", "Medium", "Urgent", "Critical")
        val urgencyAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            urgencyLabels
        )
        binding.actvUrgency.setAdapter(urgencyAdapter)
        // Store raw values alongside labels
        binding.actvUrgency.setOnItemClickListener { _, _, position, _ ->
            binding.actvUrgency.tag = urgencies[position]
        }
    }

    private fun setupPostButton() {
        binding.btnPost.setOnClickListener {
            val urgencyRaw = (binding.actvUrgency.tag as? String) ?: "medium"
            viewModel.postRequest(
                bloodType     = binding.actvBloodType.text.toString().trim(),
                urgencyLevel  = urgencyRaw,
                description   = binding.etDescription.text.toString().trim(),
                contactNumber = binding.etContact.text.toString().trim(),
                location      = binding.etLocation.text.toString().trim(),
                city          = binding.etCity.text.toString().trim(),
                bagsRequired  = binding.etBags.text.toString().toIntOrNull() ?: 1
            )
        }
    }

    private fun observePostState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.postState.collect { state ->
                    binding.progressBar.isVisible =
                        state is RequestViewModel.PostUiState.Loading
                    binding.btnPost.isEnabled =
                        state !is RequestViewModel.PostUiState.Loading

                    when (state) {
                        is RequestViewModel.PostUiState.Success -> {
                            Snackbar.make(binding.root, "Request posted!", Snackbar.LENGTH_SHORT).show()
                            findNavController().popBackStack()
                        }
                        is RequestViewModel.PostUiState.Error ->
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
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
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.example.bloood.R
import com.example.bloood.adapter.DonorAdapter
import com.example.bloood.databinding.FragmentDonorSearchBinding
import com.example.bloood.model.SearchViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DonorSearchFragment : Fragment() {

    private var _binding: FragmentDonorSearchBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SearchViewModel by viewModels()
    private lateinit var adapter: DonorAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDonorSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupToolbar()
        setupRecyclerView()
        setupDropdowns()
        setupButtons()
        observeState()
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupRecyclerView() {
        adapter = DonorAdapter()
        binding.recyclerDonors.apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = this@DonorSearchFragment.adapter
        }
    }

    private fun setupDropdowns() {
        // Blood group dropdown
        val bloodAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            viewModel.bloodGroups
        )
        binding.actvBloodGroup.setAdapter(bloodAdapter)

        // City dropdown
        val cityAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            viewModel.bangladeshiCities
        )
        binding.actvCity.setAdapter(cityAdapter)
    }

    private fun setupButtons() {
        binding.btnSearch.setOnClickListener {
            val bloodGroup = binding.actvBloodGroup.text.toString().trim()
            val city = binding.actvCity.text.toString().trim()
            viewModel.searchDonors(bloodGroup, city)
        }

        binding.btnClear.setOnClickListener {
            binding.actvBloodGroup.text?.clear()
            binding.actvCity.text?.clear()
            viewModel.resetDonorSearch()
        }

        // Navigate to blood bank map
        binding.btnNearbyBanks.setOnClickListener {
            findNavController().navigate(R.id.action_search_to_nearbyBanks)
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.donorState.collect { state ->
                    // Progress
                    binding.progressBar.isVisible = state is SearchViewModel.DonorSearchState.Loading

                    // Results vs UI states
                    binding.recyclerDonors.isVisible = state is SearchViewModel.DonorSearchState.Results
                    binding.layoutEmptyState.isVisible = state is SearchViewModel.DonorSearchState.Empty
                    binding.layoutIdleState.isVisible = state is SearchViewModel.DonorSearchState.Idle

                    when (state) {
                        is SearchViewModel.DonorSearchState.Results -> {
                            adapter.submitList(state.donors)
                            binding.tvResultCount.text =
                                "${state.donors.size} donor(s) found"
                            binding.tvResultCount.isVisible = true
                        }
                        is SearchViewModel.DonorSearchState.Empty -> {
                            binding.tvResultCount.isVisible = false
                            binding.tvEmptyMessage.text =
                                "No active donors found for ${viewModel.selectedBloodGroup.value}" +
                                        if (viewModel.selectedCity.value.isNotBlank())
                                            " in ${viewModel.selectedCity.value}" else ""
                        }
                        is SearchViewModel.DonorSearchState.Error ->
                            Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                        is SearchViewModel.DonorSearchState.Idle -> {
                            adapter.submitList(emptyList())
                            binding.tvResultCount.isVisible = false
                        }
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
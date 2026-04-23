package com.example.bloood.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.example.bloood.R
import com.example.bloood.databinding.FragmentFeedBinding
import com.example.bloood.Constants
import com.example.bloood.adapter.RequestAdapter
import com.example.bloood.model.RequestViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class FeedFragment : Fragment() {

    private var _binding: FragmentFeedBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RequestViewModel by viewModels()
    private lateinit var adapter: RequestAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFeedBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupFilterChips()
        setupFab()
        setupGuestBanner()
        observeFeed()
    }

    private fun setupRecyclerView() {
        adapter = RequestAdapter { request ->
            val action = FeedFragmentDirections
                .actionFeedToRequestDetail(request.id)
            findNavController().navigate(action)
        }
        binding.recyclerFeed.apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = this@FeedFragment.adapter
        }
    }

    private fun setupFilterChips() {
        // "All" chip first
        addFilterChip("All", null, selected = true)
        Constants.BLOOD_GROUPS.forEach { bg -> addFilterChip(bg, bg) }
    }

    private fun addFilterChip(label: String, value: String?, selected: Boolean = false) {
        val chip = Chip(requireContext()).apply {
            text = label
            isCheckable = true
            isChecked = selected
            setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) viewModel.setBloodTypeFilter(value)
            }
        }
        binding.chipGroupFilter.addView(chip)
    }

    private fun setupFab() {
        // FAB to post a new request — hidden for guests
        binding.fabPostRequest.isVisible = viewModel.isLoggedIn
        binding.fabPostRequest.setOnClickListener {
            findNavController().navigate(R.id.action_feed_to_postRequest)
        }
    }

    private fun setupGuestBanner() {
        binding.bannerGuest.isVisible = !viewModel.isLoggedIn
        binding.btnGuestLogin.setOnClickListener {
            // Navigate back up to login
            findNavController().navigate(R.id.action_main_to_login)
        }
    }

    private fun observeFeed() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.feedItems.collect { requests ->
                    adapter.submitList(requests)

                    binding.progressBar.isVisible = false
                    binding.emptyState.isVisible = requests.isEmpty()
                    binding.recyclerFeed.isVisible = requests.isNotEmpty()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
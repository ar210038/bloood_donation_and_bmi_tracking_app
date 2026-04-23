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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bloood.Constants
import com.example.bloood.adapter.HealthTipAdapter
import com.example.bloood.databinding.FragmentHealthTipsBinding
import com.example.bloood.model.HealthViewModel
import com.google.android.material.chip.Chip
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HealthTipsFragment : Fragment() {

    private var _binding: FragmentHealthTipsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HealthViewModel by viewModels()
    private lateinit var adapter: HealthTipAdapter

    private val categories = listOf(
        null,  // "All"
        Constants.TIP_CAT_BEFORE,
        Constants.TIP_CAT_AFTER,
        Constants.TIP_CAT_ELIGIBILITY,
        Constants.TIP_CAT_GENERAL
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHealthTipsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupToolbar()
        setupRecyclerView()
        setupCategoryChips()
        observeTips()
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupRecyclerView() {
        adapter = HealthTipAdapter()
        binding.recyclerTips.apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = this@HealthTipsFragment.adapter
        }
    }

    private fun setupCategoryChips() {
        // Clear existing chips to avoid duplicates if onViewCreated is called again
        binding.chipGroupCategories.removeAllViews()

        val labels = listOf("All", "Before Donation", "After Donation", "Eligibility", "General")
        labels.forEachIndexed { index, label ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isChecked = index == 0
                setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) viewModel.selectCategory(categories[index])
                }
            }
            binding.chipGroupCategories.addView(chip)
        }
    }

    private fun observeTips() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.allTips.collect { tips ->
                        val category = viewModel.selectedCategory.value
                        val filtered = if (category == null) tips
                        else tips.filter { it.category == category }
                        adapter.submitList(filtered)
                        binding.tvEmptyState.visibility =
                            if (filtered.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
                launch {
                    viewModel.selectedCategory.collect { category ->
                        val tips = viewModel.allTips.value
                        val filtered = if (category == null) tips
                        else tips.filter { it.category == category }
                        adapter.submitList(filtered)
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
package com.example.bloood.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.bloood.R
import com.example.bloood.databinding.FragmentHealthHubBinding
import dagger.hilt.android.AndroidEntryPoint

/**
 * Health tab landing screen.
 * Shows two cards: BMI Calculator and Health Tips.
 * Both are accessible in guest mode — no auth required.
 */
@AndroidEntryPoint
class HealthHubFragment : Fragment() {

    private var _binding: FragmentHealthHubBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHealthHubBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.cardBmi.setOnClickListener {
            // Updated IDs to match the nav_graph.xml if they differ,
            // but keeping logic consistent with your setup.
            findNavController().navigate(R.id.bmiCalculatorFragment)
        }

        binding.cardTips.setOnClickListener {
            findNavController().navigate(R.id.healthTipsFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
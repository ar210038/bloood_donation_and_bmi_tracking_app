package com.example.bloood.fragment

import android.content.Intent
import android.net.Uri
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
import androidx.navigation.fragment.navArgs
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.example.bloood.R
import com.example.bloood.data.BloodRequest
import com.example.bloood.databinding.FragmentRequestDetailBinding
import com.example.bloood.model.RequestViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class RequestDetailFragment : Fragment() {

    private var _binding: FragmentRequestDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: RequestViewModel by viewModels()
    private val args: RequestDetailFragmentArgs by navArgs()

    @Inject
    lateinit var auth: FirebaseAuth

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRequestDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupToolbar()
        viewModel.loadRequestDetail(args.requestId)
        observeDetail()
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun observeDetail() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.detailRequest.collect { request ->
                    request?.let { bindRequest(it) }
                    binding.progressBar.isVisible = request == null
                    binding.contentGroup.isVisible = request != null
                }
            }
        }
    }

    private fun bindRequest(r: BloodRequest) {
        // Blood type
        binding.tvBloodGroupLarge.text = r.bloodType

        // Urgency
        binding.chipUrgency.text = r.urgencyLabel
        val color = when (r.urgencyLevel) {
            "critical" -> R.color.urgency_critical
            "high"     -> R.color.urgency_high
            "medium"   -> R.color.urgency_medium
            else       -> R.color.urgency_low
        }
        binding.chipUrgency.chipBackgroundColor =
            ContextCompat.getColorStateList(requireContext(), color)

        // Critical banner
        binding.bannerCritical.isVisible = r.isCritical

        // Info rows
        binding.tvBags.text = "${r.bagsRequired} bag(s) needed"
        binding.tvLocation.text = r.location.ifBlank { r.city }
        binding.tvDescription.text = r.description.ifBlank { "No additional details provided." }

        // Date
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        binding.tvPostedAt.text = r.postedAt?.let { "Posted: ${sdf.format(it)}" } ?: ""
        binding.tvPostedBy.text = "By: ${r.postedByName.ifBlank { "Anonymous" }}"

        // Call Now button visibility and action
        val isOwner = auth.currentUser?.uid == r.postedBy
        binding.btnCallNow.isVisible = !isOwner // Hide if you are the owner
        binding.btnCallNow.setOnClickListener {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:${r.contactNumber}")
            }
            startActivity(intent)
        }

        // Mark as fulfilled — only visible to the poster
        binding.btnMarkFulfilled.isVisible = isOwner
        binding.btnMarkFulfilled.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Mark as fulfilled?")
                .setMessage("This will remove the request from the feed.")
                .setPositiveButton("Yes") { _, _ ->
                    viewModel.closeRequest(r.id)
                    findNavController().popBackStack()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
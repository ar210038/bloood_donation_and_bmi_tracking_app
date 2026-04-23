package com.example.bloood.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.bloood.R
import com.example.bloood.data.BloodRequest
import com.example.bloood.databinding.ItemBloodRequestBinding
import java.text.SimpleDateFormat
import java.util.Locale

class RequestAdapter(
    private val onItemClick: (BloodRequest) -> Unit
) : ListAdapter<BloodRequest, RequestAdapter.RequestViewHolder>(DiffCallback) {

    inner class RequestViewHolder(
        private val binding: ItemBloodRequestBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(request: BloodRequest) {
            // Blood group badge
            binding.tvBloodGroup.text = request.bloodType

            // Location + bags
            binding.tvLocation.text = request.city.ifBlank { request.location }
            binding.tvBagsRequired.text = "${request.bagsRequired} bag(s) needed"

            // Urgency chip
            binding.chipUrgency.text = request.urgencyLabel
            val (chipBg, chipText) = urgencyColors(request.urgencyLevel)
            binding.chipUrgency.chipBackgroundColor =
                ContextCompat.getColorStateList(binding.root.context, chipBg)
            binding.chipUrgency.setTextColor(
                ContextCompat.getColor(binding.root.context, chipText)
            )

            // Critical banner
            binding.bannerCritical.isVisible = request.isCritical

            // Description preview
            binding.tvDescription.text = request.description.ifBlank { "No additional details." }

            // Date posted
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            binding.tvPostedAt.text = request.postedAt?.let { sdf.format(it) } ?: "Just now"

            // Posted by
            binding.tvPostedBy.text = "by ${request.postedByName.ifBlank { "Anonymous" }}"

            // Card click
            binding.root.setOnClickListener { onItemClick(request) }
        }

        private fun urgencyColors(level: String): Pair<Int, Int> = when (level) {
            "critical" -> Pair(R.color.urgency_critical, R.color.white)
            "high"     -> Pair(R.color.urgency_high,     R.color.white)
            "medium"   -> Pair(R.color.urgency_medium,   R.color.black)
            else       -> Pair(R.color.urgency_low,      R.color.white)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RequestViewHolder {
        val binding = ItemBloodRequestBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return RequestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RequestViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    private companion object DiffCallback : DiffUtil.ItemCallback<BloodRequest>() {
        override fun areItemsTheSame(old: BloodRequest, new: BloodRequest) = old.id == new.id
        override fun areContentsTheSame(old: BloodRequest, new: BloodRequest) = old == new
    }
}
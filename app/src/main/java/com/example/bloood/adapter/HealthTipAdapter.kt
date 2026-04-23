package com.example.bloood.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.bloood.data.HealthTip
import com.example.bloood.databinding.ItemHealthTipBinding

class HealthTipAdapter : ListAdapter<HealthTip, HealthTipAdapter.TipViewHolder>(DiffCallback) {

    inner class TipViewHolder(
        private val binding: ItemHealthTipBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(tip: HealthTip) {
            binding.tvTipTitle.text = tip.title
            binding.tvTipDescription.text = tip.description
            binding.tvTipCategory.text = tip.category

            // Expand/collapse on click
            binding.root.setOnClickListener {
                val isExpanded = binding.tvTipDescription.maxLines == Int.MAX_VALUE
                binding.tvTipDescription.maxLines = if (isExpanded) 2 else Int.MAX_VALUE
                binding.ivExpand.rotation = if (isExpanded) 0f else 180f
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TipViewHolder {
        val binding = ItemHealthTipBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return TipViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TipViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    private companion object DiffCallback : DiffUtil.ItemCallback<HealthTip>() {
        override fun areItemsTheSame(old: HealthTip, new: HealthTip) = old.id == new.id
        override fun areContentsTheSame(old: HealthTip, new: HealthTip) = old == new
    }
}
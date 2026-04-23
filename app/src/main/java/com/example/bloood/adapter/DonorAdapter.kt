package com.example.bloood.adapter


import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.bloood.data.Donor
import com.example.bloood.databinding.ItemDonorBinding

class DonorAdapter : ListAdapter<Donor, DonorAdapter.DonorViewHolder>(DiffCallback) {

    inner class DonorViewHolder(
        private val binding: ItemDonorBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(donor: Donor) {
            binding.tvDonorName.text = donor.name
            binding.tvDonorBloodGroup.text = donor.bloodGroup
            binding.tvDonorCity.text = donor.city
            binding.tvDonorPhone.text = donor.phone

            // Call button
            binding.btnCallDonor.setOnClickListener {
                val intent = Intent(Intent.ACTION_DIAL).apply {
                    data = Uri.parse("tel:${donor.phone}")
                }
                binding.root.context.startActivity(intent)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DonorViewHolder {
        val binding = ItemDonorBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DonorViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DonorViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    private companion object DiffCallback : DiffUtil.ItemCallback<Donor>() {
        override fun areItemsTheSame(old: Donor, new: Donor) = old.uid == new.uid
        override fun areContentsTheSame(old: Donor, new: Donor) = old == new
    }
}
package com.binus.marketplace.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.binus.marketplace.databinding.ItemImageSlideBinding
import com.binus.marketplace.ui.util.FormatUtils

class ImageSliderAdapter : RecyclerView.Adapter<ImageSliderAdapter.Holder>() {

    private var images: List<String> = emptyList()

    fun submitList(newImages: List<String>) {
        images = if (newImages.isEmpty()) listOf("") else newImages
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemImageSlideBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        FormatUtils.loadProductImage(holder.binding.ivSlide, images[position])
    }

    override fun getItemCount(): Int = images.size

    class Holder(val binding: ItemImageSlideBinding) : RecyclerView.ViewHolder(binding.root)
}

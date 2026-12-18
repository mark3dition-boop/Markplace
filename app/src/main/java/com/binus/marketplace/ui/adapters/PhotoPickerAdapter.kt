package com.binus.marketplace.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.binus.marketplace.databinding.ItemPhotoThumbBinding
import com.binus.marketplace.ui.util.FormatUtils

class PhotoPickerAdapter(
    private val onRemove: (Int) -> Unit,
) : RecyclerView.Adapter<PhotoPickerAdapter.Holder>() {

    private var items: List<String> = emptyList()

    fun submitList(newItems: List<String>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemPhotoThumbBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        FormatUtils.loadProductImage(holder.binding.ivThumb, items[position])
        holder.binding.btnRemove.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION) onRemove(pos)
        }
    }

    override fun getItemCount(): Int = items.size

    class Holder(val binding: ItemPhotoThumbBinding) : RecyclerView.ViewHolder(binding.root)
}

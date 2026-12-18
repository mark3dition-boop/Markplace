package com.binus.marketplace.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.binus.marketplace.data.ProductSummary
import com.binus.marketplace.databinding.ItemFeaturedCardBinding
import com.binus.marketplace.ui.util.AppleMotion
import com.binus.marketplace.ui.util.FormatUtils

class FeaturedCardAdapter(
    private val onClick: (ProductSummary) -> Unit,
) : RecyclerView.Adapter<FeaturedCardAdapter.Holder>() {

    private var items: List<ProductSummary> = emptyList()

    fun submitList(newItems: List<ProductSummary>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemFeaturedCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        AppleMotion.applyPressSpring(binding.root, pressedScale = 0.96f)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        holder.binding.apply {
            tvItemName.text = item.itemName
            tvPrice.text = "${FormatUtils.formatRupiah(item.price)} · @${item.sellerUsername}"
            FormatUtils.loadProductImage(ivThumb, item.thumbnail)
            root.setOnClickListener { onClick(item) }
        }
    }

    override fun getItemCount(): Int = items.size

    class Holder(val binding: ItemFeaturedCardBinding) : RecyclerView.ViewHolder(binding.root)
}

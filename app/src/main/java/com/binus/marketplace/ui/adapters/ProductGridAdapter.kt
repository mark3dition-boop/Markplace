package com.binus.marketplace.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.binus.marketplace.R
import com.binus.marketplace.data.ProductSummary
import com.binus.marketplace.databinding.ItemProductCardBinding
import com.binus.marketplace.ui.util.AppleMotion
import com.binus.marketplace.ui.util.FormatUtils

class ProductGridAdapter(
    private val onClick: (ProductSummary) -> Unit,
) : RecyclerView.Adapter<ProductGridAdapter.Holder>() {

    private var items: List<ProductSummary> = emptyList()

    fun submitList(newItems: List<ProductSummary>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemProductCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        AppleMotion.applyPressSpring(binding.root, pressedScale = 0.975f)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        holder.binding.apply {
            tvItemName.text = item.itemName
            tvPrice.text = FormatUtils.formatRupiah(item.price)
            tvSeller.text = "@${item.sellerUsername} · BINUS Campus"
            tvSoldBadge.visibility = if (item.isSold) View.VISIBLE else View.GONE
            if (item.isSold) {
                statusDot.visibility = View.GONE
                tvStatusLabel.text = "Sold"
                tvStatusLabel.setTextColor(ContextCompat.getColor(root.context, R.color.danger))
            } else {
                statusDot.visibility = View.VISIBLE
                tvStatusLabel.text = "Available"
                tvStatusLabel.setTextColor(ContextCompat.getColor(root.context, R.color.text_secondary))
            }
            FormatUtils.loadProductImage(ivThumb, item.thumbnail)
            root.setOnClickListener { onClick(item) }
        }
    }

    override fun getItemCount(): Int = items.size

    class Holder(val binding: ItemProductCardBinding) : RecyclerView.ViewHolder(binding.root)
}

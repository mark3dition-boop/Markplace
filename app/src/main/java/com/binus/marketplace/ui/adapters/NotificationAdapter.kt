package com.binus.marketplace.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.binus.marketplace.R
import com.binus.marketplace.data.NotificationItem
import com.binus.marketplace.databinding.ItemNotificationBinding
import com.binus.marketplace.ui.util.FormatUtils

class NotificationAdapter(
    private val onClick: (NotificationItem) -> Unit,
) : RecyclerView.Adapter<NotificationAdapter.Holder>() {

    private var items: List<NotificationItem> = emptyList()

    fun submitList(newItems: List<NotificationItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context
        holder.binding.apply {
            tvTitle.text = "${item.actorUsername} commented on ${item.productName}"
            tvMessage.text = item.message
            tvTime.text = FormatUtils.formatShortDate(item.createdAt)
            unreadDot.visibility = if (item.isRead) View.GONE else View.VISIBLE
            cardNotif.setCardBackgroundColor(
                ContextCompat.getColor(
                    context,
                    if (item.isRead) R.color.bg_card else R.color.soft_brand_tint,
                ),
            )
            FormatUtils.loadProductImage(ivProductThumb, item.productThumbnail)
            root.setOnClickListener { onClick(item) }
        }
    }

    override fun getItemCount(): Int = items.size

    class Holder(val binding: ItemNotificationBinding) : RecyclerView.ViewHolder(binding.root)
}

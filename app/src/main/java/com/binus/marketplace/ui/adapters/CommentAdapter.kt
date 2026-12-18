package com.binus.marketplace.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.binus.marketplace.data.CommentItem
import com.binus.marketplace.databinding.ItemCommentBinding
import com.binus.marketplace.ui.util.FormatUtils

class CommentAdapter : RecyclerView.Adapter<CommentAdapter.Holder>() {

    private var items: List<CommentItem> = emptyList()

    fun submitList(newItems: List<CommentItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemCommentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        holder.binding.apply {
            tvUsername.text = if (!item.fullName.isNullOrBlank()) {
                "${item.fullName} (@${item.username})"
            } else {
                "@${item.username}"
            }
            tvCommentAvatarFallback.text = (item.fullName ?: item.username).firstOrNull()?.uppercase() ?: "U"
            FormatUtils.loadAvatar(ivCommentAvatar, item.profileImage, tvCommentAvatarFallback)
            tvTime.text = FormatUtils.formatShortDate(item.createdAt)
            tvContent.text = item.content
        }
    }

    override fun getItemCount(): Int = items.size

    class Holder(val binding: ItemCommentBinding) : RecyclerView.ViewHolder(binding.root)
}

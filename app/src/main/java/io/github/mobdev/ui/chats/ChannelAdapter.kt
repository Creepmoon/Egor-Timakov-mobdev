package io.github.mobdev.ui.chats

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import io.github.mobdev.R
import io.github.mobdev.databinding.ItemChannelBinding

class ChannelAdapter(
    private val onChannelClick: (String) -> Unit,
) : ListAdapter<String, ChannelAdapter.ChannelViewHolder>(ChannelDiffCallback()) {

    private var selectedChannel: String? = null

    fun setSelectedChannel(channel: String?) {
        val old = selectedChannel
        selectedChannel = channel
        currentList.forEachIndexed { index, item ->
            if (item == old || item == channel) {
                notifyItemChanged(index)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChannelViewHolder {
        val binding = ItemChannelBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ChannelViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChannelViewHolder, position: Int) {
        holder.bind(getItem(position), getItem(position) == selectedChannel)
    }

    inner class ChannelViewHolder(
        private val binding: ItemChannelBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(channel: String, isSelected: Boolean) {
            binding.channelName.text = channel
            val backgroundColor = if (isSelected) {
                ContextCompat.getColor(binding.root.context, R.color.selected_chat_background)
            } else {
                0
            }
            binding.root.setBackgroundColor(backgroundColor)
            binding.root.setOnClickListener { onChannelClick(channel) }
        }
    }

    private class ChannelDiffCallback : DiffUtil.ItemCallback<String>() {
        override fun areItemsTheSame(oldItem: String, newItem: String): Boolean = oldItem == newItem

        override fun areContentsTheSame(oldItem: String, newItem: String): Boolean = oldItem == newItem
    }
}

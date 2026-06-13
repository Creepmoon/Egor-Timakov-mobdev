package io.github.mobdev.ui.messages

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import io.github.mobdev.R
import io.github.mobdev.data.local.PendingMessageStorage
import io.github.mobdev.databinding.ItemMessageBinding
import io.github.mobdev.data.model.Message
import io.github.mobdev.network.NetworkClient

class MessageAdapter(
    private val onImageClick: (String) -> Unit,
) : ListAdapter<Message, MessageAdapter.MessageViewHolder>(MessageDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val binding = ItemMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MessageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class MessageViewHolder(
        private val binding: ItemMessageBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(message: Message) {
            binding.senderName.text = message.from
            val text = message.data.Text?.text
            val imageLink = message.data.Image?.link
            val isPending = message.id.startsWith(PendingMessageStorage.PENDING_ID_PREFIX)
            if (!text.isNullOrBlank()) {
                binding.messageText.visibility = View.VISIBLE
                binding.messageText.text = if (isPending) {
                    text + binding.root.context.getString(R.string.pending_message_suffix)
                } else {
                    text
                }
            } else {
                binding.messageText.visibility = View.GONE
            }
            if (!imageLink.isNullOrBlank()) {
                binding.messageImage.visibility = View.VISIBLE
                binding.messageImage.load(NetworkClient.thumbUrl(imageLink))
                binding.messageImage.setOnClickListener { onImageClick(imageLink) }
            } else {
                binding.messageImage.visibility = View.GONE
                binding.messageImage.setOnClickListener(null)
            }
        }
    }

    private class MessageDiffCallback : DiffUtil.ItemCallback<Message>() {
        override fun areItemsTheSame(oldItem: Message, newItem: Message): Boolean = oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Message, newItem: Message): Boolean = oldItem == newItem
    }
}

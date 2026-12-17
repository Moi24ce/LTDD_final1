package com.example.cuoiki2.chatbot.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.cuoiki2.R
import com.example.cuoiki2.chatbot.model.ChatMessage
import com.example.cuoiki2.chatbot.model.ChatRole
import com.example.cuoiki2.databinding.ItemChatAiBinding
import com.example.cuoiki2.databinding.ItemChatUserBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatMessageAdapter : ListAdapter<ChatMessage, RecyclerView.ViewHolder>(DIFF) {

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position).role) {
            ChatRole.USER -> VIEW_TYPE_USER
            ChatRole.AI -> VIEW_TYPE_AI
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_USER -> UserViewHolder(ItemChatUserBinding.inflate(inflater, parent, false))
            else -> AiViewHolder(ItemChatAiBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = getItem(position)
        when (holder) {
            is UserViewHolder -> holder.bind(item)
            is AiViewHolder -> holder.bind(item)
        }
    }

    class UserViewHolder(private val binding: ItemChatUserBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ChatMessage) {
            binding.tvMessage.text = item.text
            binding.tvTime.text = formatTime(item.timestamp)
        }
    }

    class AiViewHolder(private val binding: ItemChatAiBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ChatMessage) {
            val ctx = binding.root.context
            binding.tvMessage.text = item.text
            binding.progressTyping.visibility = if (item.isStreaming) View.VISIBLE else View.GONE
            binding.tvTime.text = if (item.isStreaming) "Đang trả lời..." else formatTime(item.timestamp)

            if (item.isError) {
                binding.bubbleAi.setBackgroundResource(R.drawable.bg_chat_bubble_error)
                binding.tvMessage.setTextColor(ContextCompat.getColor(ctx, R.color.error_red))
                binding.tvSenderLabel.setTextColor(ContextCompat.getColor(ctx, R.color.error_red))
            } else {
                binding.bubbleAi.setBackgroundResource(R.drawable.bg_chat_bubble_ai)
                binding.tvMessage.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                binding.tvSenderLabel.setTextColor(ContextCompat.getColor(ctx, R.color.colorPrimary))
            }
        }
    }

    companion object {
        private const val VIEW_TYPE_USER = 1
        private const val VIEW_TYPE_AI = 2

        private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        private fun formatTime(timestamp: Long): String = timeFormat.format(Date(timestamp))

        val DIFF = object : DiffUtil.ItemCallback<ChatMessage>() {
            override fun areItemsTheSame(oldItem: ChatMessage, newItem: ChatMessage) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: ChatMessage, newItem: ChatMessage) =
                oldItem == newItem
        }
    }
}

package io.github.mobdev.chats

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import io.github.mobdev.R
import io.github.mobdev.databinding.ItemChannelBinding

/** список имён каналов; выделение — выбранный в ландшафте или текущий чат */
class ChannelsAdapter(
    private val onChannelClick: (String) -> Unit,
) : RecyclerView.Adapter<ChannelsAdapter.ChannelViewHolder>() {

    private val channels = mutableListOf<String>()
    private var selectedChannel: String? = null

    // обновляет список каналов и подсветку выбранного
    fun submitList(list: List<String>, selected: String?) {
        channels.clear()
        channels.addAll(list)
        selectedChannel = selected
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChannelViewHolder {
        val binding = ItemChannelBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ChannelViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChannelViewHolder, position: Int) {
        holder.bind(channels[position], channels[position] == selectedChannel)
    }

    override fun getItemCount(): Int = channels.size

    inner class ChannelViewHolder(
        private val binding: ItemChannelBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        // одна строка — имя канала
        fun bind(name: String, selected: Boolean) {
            binding.channelName.text = name
            val bg = if (selected) {
                ContextCompat.getColor(binding.root.context, R.color.channel_selected)
            } else {
                ContextCompat.getColor(binding.root.context, android.R.color.transparent)
            }
            binding.root.setBackgroundColor(bg)
            binding.root.setOnClickListener { onChannelClick(name) }
        }
    }
}

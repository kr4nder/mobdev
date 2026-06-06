package io.github.mobdev.messages

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import io.github.mobdev.ImageLoaderFactory
import io.github.mobdev.R
import io.github.mobdev.data.Message
import io.github.mobdev.data.local.isPending
import io.github.mobdev.data.imageLink
import io.github.mobdev.data.textContent
import io.github.mobdev.databinding.ItemMessageImageBinding
import io.github.mobdev.databinding.ItemMessageTextBinding

/** ячейки ленты: текст или превью картинки (/thumb/), по клику — полный экран */
class MessagesAdapter(
    private val username: String,
    private val onImageClick: (String) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val messages = mutableListOf<Message>()

    // подставляет новый список сообщений в RecyclerView
    fun submitList(list: List<Message>) {
        messages.clear()
        messages.addAll(list)
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int =
        if (messages[position].imageLink() != null) VIEW_IMAGE else VIEW_TEXT

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        when (viewType) {
            VIEW_IMAGE -> {
                val binding = ItemMessageImageBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false,
                )
                ImageViewHolder(binding)
            }
            else -> {
                val binding = ItemMessageTextBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false,
                )
                TextViewHolder(binding)
            }
        }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = messages[position]
        val outgoing = message.from == username
        when (holder) {
            is TextViewHolder -> holder.bind(message, outgoing)
            is ImageViewHolder -> holder.bind(message, outgoing, onImageClick)
        }
    }

    override fun getItemCount(): Int = messages.size

    inner class TextViewHolder(
        private val binding: ItemMessageTextBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        // одна ячейка с текстом, свои — справа
        fun bind(message: Message, outgoing: Boolean) {
            binding.textAuthor.text = if (message.isPending()) {
                "${message.from} · …"
            } else {
                message.from
            }
            binding.textBody.text = message.textContent().orEmpty()
            styleBubble(binding.root, binding.textBody, outgoing)
            (binding.root as LinearLayout).gravity = if (outgoing) Gravity.END else Gravity.START
        }
    }

    inner class ImageViewHolder(
        private val binding: ItemMessageImageBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        // превью /thumb/, по клику — полный экран
        fun bind(message: Message, outgoing: Boolean, onClick: (String) -> Unit) {
            binding.textAuthor.text = message.from
            val link = message.imageLink().orEmpty()
            ImageLoaderFactory.loadInto(binding.imageThumb, ImageLoaderFactory.thumbUrl(link))
            binding.imageThumb.setOnClickListener { onClick(link) }
            (binding.root as LinearLayout).gravity = if (outgoing) Gravity.END else Gravity.START
        }
    }

    // разный фон для своих и чужих сообщений
    private fun styleBubble(root: ViewGroup, body: android.widget.TextView, outgoing: Boolean) {
        val color = ContextCompat.getColor(
            root.context,
            if (outgoing) R.color.message_outgoing else R.color.message_incoming,
        )
        body.setBackgroundColor(color)
    }

    companion object {
        private const val VIEW_TEXT = 0
        private const val VIEW_IMAGE = 1
    }
}

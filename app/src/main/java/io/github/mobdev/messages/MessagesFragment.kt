package io.github.mobdev.messages

import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import io.github.mobdev.MainActivity
import io.github.mobdev.R
import io.github.mobdev.databinding.FragmentMessagesBinding
import io.github.mobdev.session.SessionViewModel
import kotlinx.coroutines.launch

/**
 * лента сообщений канала + поле ввода.
 * аргумент "channel" — полное имя, например 1@channel или cats@channel.
 */
class MessagesFragment : Fragment() {

    private var _binding: FragmentMessagesBinding? = null
    private val binding get() = _binding!!

    private val sessionViewModel: SessionViewModel by activityViewModels()
    private val messagesViewModel: MessagesViewModel by activityViewModels()

    private lateinit var adapter: MessagesAdapter

    private val channel: String
        get() = requireArguments().getString(ARG_CHANNEL).orEmpty()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentMessagesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val username = sessionViewModel.state.value.username.orEmpty()
        adapter = MessagesAdapter(username) { path ->
            sessionViewModel.openImage(path)
        }

        val layoutManager = LinearLayoutManager(requireContext()).apply { stackFromEnd = true }
        binding.recyclerMessages.layoutManager = layoutManager
        binding.recyclerMessages.adapter = adapter

        binding.buttonBackToChats.isVisible =
            resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE

        binding.buttonBackToChats.setOnClickListener {
            (activity as? MainActivity)?.navigateToChatsPortrait()
        }

        binding.buttonSend.setOnClickListener {
            val text = binding.inputMessage.text?.toString().orEmpty()
            if (text.isBlank()) return@setOnClickListener
            messagesViewModel.sendMessage(channel, username, text)
        }

        binding.recyclerMessages.addOnScrollListener(
            object : androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: androidx.recyclerview.widget.RecyclerView, dx: Int, dy: Int) {
                    if (!recyclerView.canScrollVertically(-1) && dy < 0) {
                        messagesViewModel.loadOlder(channel)
                    }
                }
            },
        )

        messagesViewModel.bindChannel(channel)

        var lastMessageCount = 0

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    messagesViewModel.state.collect { state ->
                        binding.progressTop.isVisible = state.isLoadingMore
                        binding.offlineBanner.isVisible = state.isOffline
                        adapter.submitList(state.messages)
                        if (
                            state.messages.isNotEmpty() &&
                            !state.isLoading &&
                            state.messages.size > lastMessageCount
                        ) {
                            binding.recyclerMessages.scrollToPosition(state.messages.lastIndex)
                        }
                        lastMessageCount = state.messages.size
                    }
                }
                launch {
                    messagesViewModel.sendEvents.collect { event ->
                        when (event) {
                            SendMessageEvent.Success -> binding.inputMessage.text?.clear()
                            SendMessageEvent.Queued -> {
                                binding.inputMessage.text?.clear()
                                Snackbar.make(
                                    binding.root,
                                    R.string.message_queued,
                                    Snackbar.LENGTH_SHORT,
                                ).show()
                            }
                            is SendMessageEvent.Failed -> Snackbar.make(
                                binding.root,
                                event.message.ifBlank { getString(R.string.error_generic) },
                                Snackbar.LENGTH_LONG,
                            ).show()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_CHANNEL = "channel"

        // создаёт фрагмент с аргументом channel (для ландшафта и navigation)
        fun newInstance(channel: String): MessagesFragment =
            MessagesFragment().apply {
                arguments = bundleOf(ARG_CHANNEL to channel)
            }
    }
}

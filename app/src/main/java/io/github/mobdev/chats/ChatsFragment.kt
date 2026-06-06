package io.github.mobdev.chats

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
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
import io.github.mobdev.data.ChannelUtils
import io.github.mobdev.databinding.FragmentChatsBinding
import io.github.mobdev.session.SessionViewModel
import kotlinx.coroutines.launch

/**
 * экран списка каналов: существующие с сервера + можно открыть новый по имени.
 * «создание» канала = открыть имя@channel и отправить туда первое сообщение.
 */
class ChatsFragment : Fragment() {

    private var _binding: FragmentChatsBinding? = null
    private val binding get() = _binding!!

    private val sessionViewModel: SessionViewModel by activityViewModels()
    private val chatsViewModel: ChatsViewModel by activityViewModels()

    private lateinit var adapter: ChannelsAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentChatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = ChannelsAdapter { channel ->
            openChannel(channel)
        }

        binding.recyclerChannels.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerChannels.adapter = adapter

        binding.buttonLogout.setOnClickListener {
            sessionViewModel.logout()
        }

        binding.buttonOpenChannel.setOnClickListener {
            openChannelFromInput()
        }

        binding.inputNewChannel.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                openChannelFromInput()
                true
            } else {
                false
            }
        }

        chatsViewModel.loadChannelsIfNeeded()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    chatsViewModel.state.collect { state ->
                        binding.progress.isVisible = state.isLoading
                        binding.offlineBanner.isVisible = state.isOffline
                        adapter.submitList(
                            state.channels,
                            sessionViewModel.state.value.selectedChannel,
                        )
                    }
                }
                launch {
                    sessionViewModel.state.collect { session ->
                        adapter.submitList(
                            chatsViewModel.state.value.channels,
                            session.selectedChannel,
                        )
                    }
                }
            }
        }
    }

    // имя из поля → _@channel → открыть чат
    private fun openChannelFromInput() {
        val channel = ChannelUtils.normalize(binding.inputNewChannel.text?.toString().orEmpty())
        if (channel.isEmpty()) {
            Snackbar.make(binding.root, R.string.error_empty_channel, Snackbar.LENGTH_SHORT).show()
            return
        }
        binding.inputNewChannel.text?.clear()
        chatsViewModel.addLocalChannel(channel)
        openChannel(channel)
    }

    // сохраняет выбор и просит MainActivity показать сообщения
    private fun openChannel(channel: String) {
        sessionViewModel.selectChannel(channel)
        (activity as? MainActivity)?.onChannelSelected(channel)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

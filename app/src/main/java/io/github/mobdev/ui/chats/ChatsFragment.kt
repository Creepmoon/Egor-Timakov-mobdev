package io.github.mobdev.ui.chats

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import io.github.mobdev.databinding.FragmentChatsBinding
import io.github.mobdev.ui.MainViewModel
import kotlinx.coroutines.launch

class ChatsFragment : Fragment() {

    private var _binding: FragmentChatsBinding? = null
    private val binding get() = _binding!!

    private val chatsViewModel: ChatsViewModel by activityViewModels()
    private val mainViewModel: MainViewModel by activityViewModels()

    private val adapter = ChannelAdapter { channel ->
        mainViewModel.openChannel(channel)
    }

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentChatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.channelsList.layoutManager = LinearLayoutManager(requireContext())
        binding.channelsList.adapter = adapter
        binding.logoutButton.setOnClickListener {
            mainViewModel.logout()
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    chatsViewModel.uiState.collect { state ->
                        binding.progress.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                        binding.offlineBanner.visibility = if (state.isOffline) View.VISIBLE else View.GONE
                        adapter.submitList(state.channels)
                    }
                }
                launch {
                    mainViewModel.uiState.collect { state ->
                        adapter.setSelectedChannel(state.selectedChannel)
                    }
                }
            }
        }
        chatsViewModel.loadChannels()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "ChatsFragment"

        fun newInstance(): ChatsFragment = ChatsFragment()
    }
}

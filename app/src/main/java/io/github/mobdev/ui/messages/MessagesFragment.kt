package io.github.mobdev.ui.messages

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import io.github.mobdev.databinding.FragmentMessagesBinding
import io.github.mobdev.ui.MainViewModel
import kotlinx.coroutines.launch

class MessagesFragment : Fragment() {

    private var _binding: FragmentMessagesBinding? = null
    private val binding get() = _binding!!

    private val messagesViewModel: MessagesViewModel by activityViewModels()
    private val mainViewModel: MainViewModel by activityViewModels()

    private val channel: String
        get() = requireArguments().getString(ARG_CHANNEL).orEmpty()

    private val adapter = MessageAdapter { link ->
        mainViewModel.openImage(channel, link)
    }

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentMessagesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val isTwoPane = resources.getBoolean(io.github.mobdev.R.bool.is_two_pane)
        binding.backToChatsButton.visibility = if (isTwoPane) View.GONE else View.VISIBLE
        binding.backToChatsButton.setOnClickListener {
            mainViewModel.goToChats()
        }
        val layoutManager = LinearLayoutManager(requireContext())
        binding.messagesList.layoutManager = layoutManager
        binding.messagesList.adapter = adapter
        binding.messagesList.addOnScrollListener(object : androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: androidx.recyclerview.widget.RecyclerView, dx: Int, dy: Int) {
                if (dy < 0 && layoutManager.findFirstVisibleItemPosition() == 0) {
                    messagesViewModel.loadOlder(channel)
                }
            }
        })
        binding.sendButton.setOnClickListener {
            val text = binding.messageInput.text?.toString().orEmpty()
            if (text.isNotBlank()) {
                messagesViewModel.sendMessage(channel, text)
                binding.messageInput.text?.clear()
            }
        }
        messagesViewModel.loadInitial(channel)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                messagesViewModel.uiState.collect { state ->
                    binding.progress.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.offlineBanner.visibility = if (state.isOffline) View.VISIBLE else View.GONE
                    adapter.submitList(state.messages) {
                        if (state.messages.isNotEmpty()) {
                            binding.messagesList.scrollToPosition(state.messages.lastIndex)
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
        const val TAG = "MessagesFragment"
        private const val ARG_CHANNEL = "channel"

        fun newInstance(channel: String): MessagesFragment =
            MessagesFragment().apply {
                arguments = bundleOf(ARG_CHANNEL to channel)
            }
    }
}

package io.github.mobdev.ui.image

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import coil.load
import io.github.mobdev.databinding.FragmentImageBinding
import io.github.mobdev.network.NetworkClient
import io.github.mobdev.ui.MainViewModel

class ImageFragment : Fragment() {

    private var _binding: FragmentImageBinding? = null
    private val binding get() = _binding!!

    private val mainViewModel: MainViewModel by activityViewModels()

    private val link: String
        get() = requireArguments().getString(ARG_LINK).orEmpty()

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentImageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.progress.visibility = View.VISIBLE
        binding.fullImage.load(NetworkClient.imageUrl(link)) {
            crossfade(true)
            listener(
                onSuccess = { _, _ ->
                    binding.progress.visibility = View.GONE
                },
                onError = { _, _ ->
                    binding.progress.visibility = View.GONE
                },
            )
        }
        binding.fullImage.setOnClickListener { mainViewModel.closeImage() }
        binding.closeButton.setOnClickListener { mainViewModel.closeImage() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "ImageFragment"
        private const val ARG_LINK = "link"
        private const val ARG_CHANNEL = "channel"

        fun newInstance(channel: String, link: String): ImageFragment =
            ImageFragment().apply {
                arguments = bundleOf(
                    ARG_CHANNEL to channel,
                    ARG_LINK to link,
                )
            }
    }
}

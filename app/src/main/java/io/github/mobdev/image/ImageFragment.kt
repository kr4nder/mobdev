package io.github.mobdev.image

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import io.github.mobdev.ImageLoaderFactory
import io.github.mobdev.databinding.FragmentImageBinding
import io.github.mobdev.session.SessionViewModel

/** полноэкранная картинка из /img/; закрытие через SessionViewModel и overlay в MainActivity */
class ImageFragment : Fragment() {

    private var _binding: FragmentImageBinding? = null
    private val binding get() = _binding!!

    private val sessionViewModel: SessionViewModel by activityViewModels()

    private val imagePath: String
        get() = requireArguments().getString(ARG_PATH).orEmpty()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentImageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ImageLoaderFactory.loadInto(binding.imageView, ImageLoaderFactory.fullUrl(imagePath))
        binding.buttonClose.setOnClickListener { close() }
        binding.imageView.setOnClickListener { close() }
    }

    // закрывает картинку через SessionViewModel (MainActivity уберёт overlay)
    private fun close() {
        sessionViewModel.closeImage()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_PATH = "imagePath"

        // path — относительный путь с сервера (без /img/)
        fun newInstance(path: String): ImageFragment =
            ImageFragment().apply {
                arguments = bundleOf(ARG_PATH to path)
            }
    }
}

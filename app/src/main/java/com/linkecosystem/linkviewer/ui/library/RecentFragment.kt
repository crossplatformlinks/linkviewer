package com.linkecosystem.linkviewer.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.linkecosystem.linkviewer.ads.Ads
import com.linkecosystem.linkviewer.data.model.LibraryView
import com.linkecosystem.linkviewer.databinding.FragmentRecentBinding
import com.linkecosystem.linkviewer.ui.reader.ReaderActivity
import kotlinx.coroutines.launch

/** Drawer destination showing recently opened files. */
class RecentFragment : Fragment() {

    private var _binding: FragmentRecentBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by viewModels { LibraryViewModel.Factory }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        Ads.attach(binding.adBannerContainer.adBanner)

        val adapter = PdfDocumentAdapter { doc ->
            viewModel.openDocument(doc.id)
            ReaderActivity.launch(requireContext(), doc.id)
        }
        adapter.setViewMode(LibraryView.LIST)
        binding.recentRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recentRecycler.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.recentFiles.collect { docs ->
                    adapter.submitList(docs)
                    binding.emptyRecent.isVisible = docs.isEmpty()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

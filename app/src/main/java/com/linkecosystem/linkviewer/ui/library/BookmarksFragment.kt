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
import com.linkecosystem.linkviewer.databinding.FragmentBookmarksBinding
import com.linkecosystem.linkviewer.ui.reader.ReaderActivity
import kotlinx.coroutines.launch

/** Drawer destination listing bookmarks aggregated across all files. */
class BookmarksFragment : Fragment() {

    private var _binding: FragmentBookmarksBinding? = null
    private val binding get() = _binding!!

    private val viewModel: BookmarksViewModel by viewModels { BookmarksViewModel.Factory }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookmarksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        Ads.attach(binding.adBannerContainer.adBanner)

        val adapter = BookmarkWithDocumentAdapter { item ->
            ReaderActivity.launch(
                requireContext(),
                item.document.id,
                item.bookmark.pageNumber
            )
        }
        binding.bookmarksRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.bookmarksRecycler.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.bookmarks.collect { list ->
                    adapter.submitList(list)
                    binding.emptyBookmarks.isVisible = list.isEmpty()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

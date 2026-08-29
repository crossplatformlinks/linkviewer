package com.linkecosystem.linkviewer.ui.reader

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.linkecosystem.linkviewer.data.model.Bookmark
import com.linkecosystem.linkviewer.databinding.BottomSheetBookmarksBinding

/** Bookmark list for the current file. */
class BookmarksBottomSheet : BottomSheetDialogFragment() {

    interface Listener {
        fun onBookmarkClick(bookmark: Bookmark)
    }

    private var _binding: BottomSheetBookmarksBinding? = null
    private val binding get() = _binding!!
    private var listener: Listener? = null
    private val adapter = BookmarkAdapter { listener?.onBookmarkClick(it) }

    fun setListener(listener: Listener) {
        this.listener = listener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetBookmarksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.bookmarksRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.bookmarksRecycler.adapter = adapter
    }

    fun submit(bookmarks: List<Bookmark>) {
        adapter.submitList(bookmarks)
        _binding?.emptyBookmarks?.isVisible = bookmarks.isEmpty()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "BookmarksBottomSheet"
    }
}

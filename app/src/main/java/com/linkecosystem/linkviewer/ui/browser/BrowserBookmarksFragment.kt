package com.linkecosystem.linkviewer.ui.browser

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.linkecosystem.linkviewer.databinding.ActivityBrowserHistoryBinding

class BrowserBookmarksFragment : Fragment() {

    private var _binding: ActivityBrowserHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var bookmarkDb: BrowserBookmarkDb
    private lateinit var adapter: BookmarkAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = ActivityBrowserHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bookmarkDb = BrowserBookmarkDb(requireContext())

        binding.headerTitle.text = "BOOKMARKS"

        adapter = BookmarkAdapter { entry ->
            (parentFragment as? BrowserDialogFragment)?.navigateToFromDestination(entry.url)
        }

        binding.historyRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.historyRecycler.adapter = adapter

        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.btnClear.setOnClickListener { confirmClear() }

        loadBookmarks()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun loadBookmarks() {
        val entries = bookmarkDb.getAll()
        adapter.submitList(entries)
        binding.emptyState.isVisible = entries.isEmpty()
        binding.historyRecycler.isVisible = entries.isNotEmpty()
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Clear Bookmarks")
            .setMessage("This will delete all your bookmarks. This action cannot be undone.")
            .setPositiveButton("Clear") { _, _ ->
                bookmarkDb.clearAll()
                loadBookmarks()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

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

class BrowserHistoryFragment : Fragment() {

    private var _binding: ActivityBrowserHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var historyDb: BrowserHistoryDb
    private lateinit var adapter: HistoryAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = ActivityBrowserHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        historyDb = BrowserHistoryDb(requireContext())

        adapter = HistoryAdapter { entry ->
            (parentFragment as? BrowserDialogFragment)?.navigateToFromDestination(entry.url)
        }

        binding.historyRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.historyRecycler.adapter = adapter

        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.btnClear.setOnClickListener { confirmClear() }

        loadHistory()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun loadHistory() {
        val entries = historyDb.getRecent(100)
        adapter.submitList(entries)
        binding.emptyState.isVisible = entries.isEmpty()
        binding.historyRecycler.isVisible = entries.isNotEmpty()
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Clear History")
            .setMessage("This will delete your browsing history. This action cannot be undone.")
            .setPositiveButton("Clear") { _, _ ->
                historyDb.clearAll()
                loadHistory()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

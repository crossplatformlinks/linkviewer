package com.linkecosystem.linkviewer.ui.browser

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.linkecosystem.linkviewer.databinding.ActivityBrowserHistoryBinding

class BrowserHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBrowserHistoryBinding
    private lateinit var historyDb: BrowserHistoryDb
    private lateinit var adapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBrowserHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        historyDb = BrowserHistoryDb(this)

        adapter = HistoryAdapter { entry ->
            // Navigate back to browser with selected URL
            val intent = Intent(this, BrowserActivity::class.java).apply {
                putExtra(BrowserActivity.EXTRA_URL, entry.url)
            }
            startActivity(intent)
            finish()
        }

        binding.historyRecycler.layoutManager = LinearLayoutManager(this)
        binding.historyRecycler.adapter = adapter

        binding.btnBack.setOnClickListener { finish() }
        binding.btnClear.setOnClickListener { confirmClear() }

        loadHistory()
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
    }

    private fun loadHistory() {
        val entries = historyDb.getRecent(100)
        adapter.submitList(entries)
        binding.emptyState.isVisible  = entries.isEmpty()
        binding.historyRecycler.isVisible = entries.isNotEmpty()
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Clear History")
            .setMessage("This will delete all your browsing history. This action cannot be undone.")
            .setPositiveButton("Clear") { _, _ ->
                historyDb.clearAll()
                loadHistory()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

package com.linkecosystem.linkviewer.ui.browser

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.linkecosystem.linkviewer.databinding.ActivityBrowserHistoryBinding
import com.linkecosystem.linkviewer.databinding.ItemHistoryEntryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BrowserBookmarksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBrowserHistoryBinding
    private lateinit var bookmarkDb: BrowserBookmarkDb
    private lateinit var adapter: BookmarkAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBrowserHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        bookmarkDb = BrowserBookmarkDb(this)

        // Re-use the history layout — update header label
        binding.headerTitle.text = "BOOKMARKS"

        adapter = BookmarkAdapter { entry ->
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

        loadBookmarks()
    }

    override fun onResume() {
        super.onResume()
        loadBookmarks()
    }

    private fun loadBookmarks() {
        val entries = bookmarkDb.getAll()
        adapter.submitList(entries)
        binding.emptyState.isVisible       = entries.isEmpty()
        binding.historyRecycler.isVisible  = entries.isNotEmpty()
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(this)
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

// ── BookmarkAdapter ────────────────────────────────────────────────────────────

class BookmarkAdapter(
    private val onClick: (BookmarkEntry) -> Unit
) : ListAdapter<BookmarkEntry, BookmarkAdapter.ViewHolder>(DIFF) {

    inner class ViewHolder(val binding: ItemHistoryEntryBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: BookmarkEntry) {
            binding.historyTitle.text = item.title.ifBlank { item.url }
            binding.historyUrl.text   = item.url
            binding.historyTime.text  = SimpleDateFormat("dd MMM", Locale.getDefault())
                .format(Date(item.savedAt))
            binding.root.setOnClickListener { onClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val b = ItemHistoryEntryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(b)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<BookmarkEntry>() {
            override fun areItemsTheSame(a: BookmarkEntry, b: BookmarkEntry) = a.id == b.id
            override fun areContentsTheSame(a: BookmarkEntry, b: BookmarkEntry) = a == b
        }
    }
}

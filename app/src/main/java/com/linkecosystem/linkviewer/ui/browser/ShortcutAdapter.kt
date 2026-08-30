package com.linkecosystem.linkviewer.ui.browser

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.linkecosystem.linkviewer.databinding.ItemBrowserShortcutBinding

data class BrowserShortcut(
    val id: Int,
    val label: String,
    val url: String,
    val emoji: String,
    val isAdd: Boolean = false
)

class ShortcutAdapter(
    private val onShortcutClick: (BrowserShortcut) -> Unit,
    private val onAddClick: () -> Unit
) : ListAdapter<BrowserShortcut, ShortcutAdapter.ViewHolder>(DIFF) {

    inner class ViewHolder(val binding: ItemBrowserShortcutBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: BrowserShortcut) {
            binding.shortcutEmoji.text  = item.emoji
            binding.shortcutLabel.text  = item.label

            if (item.isAdd) {
                binding.root.setOnClickListener { onAddClick() }
                binding.shortcutIcon.setBackgroundResource(com.linkecosystem.linkviewer.R.drawable.bg_shortcut_add)
            } else {
                binding.root.setOnClickListener { onShortcutClick(item) }
                binding.shortcutIcon.setBackgroundResource(com.linkecosystem.linkviewer.R.drawable.bg_elevated_md)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemBrowserShortcutBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<BrowserShortcut>() {
            override fun areItemsTheSame(oldItem: BrowserShortcut, newItem: BrowserShortcut) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: BrowserShortcut, newItem: BrowserShortcut) = oldItem == newItem
        }

        val DEFAULT_SHORTCUTS = listOf(
            BrowserShortcut(1, "Google",    "https://google.com",             "🔎"),
            BrowserShortcut(2, "YouTube",   "https://youtube.com",            "▶"),
            BrowserShortcut(3, "Gmail",     "https://mail.google.com",        "✉"),
            BrowserShortcut(4, "Wikipedia", "https://en.wikipedia.org",       "📖"),
            BrowserShortcut(5, "News",      "https://news.google.com",        "📰"),
            BrowserShortcut(6, "PubMed",    "https://pubmed.ncbi.nlm.nih.gov","🎓"),
            BrowserShortcut(7, "UpToDate",  "https://uptodate.com",           "💊"),
            BrowserShortcut(8, "Add",       "",                               "+", isAdd = true),
        )
    }
}

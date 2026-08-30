package com.linkecosystem.linkviewer.ui.browser

import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.recyclerview.widget.RecyclerView
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.databinding.ItemTabCardBinding
import java.util.UUID

// ── Data model ───────────────────────────────────────────────────────────────

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val webView: WebView,
    var title: String = "New Tab",
    var url: String = "",
    var isPrivate: Boolean = false,
    var thumbnail: Bitmap? = null
)

// ── RecyclerView Adapter ─────────────────────────────────────────────────────

class TabAdapter(
    private val tabs: List<BrowserTab>,
    private val currentIndex: Int,
    private val onTabSelected: (Int) -> Unit,
    private val onTabClosed: (Int) -> Unit
) : RecyclerView.Adapter<TabAdapter.VH>() {

    inner class VH(val binding: ItemTabCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemTabCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun getItemCount() = tabs.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val tab = tabs[position]
        val b   = holder.binding

        // Title — prefix with lock for private tabs
        b.tabTitle.text = if (tab.isPrivate) "🔒 ${tab.title}" else tab.title

        // Thumbnail
        if (tab.thumbnail != null) {
            b.tabThumbnail.setImageBitmap(tab.thumbnail)
            b.tabThumbnail.visibility = View.VISIBLE
            b.tabNoPreview.visibility = View.GONE
        } else {
            b.tabThumbnail.visibility = View.GONE
            b.tabNoPreview.visibility = View.VISIBLE
        }

        // Private tab card styling
        if (tab.isPrivate) {
            b.root.setBackgroundColor(
                holder.itemView.context.getColor(R.color.surface_elevated)
            )
        }

        // Highlight current tab with a border tint
        val strokeColor = if (position == currentIndex) {
            holder.itemView.context.getColor(R.color.accent)
        } else {
            android.graphics.Color.TRANSPARENT
        }
        b.root.foreground = if (position == currentIndex) {
            android.graphics.drawable.ColorDrawable(strokeColor).also { it.alpha = 50 }
        } else null

        b.btnCloseTab.setOnClickListener { onTabClosed(position) }
        b.root.setOnClickListener { onTabSelected(position) }
    }
}

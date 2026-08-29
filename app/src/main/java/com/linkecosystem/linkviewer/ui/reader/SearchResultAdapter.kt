package com.linkecosystem.linkviewer.ui.reader

import android.text.SpannableString
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.databinding.ItemSearchResultBinding
import com.linkecosystem.linkviewer.utils.PdfTextIndex

/** In-document search results list. */
class SearchResultAdapter(
    private val onItemClick: (PdfTextIndex.Match) -> Unit
) : ListAdapter<PdfTextIndex.Match, SearchResultAdapter.VH>(DIFF) {

    private var query: String = ""

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemSearchResultBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    fun setQuery(q: String) {
        query = q
    }

    inner class VH(private val binding: ItemSearchResultBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(match: PdfTextIndex.Match) {
            binding.resultPage.text = binding.root.context.getString(
                R.string.bookmark_page,
                match.page + 1
            )
            val base = SpannableString(match.snippet)
            val idx = match.snippet.indexOf(query, ignoreCase = true)
            if (idx >= 0) {
                base.setSpan(
                    BackgroundColorSpan(0xFF4D3300.toInt()),
                    idx,
                    (idx + query.length).coerceAtMost(base.length),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                base.setSpan(
                    ForegroundColorSpan(0xFFFF6600.toInt()),
                    idx,
                    (idx + query.length).coerceAtMost(base.length),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            binding.resultSnippet.text = base
            binding.root.setOnClickListener { onItemClick(match) }
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<PdfTextIndex.Match>() {
            override fun areItemsTheSame(oldItem: PdfTextIndex.Match, newItem: PdfTextIndex.Match) =
                oldItem.page == newItem.page

            override fun areContentsTheSame(oldItem: PdfTextIndex.Match, newItem: PdfTextIndex.Match) =
                oldItem == newItem
        }
    }
}

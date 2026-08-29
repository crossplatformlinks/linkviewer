package com.linkecosystem.linkviewer.ui.library

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.linkecosystem.linkviewer.data.model.BookmarkWithDocument
import com.linkecosystem.linkviewer.databinding.ItemBookmarkBinding
import com.linkecosystem.linkviewer.utils.Formatters

/** Aggregated bookmark list (drawer "Bookmarks" screen). */
class BookmarkWithDocumentAdapter(
    private val onItemClick: (BookmarkWithDocument) -> Unit
) : ListAdapter<BookmarkWithDocument, BookmarkWithDocumentAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemBookmarkBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(private val binding: ItemBookmarkBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: BookmarkWithDocument) {
            binding.itemPage.text = binding.root.context.getString(
                com.linkecosystem.linkviewer.R.string.bookmark_page,
                item.bookmark.pageNumber + 1
            )
            binding.itemLabel.text = item.bookmark.label ?: item.document.filename
            binding.itemFilename.text = item.document.filename
            binding.itemCreated.text = Formatters.relativeTimestamp(item.bookmark.createdAt)
            binding.root.setOnClickListener { onItemClick(item) }
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<BookmarkWithDocument>() {
            override fun areItemsTheSame(oldItem: BookmarkWithDocument, newItem: BookmarkWithDocument) =
                oldItem.bookmark.id == newItem.bookmark.id

            override fun areContentsTheSame(oldItem: BookmarkWithDocument, newItem: BookmarkWithDocument) =
                oldItem == newItem
        }
    }
}

package com.linkecosystem.linkviewer.ui.reader

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.data.model.Bookmark
import com.linkecosystem.linkviewer.databinding.ItemBookmarkBinding
import com.linkecosystem.linkviewer.utils.Formatters

/** Bookmarks of a single file (reader "Bookmarks" bottom sheet). */
class BookmarkAdapter(
    private val onItemClick: (Bookmark) -> Unit
) : ListAdapter<Bookmark, BookmarkAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemBookmarkBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(private val binding: ItemBookmarkBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(bookmark: Bookmark) {
            binding.itemPage.text = binding.root.context.getString(
                R.string.bookmark_page,
                bookmark.pageNumber + 1
            )
            binding.itemLabel.text = bookmark.label ?: binding.root.context.getString(
                R.string.bookmark_added
            )
            binding.itemFilename.visibility = android.view.View.GONE
            binding.itemCreated.text = Formatters.relativeTimestamp(bookmark.createdAt)
            binding.root.setOnClickListener { onItemClick(bookmark) }
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Bookmark>() {
            override fun areItemsTheSame(oldItem: Bookmark, newItem: Bookmark) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: Bookmark, newItem: Bookmark) =
                oldItem == newItem
        }
    }
}

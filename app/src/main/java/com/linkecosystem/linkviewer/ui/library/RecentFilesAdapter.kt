package com.linkecosystem.linkviewer.ui.library

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.linkecosystem.linkviewer.data.model.PdfDocument
import com.linkecosystem.linkviewer.databinding.ItemRecentBinding

/** Horizontal strip of recently opened PDFs, pinned above the library list. */
class RecentFilesAdapter(
    private val onItemClick: (PdfDocument) -> Unit
) : ListAdapter<PdfDocument, RecentFilesAdapter.RecentViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecentViewHolder {
        val binding = ItemRecentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RecentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class RecentViewHolder(private val binding: ItemRecentBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(doc: PdfDocument) {
            binding.itemThumbnail.setImageResource(com.linkecosystem.linkviewer.R.drawable.ic_document)
            binding.itemThumbnail.setColorFilter(binding.root.context.getColor(com.linkecosystem.linkviewer.R.color.accent))
            binding.itemPagesBadge.text = if (doc.pageCount > 0) "${doc.pageCount} pg" else "—"
            binding.itemFilename.text = doc.filename
            binding.root.setOnClickListener { onItemClick(doc) }
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<PdfDocument>() {
            override fun areItemsTheSame(oldItem: PdfDocument, newItem: PdfDocument) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: PdfDocument, newItem: PdfDocument) =
                oldItem == newItem
        }
    }
}

package com.linkecosystem.linkviewer.ui.reader

import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.databinding.ItemThumbnailBinding

/** Page grid for the reader's page-overview sheet. */
class ThumbnailGridAdapter(
    private val pageCount: Int,
    private val onPageClick: (Int) -> Unit
) : ListAdapter<Int, ThumbnailGridAdapter.VH>(DIFF) {

    private val pageBitmaps = HashMap<Int, Bitmap>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemThumbnailBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun getItemCount(): Int = pageCount

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(position)
    }

    fun putPageBitmap(page: Int, bitmap: Bitmap) {
        pageBitmaps[page] = bitmap
        notifyItemChanged(page)
    }

    inner class VH(private val binding: ItemThumbnailBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(page: Int) {
            binding.pageNumber.text = binding.root.context.getString(
                R.string.bookmark_page,
                page + 1
            )
            pageBitmaps[page]?.let {
                binding.thumbnail.setImageBitmap(it)
                binding.thumbnail.scaleType = ImageView.ScaleType.FIT_CENTER
                binding.thumbnail.alpha = 1f
            }
            binding.root.setOnClickListener { onPageClick(page) }
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Int>() {
            override fun areItemsTheSame(oldItem: Int, newItem: Int) = oldItem == newItem
            override fun areContentsTheSame(oldItem: Int, newItem: Int) = oldItem == newItem
        }
    }
}

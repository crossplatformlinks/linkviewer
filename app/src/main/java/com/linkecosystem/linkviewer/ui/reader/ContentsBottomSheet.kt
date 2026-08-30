package com.linkecosystem.linkviewer.ui.reader

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.databinding.BottomSheetBookmarksBinding
import com.linkecosystem.linkviewer.utils.PdfContentsExtractor

class ContentsBottomSheet : BottomSheetDialogFragment() {
    private var _binding: BottomSheetBookmarksBinding? = null
    private val binding get() = _binding!!

    private var outline: List<PdfContentsExtractor.OutlineEntry> = emptyList()
    private var currentPage: Int = 0
    private var listener: Listener? = null

    fun configure(outline: List<PdfContentsExtractor.OutlineEntry>, currentPage: Int) {
        this.outline = outline
        this.currentPage = currentPage
    }

    fun setListener(listener: Listener) {
        this.listener = listener
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = BottomSheetBookmarksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = ContentsAdapter(outline, currentPage) { entry ->
            listener?.onPageClick(entry.page)
            dismiss()
        }
        binding.bookmarksRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.bookmarksRecycler.adapter = adapter
        
        binding.emptyBookmarks.isVisible = outline.isEmpty()
        if (outline.isEmpty()) {
            binding.emptyBookmarks.text = "No contents found"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    interface Listener {
        fun onPageClick(page: Int)
    }

    class ContentsAdapter(
        private val items: List<PdfContentsExtractor.OutlineEntry>,
        private val currentPage: Int,
        private val onClick: (PdfContentsExtractor.OutlineEntry) -> Unit
    ) : RecyclerView.Adapter<ContentsAdapter.Holder>() {

        class Holder(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.outline_title)
            val page: TextView = view.findViewById(R.id.outline_page)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_outline_entry, parent, false)
            return Holder(view)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.title.text = item.title
            holder.page.text = (item.page + 1).toString()
            
            // Indentation
            holder.title.setPadding(item.level * 48, 0, 0, 0)
            
            // Highlight current page. A naive approach: highlight if the entry is exactly the page, 
            // or we could highlight the "active" section, but the prompt says "corresponding to the current page is visually highlighted"
            val isCurrent = item.page == currentPage
            val color = if (isCurrent) R.color.accent else R.color.text_primary
            holder.title.setTextColor(holder.itemView.context.getColor(color))
            holder.page.setTextColor(holder.itemView.context.getColor(color))

            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount() = items.size
    }

    companion object {
        const val TAG = "ContentsBottomSheet"
    }
}

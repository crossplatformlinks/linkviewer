import re

kt_file = "app/src/main/java/com/linkecosystem/linkviewer/ui/reader/ReaderActivity.kt"
with open(kt_file, "r") as f:
    content = f.read()

adapter_code = """
    private inner class DockedPanelAdapter(
        private val isBookmarks: Boolean,
        private var items: List<Any>, // Either PdfContentsExtractor.OutlineEntry or Bookmark
        private val onPageClick: (Int) -> Unit
    ) : androidx.recyclerview.widget.RecyclerView.Adapter<DockedPanelAdapter.Holder>() {

        private var filtered = items

        inner class Holder(view: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
            val divider: View = view.findViewById(R.id.row_divider)
            val title: android.widget.TextView = view.findViewById(R.id.row_title)
            val page: android.widget.TextView = view.findViewById(R.id.row_page)
            val container: View = view.findViewById(R.id.row_container)
            val icon: android.widget.ImageView = view.findViewById(R.id.row_icon)
        }

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): Holder {
            val view = layoutInflater.inflate(R.layout.item_docked_panel_row, parent, false)
            return Holder(view)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            holder.divider.isVisible = position > 0
            val item = filtered[position]
            var targetPage = 0
            
            if (isBookmarks) {
                val b = item as Bookmark
                holder.title.text = b.name
                targetPage = b.pageNumber
                holder.icon.setImageResource(R.drawable.ic_bookmark)
                holder.title.setPadding(0, 0, 0, 0)
            } else {
                val o = item as com.linkecosystem.linkviewer.utils.PdfContentsExtractor.OutlineEntry
                holder.title.text = o.title
                targetPage = o.page
                holder.icon.setImageResource(R.drawable.ic_list_view)
                holder.title.setPadding(o.level * 24, 0, 0, 0)
            }
            
            holder.page.text = (targetPage + 1).toString()
            
            val isCurrent = targetPage == currentPage
            if (isCurrent) {
                holder.container.setBackgroundColor(android.graphics.Color.parseColor("#22FF6600"))
            } else {
                holder.container.setBackgroundResource(0)
            }
            
            holder.itemView.setOnClickListener {
                onPageClick(targetPage)
            }
        }

        override fun getItemCount() = filtered.size

        fun filter(query: String) {
            filtered = if (query.isEmpty()) {
                items
            } else {
                items.filter {
                    val title = if (isBookmarks) (it as Bookmark).name else (it as com.linkecosystem.linkviewer.utils.PdfContentsExtractor.OutlineEntry).title
                    title.contains(query, ignoreCase = true)
                }
            }
            notifyDataSetChanged()
        }
    }
"""

if "class DockedPanelAdapter" not in content:
    content = content.replace("companion object {", adapter_code + "\n    companion object {")

# Replace showContentsSheet and showBookmarksSheet
def replace_func(func_name, new_impl):
    global content
    pattern = r"private fun " + func_name + r"\(\)\s*\{.*?\n    \}"
    content = re.sub(pattern, new_impl, content, flags=re.DOTALL)

show_contents_impl = """private fun showContentsSheet() {
        val outline = viewModel.getContents()
        showDockedPanel(false, outline)
    }"""
show_bookmarks_impl = """private fun showBookmarksSheet() {
        val bookmarks = viewModel.bookmarks.value ?: emptyList()
        showDockedPanel(true, bookmarks)
    }"""

replace_func("showContentsSheet", show_contents_impl)
replace_func("showBookmarksSheet", show_bookmarks_impl)

show_docked_panel_impl = """
    private var panelAdapter: DockedPanelAdapter? = null

    private fun showDockedPanel(isBookmarks: Boolean, items: List<Any>) {
        binding.dockedPanel.isVisible = true
        binding.searchBarDock.isVisible = false
        
        binding.panelTitle.text = if (isBookmarks) "BOOKMARKS" else "CONTENTS"
        binding.panelCount.text = items.size.toString()
        binding.panelFilter.hint = if (isBookmarks) "Filter bookmarks…" else "Filter contents…"
        binding.panelFilter.setText("")
        
        panelAdapter = DockedPanelAdapter(isBookmarks, items) { page ->
            binding.pdfView.jumpToPage(page, smoothScroll = true)
            binding.dockedPanel.isVisible = false
        }
        binding.panelList.layoutManager = LinearLayoutManager(this)
        binding.panelList.adapter = panelAdapter
        
        binding.btnPanelClose.setOnClickListener {
            binding.dockedPanel.isVisible = false
        }
        
        binding.panelFilter.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                panelAdapter?.filter(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }
"""

if "fun showDockedPanel" not in content:
    content = content.replace("private fun showContentsSheet()", show_docked_panel_impl + "\n    private fun showContentsSheet()")

with open(kt_file, "w") as f:
    f.write(content)

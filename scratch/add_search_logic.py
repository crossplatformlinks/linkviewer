import re

kt_file = "app/src/main/java/com/linkecosystem/linkviewer/ui/reader/ReaderActivity.kt"
with open(kt_file, "r") as f:
    content = f.read()

def replace_func(func_name, new_impl):
    global content
    pattern = r"private fun " + func_name + r"\(.*?\{.*?\n    \}"
    content = re.sub(pattern, new_impl, content, flags=re.DOTALL)

show_search_impl = """private fun showSearchDialog() {
        binding.searchBarDock.isVisible = true
        binding.dockedPanel.isVisible = false
        
        binding.searchInput.setText("")
        binding.searchCounter.text = "0/0"
        searchMatches = emptyList()
        searchIndex = -1
        
        binding.searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runSearch()
                true
            } else false
        }
        
        binding.btnSearchPrev.setOnClickListener { navigateMatch(-1) }
        binding.btnSearchNext.setOnClickListener { navigateMatch(1) }
        binding.btnSearchDone.setOnClickListener {
            binding.searchBarDock.isVisible = false
            searchMatches = emptyList()
            searchIndex = -1
        }
        
        binding.searchInput.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.showSoftInput(binding.searchInput, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
    }"""

run_search_impl = """private fun runSearch() {
        val query = binding.searchInput.text?.toString()?.trim().orEmpty()
        if (query.isEmpty()) return
        lifecycleScope.launch {
            val matches = withContext(Dispatchers.IO) {
                viewModel.search(query)
            }
            searchMatches = matches
            searchIndex = if (matches.isEmpty()) -1 else 0
            updateSearchStatus()
            if (matches.isNotEmpty()) {
                binding.pdfView.jumpToPage(matches[0].page, smoothScroll = true)
            }
        }
    }"""

update_search_status_impl = """private fun updateSearchStatus() {
        if (searchMatches.isEmpty()) {
            binding.searchCounter.text = "0/0"
        } else {
            binding.searchCounter.text = "${searchIndex + 1}/${searchMatches.size}"
        }
    }"""

refresh_status_impl = """private fun refreshSearchStatusIfOpen() {
        if (!binding.searchBarDock.isVisible || searchMatches.isEmpty()) return
        val idx = searchMatches.indexOfFirst { it.page == currentPage }
        if (idx >= 0) searchIndex = idx
        updateSearchStatus()
    }"""

# Do manual replacement because regex might be tricky with nested blocks
def manual_replace(content, old_func_start, new_impl):
    start = content.find(old_func_start)
    if start == -1: return content
    # Find matching brace
    brace_count = 0
    end = -1
    for i in range(start + len(old_func_start), len(content)):
        if content[i] == '{': brace_count += 1
        elif content[i] == '}':
            if brace_count == 0:
                end = i + 1
                break
            else:
                brace_count -= 1
    if end != -1:
        return content[:start] + new_impl + content[end:]
    return content

content = manual_replace(content, "private fun showSearchDialog() {", show_search_impl)
content = manual_replace(content, "private fun runSearch(dialogBinding: DialogSearchBinding, adapter: SearchResultAdapter) {", run_search_impl)
content = manual_replace(content, "private fun updateSearchStatus(dialogBinding: DialogSearchBinding) {", update_search_status_impl)
content = manual_replace(content, "private fun refreshSearchStatusIfOpen() {", refresh_status_impl)

with open(kt_file, "w") as f:
    f.write(content)

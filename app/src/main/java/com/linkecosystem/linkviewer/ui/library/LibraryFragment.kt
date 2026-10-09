package com.linkecosystem.linkviewer.ui.library

import android.Manifest
import android.app.Dialog
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.data.model.LibraryView
import com.linkecosystem.linkviewer.databinding.FragmentLibraryBinding
import com.linkecosystem.linkviewer.ui.reader.ReaderActivity
import com.linkecosystem.linkviewer.utils.AppLogger
import kotlinx.coroutines.launch

class LibraryFragment : Fragment() {

    private var _binding: FragmentLibraryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by viewModels {
        LibraryViewModel.factoryFor(requireActivity().application as com.linkecosystem.linkviewer.LinkViewerApp)
    }

    private lateinit var documentAdapter: PdfDocumentAdapter
    private lateinit var recentAdapter: RecentFilesAdapter

    private var isSearchOpen = false
    private var isShowingRecent = true
    
    // Selection state for Recent
    private var isSelecting = false
    private val selectedIds = mutableSetOf<Long>()
    private var lastSnapshot: List<Pair<Long, Long>>? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLibraryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupAdapters()
        setupQuickAccess()
        setupInteractions()
        observeState()
        maybeRequestPermission()
        
        // Initial state
        updateTabUI()
        
        viewModel.refresh()
    }

    private fun setupAdapters() {
        documentAdapter = PdfDocumentAdapter { doc ->
            viewModel.openDocument(doc.id)
            ReaderActivity.launch(requireContext(), doc.id)
        }
        
        recentAdapter = RecentFilesAdapter(
            onItemClick = { doc ->
                if (isSelecting) toggleSelection(doc.id)
                else { viewModel.openDocument(doc.id); ReaderActivity.launch(requireContext(), doc.id) }
            },
            onLongClick = { doc -> enterSelectionMode(doc.id) },
            onMenuClick = { doc -> showFileOptions(doc) }
        )
        
        // Default
        binding.libraryRecycler.adapter = recentAdapter
        binding.libraryRecycler.layoutManager = LinearLayoutManager(requireContext())
    }

    private fun setupQuickAccess() {
        val container = binding.quickStripContainer
        val inflater = LayoutInflater.from(requireContext())
        val items = listOf(
            Triple(R.drawable.ic_notes_line, "Notes", false),
            Triple(R.drawable.ic_timetable_line, "Time Table", false),
            Triple(R.drawable.ic_bell_line, "Events", false),
            Triple(R.drawable.ic_plus_line, "Add", true)
        )
        items.forEach { (iconRes, label, isAdd) ->
            val v = inflater.inflate(R.layout.item_quick_access, container, false)
            v.findViewById<android.widget.ImageView>(R.id.icon).setImageResource(iconRes)
            v.findViewById<TextView>(R.id.label).text = label
            if (isAdd) {
                v.setBackgroundResource(R.drawable.bg_quick_card_add)
                v.findViewById<android.widget.ImageView>(R.id.icon).apply {
                    setBackgroundResource(R.drawable.bg_quick_icon_add)
                    imageTintList = android.content.res.ColorStateList.valueOf(requireContext().getColor(R.color.text_dim))
                }
            }
            container.addView(v)
        }
    }

    private fun setupInteractions() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refresh()
            binding.swipeRefresh.isRefreshing = false
        }
        
        binding.tabRecent.setOnClickListener { 
            if (!isShowingRecent) {
                isShowingRecent = true
                updateTabUI()
            }
        }
        
        binding.tabAll.setOnClickListener {
            if (isShowingRecent) {
                isShowingRecent = false
                if (isSelecting) exitSelectionMode()
                updateTabUI()
            }
        }

        binding.viewToggle.setOnClickListener { viewModel.toggleViewMode() }
        binding.sortButton.setOnClickListener { showSortDialog() }

        binding.btnSearchToggle.setOnClickListener { toggleSearch() }
        binding.btnSearchClose.setOnClickListener {
            binding.searchEdit.text.clear()
            toggleSearch()
        }

        binding.searchEdit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                viewModel.setSearchQuery(s?.toString().orEmpty())
            }
        })
        binding.searchEdit.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) { binding.searchEdit.clearFocus(); true } else false
        }

        val openExplorer = View.OnClickListener {
            try {
                startActivity(android.content.Intent(requireContext(),
                    Class.forName("com.linkecosystem.linkviewer.ui.explorer.FileExplorerActivity")))
            } catch (e: Exception) { AppLogger.e("FileExplorerActivity not found") }
        }
        binding.openPickerButton.setOnClickListener(openExplorer)
        binding.fabBrowse.setOnClickListener(openExplorer)
        
        // Selection bindings
        binding.btnSelExit.setOnClickListener { exitSelectionMode() }
        binding.btnSelAll.setOnClickListener {
            val all = recentAdapter.currentList
            if (selectedIds.size == all.size) selectedIds.clear()
            else selectedIds.addAll(all.map { it.id })
            updateSelectionUI()
        }
        binding.btnRemoveSel.setOnClickListener { if (selectedIds.isNotEmpty()) confirmRemove(selectedIds.toSet()) }
        binding.btnRemoveAll.setOnClickListener {
            if (recentAdapter.currentList.isNotEmpty()) confirmRemove(recentAdapter.currentList.map { it.id }.toSet())
        }
    }
    
    private fun updateTabUI() {
        if (isShowingRecent) {
            binding.tabRecent.setTextColor(requireContext().getColor(R.color.accent))
            binding.tabAll.setTextColor(requireContext().getColor(R.color.text_dim))
            
            binding.viewToggle.isVisible = false
            binding.sortButton.isVisible = false
            
            binding.libraryRecycler.adapter = recentAdapter
            binding.libraryRecycler.layoutManager = LinearLayoutManager(requireContext())
            
            // Empty state for recent
            val empty = recentAdapter.currentList.isEmpty()
            binding.emptyState.isVisible = empty
            if (empty) {
                binding.emptyIcon.setImageResource(R.drawable.ic_history)
                binding.emptyTitle.text = "Nothing opened yet"
                binding.emptyDesc.text = "Files you open will appear here."
            }
            
            binding.fabBrowse.isVisible = !isSelecting
        } else {
            binding.tabRecent.setTextColor(requireContext().getColor(R.color.text_dim))
            binding.tabAll.setTextColor(requireContext().getColor(R.color.accent))
            
            binding.viewToggle.isVisible = true
            binding.sortButton.isVisible = true
            
            binding.libraryRecycler.adapter = documentAdapter
            val lm = if (viewModel.libraryView.value == LibraryView.GRID) GridLayoutManager(requireContext(), 3)
                     else LinearLayoutManager(requireContext())
            binding.libraryRecycler.layoutManager = lm
            
            // Empty state for all files
            val state = viewModel.uiState.value
            val empty = state.documents.isEmpty()
            binding.emptyState.isVisible = empty
            if (empty) {
                binding.emptyIcon.setImageResource(R.drawable.ic_folder_open)
                binding.emptyTitle.text = "No PDF files found"
                binding.emptyDesc.text = "Open a PDF to get started, or browse your files."
            }
            
            binding.fabBrowse.isVisible = true
        }
    }

    private fun toggleSearch() {
        isSearchOpen = !isSearchOpen
        binding.searchWrap.isVisible = isSearchOpen
        if (isSearchOpen) binding.searchEdit.requestFocus()
        else { binding.searchEdit.clearFocus(); binding.searchEdit.text.clear() }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // All Files Observer
                launch {
                    viewModel.uiState.collect { state ->
                        documentAdapter.submitList(state.documents)
                        if (!isShowingRecent) {
                            val empty = state.documents.isEmpty()
                            binding.emptyState.isVisible = empty
                        }
                    }
                }
                
                // Recent Files Observer
                launch {
                    viewModel.recentFiles.collect { docs ->
                        recentAdapter.submitList(docs)
                        if (isShowingRecent) {
                            binding.emptyState.isVisible = docs.isEmpty()
                        }
                        selectedIds.retainAll(docs.map { it.id }.toSet())
                        if (isSelecting && docs.isEmpty()) exitSelectionMode()
                        updateSelectionUI()
                    }
                }
                
                launch {
                    viewModel.libraryView.collect { mode ->
                        documentAdapter.setViewMode(mode)
                        if (!isShowingRecent) {
                            val lm = if (mode == LibraryView.GRID) GridLayoutManager(requireContext(), 3)
                                     else LinearLayoutManager(requireContext())
                            binding.libraryRecycler.layoutManager = lm
                        }
                        binding.viewToggle.setImageResource(
                            if (mode == LibraryView.GRID) R.drawable.ic_list_view else R.drawable.ic_grid_view)
                    }
                }
                
                launch {
                    viewModel.showThumbnails.collect { documentAdapter.setShowThumbnails(it) }
                }
            }
        }
    }

    // --- Selection Logic for Recent ---
    
    private fun enterSelectionMode(initialId: Long? = null) {
        if (!isShowingRecent) return
        isSelecting = true
        if (initialId != null) selectedIds.add(initialId)
        updateSelectionUI()
    }

    private fun exitSelectionMode() {
        isSelecting = false
        selectedIds.clear()
        updateSelectionUI()
    }

    private fun toggleSelection(id: Long) {
        if (selectedIds.contains(id)) selectedIds.remove(id) else selectedIds.add(id)
        updateSelectionUI()
    }

    private fun updateSelectionUI() {
        recentAdapter.isSelecting = isSelecting
        recentAdapter.selectedIds = selectedIds.toSet()

        binding.normalHeader.isVisible = !isSelecting
        binding.selbar.isVisible = isSelecting
        binding.actionbar.isVisible = isSelecting
        binding.quickAccessSection.isVisible = !isSelecting
        
        binding.fabBrowse.isVisible = if (isShowingRecent) !isSelecting else true

        binding.selCount.text = if (selectedIds.isNotEmpty()) "${selectedIds.size} selected" else "Select files"
        binding.btnRemoveSel.alpha = if (selectedIds.isEmpty()) 0.4f else 1f
        binding.btnRemoveSel.isEnabled = selectedIds.isNotEmpty()
        binding.btnRemoveSelLabel.text = if (selectedIds.isNotEmpty()) "Remove (${selectedIds.size})" else "Remove selected"
        binding.btnRemoveAll.alpha = if (recentAdapter.currentList.isEmpty()) 0.4f else 1f
        binding.btnRemoveAll.isEnabled = recentAdapter.currentList.isNotEmpty()
    }
    
    private fun showFileOptions(doc: com.linkecosystem.linkviewer.data.model.PdfDocument) {
        if (!isShowingRecent) return
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_recent_sheet)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.9).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        dialog.findViewById<TextView>(R.id.sheet_title).text = doc.filename
        dialog.findViewById<TextView>(R.id.sheet_sub).text = "${doc.pageCount} pg"
        dialog.findViewById<View>(R.id.action_select).setOnClickListener { dialog.dismiss(); enterSelectionMode(doc.id) }
        dialog.findViewById<View>(R.id.action_remove).setOnClickListener { dialog.dismiss(); confirmRemove(setOf(doc.id)) }
        dialog.show()
    }

    private fun confirmRemove(ids: Set<Long>) {
        if (ids.isEmpty()) return
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_confirm)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.9).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        val isAll = ids.size == recentAdapter.currentList.size
        dialog.findViewById<TextView>(R.id.dlg_title).text = when {
            ids.size == 1 -> "Remove from Recent?"
            isAll -> "Remove all from Recent?"
            else -> "Remove ${ids.size} files?"
        }
        dialog.findViewById<TextView>(R.id.dlg_body).text = when {
            ids.size == 1 -> "${recentAdapter.currentList.find { it.id == ids.first() }?.filename} will be removed from Recent. The file is not deleted."
            isAll -> "All ${ids.size} files will be removed from Recent. Files are not deleted."
            else -> "${ids.size} files will be removed from Recent. They are not deleted."
        }
        dialog.findViewById<View>(R.id.btn_cancel).setOnClickListener { dialog.dismiss() }
        dialog.findViewById<View>(R.id.btn_ok).setOnClickListener { dialog.dismiss(); performRemove(ids) }
        dialog.show()
    }

    private fun performRemove(ids: Set<Long>) {
        lastSnapshot = recentAdapter.currentList.filter { ids.contains(it.id) }.map { it.id to it.lastOpened }
        viewModel.removeRecentFiles(ids)
        if (isSelecting) exitSelectionMode()
        Snackbar.make(binding.root, "Removed ${ids.size} file${if (ids.size == 1) "" else "s"} from Recent", Snackbar.LENGTH_LONG)
            .setAction("Undo") { lastSnapshot?.let { viewModel.restoreRecentFiles(it) } }
            .setActionTextColor(requireContext().getColor(R.color.accent))
            .show()
    }

    private fun showSortDialog() {
        val options = arrayOf("Name", "Date modified", "Date added", "Size", "Last opened")
        val keys = SortKey.entries
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Sort by")
            .setSingleChoiceItems(options, keys.indexOf(viewModel.sortKey.value)) { dialog, which ->
                viewModel.setSortKey(keys[which])
                dialog.dismiss()
            }.show()
    }

    private fun maybeRequestPermission() {
        if (Build.VERSION.SDK_INT <= 32) {
            val granted = ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            if (!granted) findNavController().navigate(R.id.permissionRationaleFragment)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

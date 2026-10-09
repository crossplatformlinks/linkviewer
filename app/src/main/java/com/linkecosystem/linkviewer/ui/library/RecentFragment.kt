package com.linkecosystem.linkviewer.ui.library

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.databinding.FragmentRecentBinding
import com.linkecosystem.linkviewer.ui.reader.ReaderActivity
import kotlinx.coroutines.launch

class RecentFragment : Fragment() {

    private var _binding: FragmentRecentBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by viewModels {
        LibraryViewModel.factoryFor(requireActivity().application as com.linkecosystem.linkviewer.LinkViewerApp)
    }

    private lateinit var recentAdapter: RecentFilesAdapter
    private var isSelecting = false
    private val selectedIds = mutableSetOf<Long>()
    private var lastSnapshot: List<Pair<Long, Long>>? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRecentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recentAdapter = RecentFilesAdapter(
            onItemClick = { doc ->
                if (isSelecting) toggleSelection(doc.id)
                else { viewModel.openDocument(doc.id); ReaderActivity.launch(requireContext(), doc.id) }
            },
            onLongClick = { doc -> enterSelectionMode(doc.id) },
            onMenuClick = { doc -> showFileOptions(doc) }
        )
        binding.recentRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.recentRecycler.adapter = recentAdapter

        binding.btnRecentMore.setOnClickListener { showRecentOptions() }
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

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.rawRecentFiles.collect { docs ->
                    recentAdapter.submitList(docs)
                    binding.emptyRecent.isVisible = docs.isEmpty()
                    binding.recentRecycler.isVisible = docs.isNotEmpty()
                    selectedIds.retainAll(docs.map { it.id }.toSet())
                    if (isSelecting && docs.isEmpty()) exitSelectionMode()
                    updateSelectionUI()
                }
            }
        }
    }

    private fun enterSelectionMode(initialId: Long? = null) {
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

        binding.topbar.isVisible = !isSelecting
        binding.selbar.isVisible = isSelecting
        binding.actionbar.isVisible = isSelecting

        binding.selCount.text = if (selectedIds.isNotEmpty()) "${selectedIds.size} selected" else "Select files"
        binding.btnRemoveSel.alpha = if (selectedIds.isEmpty()) 0.4f else 1f
        binding.btnRemoveSel.isEnabled = selectedIds.isNotEmpty()
        binding.btnRemoveSelLabel.text = if (selectedIds.isNotEmpty()) "Remove (${selectedIds.size})" else "Remove selected"
        binding.btnRemoveAll.alpha = if (recentAdapter.currentList.isEmpty()) 0.4f else 1f
        binding.btnRemoveAll.isEnabled = recentAdapter.currentList.isNotEmpty()
    }

    private fun showFileOptions(doc: com.linkecosystem.linkviewer.data.model.PdfDocument) {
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

    private fun showRecentOptions() {
        val list = recentAdapter.currentList
        if (list.isEmpty()) return
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_recent_sheet)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.9).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        dialog.findViewById<TextView>(R.id.sheet_title).text = "Recent files"
        dialog.findViewById<TextView>(R.id.sheet_sub).text = "${list.size} files"
        dialog.findViewById<TextView>(R.id.action_select_text).text = "Select files"
        dialog.findViewById<View>(R.id.action_select).setOnClickListener { dialog.dismiss(); enterSelectionMode() }
        dialog.findViewById<TextView>(R.id.action_remove_text).text = "Remove all from Recent"
        dialog.findViewById<View>(R.id.action_remove).setOnClickListener { dialog.dismiss(); confirmRemove(list.map { it.id }.toSet()) }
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

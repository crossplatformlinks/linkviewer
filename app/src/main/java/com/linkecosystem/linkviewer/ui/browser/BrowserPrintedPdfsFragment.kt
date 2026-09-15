package com.linkecosystem.linkviewer.ui.browser

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.linkecosystem.linkviewer.databinding.ActivityBrowserHistoryBinding
import com.linkecosystem.linkviewer.databinding.ItemDownloadEntryBinding
import com.linkecosystem.linkviewer.ui.reader.ReaderActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BrowserPrintedPdfsFragment : Fragment() {

    private var _binding: ActivityBrowserHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var printDb: BrowserPrintedPdfDb
    private lateinit var adapter: PrintedPdfAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = ActivityBrowserHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        printDb = BrowserPrintedPdfDb(requireContext())

        binding.headerTitle.text = "PRINTED PDFS"

        adapter = PrintedPdfAdapter { entry ->
            val file = File(
                requireContext().getExternalFilesDir(null),
                "printed_pdfs/${entry.filename}"
            )
            if (file.exists()) {
                ReaderActivity.launch(requireContext(), android.net.Uri.fromFile(file).toString())
            } else {
                Toast.makeText(requireContext(), "File not found", Toast.LENGTH_SHORT).show()
            }
        }

        binding.historyRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.historyRecycler.adapter = adapter

        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.btnClear.setOnClickListener { confirmClear() }

        loadPdfs()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun loadPdfs() {
        val entries = printDb.getAll()
        adapter.submitList(entries)
        binding.emptyState.isVisible = entries.isEmpty()
        binding.historyRecycler.isVisible = entries.isNotEmpty()
    }

    private fun confirmClear() {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Clear Printed PDFs")
            .setMessage("This will clear the list. PDF files on disk will not be deleted.")
            .setPositiveButton("Clear") { _, _ ->
                printDb.clearAll()
                loadPdfs()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

// ── Adapter ────────────────────────────────────────────────────────────────────

class PrintedPdfAdapter(
    private val onClick: (PrintedPdfEntry) -> Unit
) : ListAdapter<PrintedPdfEntry, PrintedPdfAdapter.VH>(DIFF) {

    inner class VH(val b: ItemDownloadEntryBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: PrintedPdfEntry) {
            b.downloadFilename.text = item.filename
            b.downloadStatus.text   = "PDF"
            b.downloadSize.text     = ""
            b.downloadTime.text     = if (item.savedAt > 0)
                SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(item.savedAt))
            else ""
            b.root.setOnClickListener { onClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemDownloadEntryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<PrintedPdfEntry>() {
            override fun areItemsTheSame(a: PrintedPdfEntry, b: PrintedPdfEntry) = a.id == b.id
            override fun areContentsTheSame(a: PrintedPdfEntry, b: PrintedPdfEntry) = a == b
        }
    }
}

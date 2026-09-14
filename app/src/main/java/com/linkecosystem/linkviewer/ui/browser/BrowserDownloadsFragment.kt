package com.linkecosystem.linkviewer.ui.browser

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.linkecosystem.linkviewer.databinding.ActivityBrowserHistoryBinding
import com.linkecosystem.linkviewer.databinding.ItemDownloadEntryBinding
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BrowserDownloadsFragment : Fragment() {

    private var _binding: ActivityBrowserHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var downloadDb: BrowserDownloadDb
    private lateinit var adapter: DownloadAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = ActivityBrowserHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        downloadDb = BrowserDownloadDb(requireContext())

        binding.headerTitle.text = "DOWNLOADS"

        adapter = DownloadAdapter { entry ->
            openDownload(entry)
        }

        binding.historyRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.historyRecycler.adapter = adapter

        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.btnClear.setOnClickListener { confirmClear() }

        loadDownloads()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun loadDownloads() {
        val entries = downloadDb.getAll()
        adapter.submitList(entries)
        binding.emptyState.isVisible = entries.isEmpty()
        binding.historyRecycler.isVisible = entries.isNotEmpty()
    }

    private fun openDownload(entry: DownloadEntry) {
        val file = File(requireContext().getExternalFilesDir(null), "downloads/${entry.filename}")
        if (!file.exists()) {
            Toast.makeText(requireContext(), "File not found", Toast.LENGTH_SHORT).show()
            return
        }

        val ext = entry.filename.substringAfterLast('.', "").lowercase()

        // PDFs: open in Reader
        if (ext == "pdf") {
            val fileUri = android.net.Uri.fromFile(file).toString()
            com.linkecosystem.linkviewer.ui.reader.ReaderActivity.launch(
                requireContext(), fileUri
            )
            return
        }

        // Other file types: system handler
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        val uri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(requireContext(), "No app to open this file type", Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmClear() {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("Clear Downloads")
            .setMessage("This will clear the download history. Downloaded files on disk will not be deleted.")
            .setPositiveButton("Clear") { _, _ ->
                downloadDb.clearAll()
                loadDownloads()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

// ── DownloadAdapter ────────────────────────────────────────────────────────────

class DownloadAdapter(
    private val onClick: (DownloadEntry) -> Unit
) : ListAdapter<DownloadEntry, DownloadAdapter.ViewHolder>(DIFF) {

    inner class ViewHolder(val binding: ItemDownloadEntryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DownloadEntry) {
            binding.downloadFilename.text = item.filename
            binding.downloadStatus.text = item.status.uppercase()
            binding.downloadSize.text = formatSize(item.sizeBytes)
            binding.downloadTime.text = if (item.completedAt > 0)
                SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(item.completedAt))
            else ""
            binding.root.setOnClickListener { onClick(item) }
        }

        private fun formatSize(bytes: Long): String = when {
            bytes <= 0       -> "—"
            bytes < 1024     -> "$bytes B"
            bytes < 1024*1024 -> "${bytes/1024} KB"
            else             -> "${"%.1f".format(bytes/1024f/1024f)} MB"
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val b = ItemDownloadEntryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(b)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<DownloadEntry>() {
            override fun areItemsTheSame(a: DownloadEntry, b: DownloadEntry) = a.id == b.id
            override fun areContentsTheSame(a: DownloadEntry, b: DownloadEntry) = a == b
        }
    }
}

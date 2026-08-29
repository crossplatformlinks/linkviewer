package com.linkecosystem.linkviewer.ui.explorer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.linkecosystem.linkviewer.databinding.ItemExplorerFileBinding
import com.linkecosystem.linkviewer.databinding.ItemExplorerFolderBinding
import com.linkecosystem.linkviewer.utils.Formatters
import android.net.Uri

class FileExplorerAdapter(
    private val onFolderClick: (ExplorerItem.Folder) -> Unit,
    private val onFileClick: (ExplorerItem.RegularFile) -> Unit
) : ListAdapter<ExplorerItem, RecyclerView.ViewHolder>(DIFF) {

    // Simple hack to get selection state to adapter without holding it in adapter
    var selectedUri: Uri? = null

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is ExplorerItem.Folder -> TYPE_FOLDER
            is ExplorerItem.RegularFile -> TYPE_FILE
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            TYPE_FOLDER -> {
                val binding = ItemExplorerFolderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
                FolderViewHolder(binding)
            }
            else -> {
                val binding = ItemExplorerFileBinding.inflate(LayoutInflater.from(parent.context), parent, false)
                FileViewHolder(binding)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = getItem(position)
        when (holder) {
            is FolderViewHolder -> holder.bind(item as ExplorerItem.Folder)
            is FileViewHolder -> holder.bind(item as ExplorerItem.RegularFile)
        }
    }

    inner class FolderViewHolder(private val binding: ItemExplorerFolderBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(folder: ExplorerItem.Folder) {
            binding.folderName.text = folder.file.name
            binding.itemCount.text = "${folder.itemCount} items"
            binding.root.setOnClickListener { onFolderClick(folder) }
        }
    }

    inner class FileViewHolder(private val binding: ItemExplorerFileBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(file: ExplorerItem.RegularFile) {
            binding.fileName.text = file.file.name
            
            val sizeStr = Formatters.fileSize(file.size)
            val dateStr = Formatters.relativeTimestamp(file.lastModified)
            binding.fileMetadata.text = "$sizeStr · Modified $dateStr"
            
            val isSelected = (selectedUri == Uri.fromFile(file.file))
            binding.radioButton.isChecked = isSelected
            
            binding.root.setOnClickListener { 
                selectedUri = Uri.fromFile(file.file)
                onFileClick(file)
            }
            binding.radioButton.setOnClickListener {
                selectedUri = Uri.fromFile(file.file)
                onFileClick(file)
            }
        }
    }

    override fun submitList(list: List<ExplorerItem>?) {
        // Find selection from parent state indirectly 
        // We really should pass it cleanly but for this we can just use the fact it's re-submitted
        super.submitList(list)
    }

    companion object {
        private const val TYPE_FOLDER = 0
        private const val TYPE_FILE = 1

        val DIFF = object : DiffUtil.ItemCallback<ExplorerItem>() {
            override fun areItemsTheSame(oldItem: ExplorerItem, newItem: ExplorerItem): Boolean {
                return oldItem.file.absolutePath == newItem.file.absolutePath
            }

            override fun areContentsTheSame(oldItem: ExplorerItem, newItem: ExplorerItem): Boolean {
                return oldItem == newItem
            }
        }
    }
}

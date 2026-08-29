package com.linkecosystem.linkviewer.ui.library

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.activity.result.contract.ActivityResultContracts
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
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.ads.Ads
import com.linkecosystem.linkviewer.data.model.LibraryView
import com.linkecosystem.linkviewer.databinding.FragmentLibraryBinding
import com.linkecosystem.linkviewer.ui.reader.ReaderActivity
import com.linkecosystem.linkviewer.utils.AppLogger
import kotlinx.coroutines.launch

class LibraryFragment : Fragment() {

    private var _binding: FragmentLibraryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by viewModels { LibraryViewModel.Factory }

    private lateinit var documentAdapter: PdfDocumentAdapter
    private lateinit var recentAdapter: RecentFilesAdapter

    private val openDocumentLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                ReaderActivity.launch(requireContext(), uri.toString())
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLibraryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        AppLogger.i("LibraryFragment.onViewCreated")

        Ads.attach(binding.adBannerContainer.adBanner)
        setupRecyclers()
        setupInteractions()
        observeState()
        maybeRequestPermission()
        AppLogger.i("LibraryFragment: triggering library refresh")
        viewModel.refresh()
    }

    private fun setupRecyclers() {
        documentAdapter = PdfDocumentAdapter { doc ->
            viewModel.openDocument(doc.id)
            ReaderActivity.launch(requireContext(), doc.id)
        }
        binding.libraryRecycler.adapter = documentAdapter

        recentAdapter = RecentFilesAdapter { doc ->
            viewModel.openDocument(doc.id)
            ReaderActivity.launch(requireContext(), doc.id)
        }
        binding.recentRecycler.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.recentRecycler.adapter = recentAdapter
    }

    private fun setupInteractions() {
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refresh()
            binding.swipeRefresh.isRefreshing = false
        }

        binding.viewToggle.setOnClickListener { viewModel.toggleViewMode() }

        binding.sortButton.setOnClickListener { showSortDialog() }

        binding.searchEdit.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                viewModel.setSearchQuery(s?.toString().orEmpty())
            }
        })
        binding.searchEdit.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                binding.searchEdit.clearFocus()
                true
            } else false
        }

        val openExplorer = View.OnClickListener {
            try {
                val intent = android.content.Intent(
                    requireContext(),
                    Class.forName("com.linkecosystem.linkviewer.ui.explorer.FileExplorerActivity")
                )
                startActivity(intent)
            } catch (e: Exception) {
                com.linkecosystem.linkviewer.utils.AppLogger.e("FileExplorerActivity not found yet")
            }
        }
        binding.openPickerButton.setOnClickListener(openExplorer)
        binding.fabBrowse.setOnClickListener(openExplorer)
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        documentAdapter.submitList(state.documents)
                        recentAdapter.submitList(state.recent)
                        binding.recentHeader.isVisible = state.recent.isNotEmpty()
                        binding.recentRecycler.isVisible = state.recent.isNotEmpty()
                        val empty = state.documents.isEmpty()
                        binding.emptyState.isVisible = empty
                        
                        binding.allFilesHeader.text = getString(R.string.library_all_files_count, state.documents.size)
                        binding.allFilesHeader.isVisible = !empty
                    }
                }
                launch {
                    viewModel.libraryView.collect { mode ->
                        val lm = if (mode == LibraryView.GRID) {
                            GridLayoutManager(requireContext(), 3)
                        } else {
                            LinearLayoutManager(requireContext())
                        }
                        binding.libraryRecycler.layoutManager = lm
                        documentAdapter.setViewMode(mode)
                        binding.viewToggle.setIconResource(
                            if (mode == LibraryView.GRID) R.drawable.ic_list_view else R.drawable.ic_grid_view
                        )
                    }
                }
                launch {
                    viewModel.showThumbnails.collect { documentAdapter.setShowThumbnails(it) }
                }
            }
        }
    }

    private fun showSortDialog() {
        val options = arrayOf(
            getString(R.string.sort_name),
            getString(R.string.sort_date_modified),
            getString(R.string.sort_date_added),
            getString(R.string.sort_size),
            getString(R.string.sort_last_opened)
        )
        val keys = SortKey.entries
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.sort_by)
            .setSingleChoiceItems(options, keys.indexOf(viewModel.sortKey.value)) { dialog, which ->
                viewModel.setSortKey(keys[which])
                dialog.dismiss()
            }
            .show()
    }

    private fun maybeRequestPermission() {
        if (Build.VERSION.SDK_INT <= 32) {
            val granted = ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                findNavController().navigate(R.id.permissionRationaleFragment)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // After returning from the rationale screen (permission granted) or
        // the system settings, refresh the library.
        viewModel.refresh()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

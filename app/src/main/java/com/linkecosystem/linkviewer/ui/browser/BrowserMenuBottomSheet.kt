package com.linkecosystem.linkviewer.ui.browser

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.linkecosystem.linkviewer.databinding.BottomSheetBrowserMenuBinding

class BrowserMenuBottomSheet : BottomSheetDialogFragment() {

    interface Listener {
        fun onNewTab()
        fun onBookmarks()
        fun onHistory()
        fun onDownloads()
        fun onFindInPage()
        fun onDesktopSite()
        fun onSettings()
        fun onNewPrivateTab()
    }

    private var _binding: BottomSheetBrowserMenuBinding? = null
    private val binding get() = _binding!!
    private var listener: Listener? = null

    fun setListener(l: Listener) { listener = l }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = BottomSheetBrowserMenuBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.itemNewTab.setOnClickListener       { listener?.onNewTab(); dismiss() }
        binding.itemBookmarks.setOnClickListener    { listener?.onBookmarks(); dismiss() }
        binding.itemHistory.setOnClickListener      { listener?.onHistory(); dismiss() }
        binding.itemDownloads.setOnClickListener    { listener?.onDownloads(); dismiss() }
        binding.itemFindInPage.setOnClickListener   { listener?.onFindInPage(); dismiss() }
        binding.itemDesktopSite.setOnClickListener  { listener?.onDesktopSite(); dismiss() }
        binding.itemSettings.setOnClickListener     { listener?.onSettings(); dismiss() }
        binding.itemPrivateTab.setOnClickListener   { listener?.onNewPrivateTab(); dismiss() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "BrowserMenuBottomSheet"
    }
}

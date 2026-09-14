package com.linkecosystem.linkviewer.ui.browser

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebStorage
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.android.material.card.MaterialCardView
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.databinding.ActivityBrowserSettingsBinding

class BrowserSettingsFragment : Fragment() {

    private var _binding: ActivityBrowserSettingsBinding? = null
    private val binding get() = _binding!!
    private val prefs by lazy { BrowserPrefs(requireContext()) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = ActivityBrowserSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindPrefs()
        setupListeners()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun bindPrefs() {
        binding.toggleBlockAds.isChecked      = prefs.blockAds
        binding.toggleBlockYtAds.isChecked    = prefs.blockYtAds
        binding.toggleBlockTrackers.isChecked = prefs.blockTrackers
        binding.toggleShowFab.isChecked       = prefs.showFab
        binding.toggleAskDownload.isChecked   = prefs.askDownloadLocation
        binding.searchEngineVal.text          = "${prefs.searchEngine} ▾"
        highlightCorner(prefs.fabCorner)
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }

        binding.toggleBlockAds.setOnCheckedChangeListener { _, checked ->
            prefs.blockAds = checked
            AdBlocker.isAdBlockEnabled = checked
        }
        binding.toggleBlockYtAds.setOnCheckedChangeListener { _, checked ->
            prefs.blockYtAds = checked
            AdBlocker.isYtAdBlockEnabled = checked
        }
        binding.toggleBlockTrackers.setOnCheckedChangeListener { _, checked ->
            prefs.blockTrackers = checked
            AdBlocker.isTrackerBlockEnabled = checked
        }
        binding.toggleShowFab.setOnCheckedChangeListener { _, checked ->
            prefs.showFab = checked
            (activity as? com.linkecosystem.linkviewer.MainActivity)?.updateFabVisibility(checked)
        }
        binding.toggleAskDownload.setOnCheckedChangeListener { _, checked ->
            prefs.askDownloadLocation = checked
        }

        // Search engine picker
        binding.searchEngineVal.setOnClickListener {
            val engines = BrowserPrefs.SEARCH_ENGINES.keys.toTypedArray()
            val current = engines.indexOf(prefs.searchEngine).coerceAtLeast(0)
            AlertDialog.Builder(requireContext())
                .setTitle("Search Engine")
                .setSingleChoiceItems(engines, current) { dialog, which ->
                    val selected = engines[which]
                    prefs.searchEngine = selected
                    binding.searchEngineVal.text = "$selected ▾"
                    dialog.dismiss()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        listOf(
            R.id.corner_top_left     to BrowserPrefs.CORNER_TOP_LEFT,
            R.id.corner_top_right    to BrowserPrefs.CORNER_TOP_RIGHT,
            R.id.corner_bottom_left  to BrowserPrefs.CORNER_BOTTOM_LEFT,
            R.id.corner_bottom_right to BrowserPrefs.CORNER_BOTTOM_RIGHT
        ).forEach { (viewId, cornerVal) ->
            binding.root.findViewById<MaterialCardView>(viewId).setOnClickListener {
                prefs.fabCorner = cornerVal
                highlightCorner(cornerVal)
            }
        }

        binding.btnClearData.setOnClickListener {
            BrowserHistoryDb(requireContext()).clearAll()
            android.webkit.CookieManager.getInstance().removeAllCookies(null)
            WebStorage.getInstance().deleteAllData()
            val bp = BrowserPrefs(requireContext())
            bp.adsBlockedCount   = 0
            bp.ytAdsBlockedCount = 0
            Toast.makeText(requireContext(), "History & cache cleared", Toast.LENGTH_SHORT).show()
        }
    }

    private fun highlightCorner(corner: String) {
        val accent     = requireContext().getColor(R.color.accent)
        val accentSoft = requireContext().getColor(R.color.accent_soft)
        val surface    = requireContext().getColor(R.color.surface_elevated)
        val stroke     = requireContext().getColor(R.color.stroke)

        listOf(
            R.id.corner_top_left     to BrowserPrefs.CORNER_TOP_LEFT,
            R.id.corner_top_right    to BrowserPrefs.CORNER_TOP_RIGHT,
            R.id.corner_bottom_left  to BrowserPrefs.CORNER_BOTTOM_LEFT,
            R.id.corner_bottom_right to BrowserPrefs.CORNER_BOTTOM_RIGHT
        ).forEach { (viewId, cornerVal) ->
            val card = binding.root.findViewById<MaterialCardView>(viewId)
            if (cornerVal == corner) {
                card.setCardBackgroundColor(accentSoft)
                card.strokeColor = accent
            } else {
                card.setCardBackgroundColor(surface)
                card.strokeColor = stroke
            }
        }
    }
}

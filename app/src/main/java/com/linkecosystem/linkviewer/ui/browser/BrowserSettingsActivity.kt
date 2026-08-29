package com.linkecosystem.linkviewer.ui.browser

import android.os.Bundle
import android.webkit.WebStorage
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.databinding.ActivityBrowserSettingsBinding

class BrowserSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBrowserSettingsBinding
    private val prefs by lazy { BrowserPrefs(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBrowserSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bindPrefs()
        setupListeners()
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
        binding.btnBack.setOnClickListener { finish() }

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
            // The FAB is now a plain in-app view; notify MainActivity if it's alive
            (this@BrowserSettingsActivity.parent as? com.linkecosystem.linkviewer.MainActivity)
                ?.updateFabVisibility(checked)
        }
        binding.toggleAskDownload.setOnCheckedChangeListener { _, checked ->
            prefs.askDownloadLocation = checked
        }

        // Search engine picker
        binding.searchEngineVal.setOnClickListener {
            val engines = BrowserPrefs.SEARCH_ENGINES.keys.toTypedArray()
            val current = engines.indexOf(prefs.searchEngine).coerceAtLeast(0)
            AlertDialog.Builder(this)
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
            BrowserHistoryDb(this).clearAll()
            android.webkit.CookieManager.getInstance().removeAllCookies(null)
            WebStorage.getInstance().deleteAllData()
            val browserPrefs = BrowserPrefs(this)
            browserPrefs.adsBlockedCount   = 0
            browserPrefs.ytAdsBlockedCount = 0
            android.widget.Toast.makeText(this, "History & cache cleared", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun highlightCorner(corner: String) {
        val accent     = getColor(R.color.accent)
        val accentSoft = getColor(R.color.accent_soft)
        val surface    = getColor(R.color.surface_elevated)
        val stroke     = getColor(R.color.stroke)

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

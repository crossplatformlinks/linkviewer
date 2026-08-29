package com.linkecosystem.linkviewer.ui.browser

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebStorage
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
        binding.toggleBlockAds.isChecked        = prefs.blockAds
        binding.toggleBlockYtAds.isChecked      = prefs.blockYtAds
        binding.toggleBlockTrackers.isChecked   = prefs.blockTrackers
        binding.toggleShowFab.isChecked         = prefs.showFab
        binding.toggleAskDownload.isChecked     = prefs.askDownloadLocation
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
            val svc = Intent(this, BrowserOverlayService::class.java)
            if (checked) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) startForegroundService(svc)
                else startService(svc)
            } else {
                stopService(svc)
            }
        }
        binding.toggleAskDownload.setOnCheckedChangeListener { _, checked ->
            prefs.askDownloadLocation = checked
        }

        listOf(
            R.id.corner_top_left to BrowserPrefs.CORNER_TOP_LEFT,
            R.id.corner_top_right to BrowserPrefs.CORNER_TOP_RIGHT,
            R.id.corner_bottom_left to BrowserPrefs.CORNER_BOTTOM_LEFT,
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
        val accent = getColor(R.color.accent)
        val accentSoft = getColor(R.color.accent_soft)
        val surface = getColor(R.color.surface_elevated)
        val stroke = getColor(R.color.stroke)

        listOf(
            R.id.corner_top_left to BrowserPrefs.CORNER_TOP_LEFT,
            R.id.corner_top_right to BrowserPrefs.CORNER_TOP_RIGHT,
            R.id.corner_bottom_left to BrowserPrefs.CORNER_BOTTOM_LEFT,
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

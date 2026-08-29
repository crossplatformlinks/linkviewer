import os

base_dir = "app/src/main/java/com/linkecosystem/linkviewer/ui/browser"
os.makedirs(base_dir, exist_ok=True)

files = {
    "BrowserActivity.kt": """package com.linkecosystem.linkviewer.ui.browser

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.linkecosystem.linkviewer.databinding.ActivityBrowserBinding
import com.linkecosystem.linkviewer.ads.Ads

class BrowserActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBrowserBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBrowserBinding.inflate(layoutInflater)
        setContentView(binding.root)
        Ads.attach(binding.adBannerContainer.adBanner)
    }
}
""",
    "BrowserViewModel.kt": """package com.linkecosystem.linkviewer.ui.browser

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BrowserViewModel : ViewModel() {
    private val _url = MutableStateFlow("")
    val url: StateFlow<String> = _url.asStateFlow()
}
""",
    "BrowserOverlayService.kt": """package com.linkecosystem.linkviewer.ui.browser

import android.app.Service
import android.content.Intent
import android.os.IBinder

class BrowserOverlayService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
"""
}

for name, content in files.items():
    with open(os.path.join(base_dir, name), "w") as f:
        f.write(content)

print("Scaffolded browser kt files")

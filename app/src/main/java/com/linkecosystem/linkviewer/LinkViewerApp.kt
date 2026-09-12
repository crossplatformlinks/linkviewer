package com.linkecosystem.linkviewer

import android.app.Application
import com.google.android.gms.ads.MobileAds
import com.linkecosystem.linkviewer.data.datastore.AppSettings
import com.linkecosystem.linkviewer.data.repo.LibraryRepository
import com.linkecosystem.linkviewer.utils.AppLogger
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Application class — initializes the AdMob SDK and exposes a tiny manual DI
 * container for the repository and global settings.
 */
class LinkViewerApp : Application() {

    val repository: LibraryRepository by lazy { LibraryRepository(this) }

    val appSettings: AppSettings by lazy { AppSettings(this) }

    private val appScope = CoroutineScope(Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // PdfBox-Android requires this before any PDDocument.load() call,
        // otherwise it crashes trying to access font/resource files.
        PDFBoxResourceLoader.init(this)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "default",
                "Default",
                android.app.NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = getSystemService(android.app.NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }

        // Crash + startup logging goes to logcat AND filesDir/logs/linkviewer.log.
        AppLogger.init(this)

        // Initialize AdMob early so banner ads load immediately on first screen.
        // The SDK is configured with the TEST App ID from the manifest by default.
        //
        // Defensive: on phones without Google Play Services (e.g. some Chinese
        // ROMs) MobileAds.initialize throws and would crash the app at launch.
        // We catch it and continue — ads just won't show.
        appScope.launch {
            try {
                MobileAds.initialize(this@LinkViewerApp) { status ->
                    val ok = status?.adapterStatusMap?.values
                        ?.all { it.initializationState == com.google.android.gms.ads.initialization.AdapterStatus.State.READY }
                    AppLogger.i("AdMob initialized. All adapters ready: $ok")
                }
            } catch (t: Throwable) {
                AppLogger.e("AdMob initialization failed (no Google Play Services?) — continuing without ads", t)
            }
        }
    }
}

package com.linkecosystem.linkviewer.ads

import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.linkecosystem.linkviewer.utils.AppLogger

/**
 * Small helper for wiring AdViews. Keeps the ad code in one place so screens
 * just call [attach] with their banner view.
 */
object Ads {

    /**
     * Sets the (currently test) unit ID and loads the first ad. The container
     * stays visible because the layout already reserves the fixed-height strip
     * even before the first ad fills.
     *
     * Never throws: a failure (no Google Play Services, no network) just logs
     * and leaves the reserved strip blank.
     */
    fun attach(adView: AdView?) {
        if (adView == null) {
            AppLogger.w("Ads.attach: banner view is null")
            return
        }
        try {
            adView.adUnitId = AdConfig.bannerAdUnitId
            // The unit ID is Google's official TEST banner, which serves test
            // ads without any test-device configuration.
            adView.loadAd(AdRequest.Builder().build())
            AppLogger.i("Ads.attach: banner load requested (${AdConfig.bannerAdUnitId})")
        } catch (t: Throwable) {
            AppLogger.e("Ads.attach: failed to load banner — continuing without ads", t)
        }
    }
}

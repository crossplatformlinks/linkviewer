package com.linkecosystem.linkviewer.ads

import com.google.android.gms.ads.AdSize

/**
 * Centralized AdMob configuration.
 *
 * ================================================================
 * SWAP-IN POINT 2  --  REAL AD UNIT ID
 * ----------------------------------------------------------------
 * When your AdMob account is set up, replace [bannerAdUnitId] with your real
 * banner ad unit ID (e.g. ca-app-pub-XXXXXXXXXXXX/YYYYYYYYYY).
 *
 * SWAP-IN POINT 1 lives in AndroidManifest.xml (com.google.android.gms.ads.
 * APPLICATION_ID meta-data), where the real AdMob App ID goes.
 * ================================================================
 */
object AdConfig {

    /** Google's official TEST banner ad unit ID — safe to ship. */
    const val bannerAdUnitId: String = "ca-app-pub-3940256099942544/6300978111"

    /**
     * Google's official TEST App ID, mirrored in AndroidManifest.xml.
     * Provided here only for reference/documentation purposes.
     */
    const val testAppId: String = "ca-app-pub-3940256099942544~3347511713"

    /** AdMob's standard adaptive banner height in dp. */
    const val bannerHeightDp: Int = 50

    /** AdMob's standard banner size. */
    val bannerAdSize: AdSize = AdSize.BANNER

    /**
     * True while shipping with test IDs. Flip to false once real IDs are
     * configured — purely informational, no behavior depends on it.
     */
    val isUsingTestAds: Boolean = bannerAdUnitId.startsWith("ca-app-pub-3940256099942544")
}

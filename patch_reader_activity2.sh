#!/bin/bash
sed -i '/observeState()/i \
        val isLandscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE\n        if (isLandscape) {\n            binding.adBannerContainer.root.isVisible = false\n            binding.fabBrowser.isVisible = false\n        }\n' app/src/main/java/com/linkecosystem/linkviewer/ui/reader/ReaderActivity.kt

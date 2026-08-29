import re

filepath = 'app/src/main/java/com/linkecosystem/linkviewer/ui/explorer/FileExplorerActivity.kt'
with open(filepath, 'r') as f:
    content = f.read()

patch = """
        // Browser FAB setup
        val prefs = com.linkecosystem.linkviewer.ui.browser.BrowserPrefs(this)
        binding.fabBrowser.visibility = if (prefs.showFab) android.view.View.VISIBLE else android.view.View.GONE
        binding.fabBrowser.setOnClickListener {
            val tag = com.linkecosystem.linkviewer.ui.browser.BrowserDialogFragment.TAG
            val frag = com.linkecosystem.linkviewer.ui.browser.BrowserDialogFragment.newInstance(null)
            frag.show(supportFragmentManager, tag)
        }
"""

if "fabBrowser" not in content:
    content = re.sub(r'(setupInteractions\(\)\n)', r'\1' + patch, content)
    with open(filepath, 'w') as f:
        f.write(content)

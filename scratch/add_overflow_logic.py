import re

kt_file = "app/src/main/java/com/linkecosystem/linkviewer/ui/reader/ReaderActivity.kt"
with open(kt_file, "r") as f:
    content = f.read()

def manual_replace(content, old_func_start, new_impl):
    start = content.find(old_func_start)
    if start == -1: return content
    brace_count = 0
    end = -1
    for i in range(start + len(old_func_start), len(content)):
        if content[i] == '{': brace_count += 1
        elif content[i] == '}':
            if brace_count == 0:
                end = i + 1
                break
            else:
                brace_count -= 1
    if end != -1:
        return content[:start] + new_impl + content[end:]
    return content

overflow_impl = """private fun showPopupMenu(anchor: View) {
        val popupView = layoutInflater.inflate(R.layout.popup_overflow_menu, null)
        val popup = PopupWindow(popupView, (212 * resources.displayMetrics.density).toInt(), android.view.ViewGroup.LayoutParams.WRAP_CONTENT, true)
        popup.elevation = 24f
        
        // Dim background slightly. We can do this by setting a dim behind the popup, or by dimming the root view.
        // Spec says: "the page behind it is dimmed with black at 55% and slightly blurred"
        val root = window.decorView.rootView
        val dimView = View(this).apply {
            setBackgroundColor(android.graphics.Color.parseColor("#8C000000")) // 55% black
        }
        val params = android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
        addContentView(dimView, params)
        
        popup.setOnDismissListener {
            (dimView.parent as? android.view.ViewGroup)?.removeView(dimView)
        }
        
        popupView.findViewById<View>(R.id.action_bookmark_this_page).setOnClickListener {
            toggleBookmark()
            popup.dismiss()
        }
        popupView.findViewById<View>(R.id.action_bookmarks).setOnClickListener {
            showBookmarksSheet()
            popup.dismiss()
        }
        popupView.findViewById<View>(R.id.action_jump_to_page).setOnClickListener {
            showJumpToPageDialog()
            popup.dismiss()
        }
        popupView.findViewById<View>(R.id.action_page_overview).setOnClickListener {
            showThumbnailsSheet()
            popup.dismiss()
        }
        
        val nightSwitch = popupView.findViewById<android.widget.Switch>(R.id.switch_night_mode)
        nightSwitch.isChecked = viewModel.effectiveSettings.value.colorMode == ColorMode.NIGHT
        popupView.findViewById<View>(R.id.action_night_mode).setOnClickListener {
            val current = viewModel.effectiveSettings.value.colorMode
            viewModel.setColorMode(if (current == ColorMode.NIGHT) ColorMode.DARK else ColorMode.NIGHT)
            popup.dismiss()
        }
        
        popupView.findViewById<View>(R.id.action_file_settings).setOnClickListener {
            showFileSettingsSheet()
            popup.dismiss()
        }
        popupView.findViewById<View>(R.id.action_share).setOnClickListener {
            sharePdf()
            popup.dismiss()
        }
        popupView.findViewById<View>(R.id.action_open_with).setOnClickListener {
            openWith()
            popup.dismiss()
        }
        
        val xoff = -(12 * resources.displayMetrics.density).toInt()
        val yoff = (12 * resources.displayMetrics.density).toInt()
        popup.showAsDropDown(anchor, xoff, yoff, android.view.Gravity.END)
    }"""

content = manual_replace(content, "private fun showPopupMenu(anchor: View) {", overflow_impl)

with open(kt_file, "w") as f:
    f.write(content)

import re

kt_file = "app/src/main/java/com/linkecosystem/linkviewer/ui/reader/ReaderActivity.kt"
with open(kt_file, "r") as f:
    content = f.read()

decoration_code = """
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView
import android.graphics.Rect

class PageDecoration(val context: Context, private val totalPages: () -> Int) : RecyclerView.ItemDecoration() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#8F9193")
        textSize = 9f * context.resources.displayMetrics.scaledDensity
        try {
            typeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono)
        } catch (e: Exception) {}
    }
    
    private val density = context.resources.displayMetrics.density
    private val space8 = (8 * density).toInt()
    private val space18 = (18 * density).toInt()

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        outRect.left = space8
        outRect.right = space8
        outRect.bottom = if (position == (totalPages() - 1)) space18 else space8
        if (position == 0) outRect.top = space8 else outRect.top = 0
    }

    override fun onDrawOver(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val pos = parent.getChildAdapterPosition(child)
            if (pos == RecyclerView.NO_POSITION) continue
            
            val text = "${pos + 1}"
            val textWidth = paint.measureText(text)
            
            val x = child.right - (14 * density) - textWidth
            val y = child.bottom - (10 * density)
            c.drawText(text, x, y, paint)
        }
    }
}
"""

if "class PageDecoration" not in content:
    content = content.replace("class ReaderActivity", decoration_code + "\nclass ReaderActivity")

setup_code = """
                binding.pdfView.recyclerView.apply {
                    while (itemDecorationCount > 0) removeItemDecorationAt(0)
                    addItemDecoration(PageDecoration(this@ReaderActivity) { totalPages })
                }
"""
if "addItemDecoration(PageDecoration" not in content:
    content = content.replace(
        "attachCanvasRevealListener()",
        "attachCanvasRevealListener()\n" + setup_code
    )

with open(kt_file, "w") as f:
    f.write(content)

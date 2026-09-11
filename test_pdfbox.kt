import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.File
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

// Just a compile check
fun test() {
    val stripper = object : PDFTextStripper() {
        override fun writeString(text: String, textPositions: List<TextPosition>?) {
            textPositions?.forEach { pos ->
                val x = pos.xDirAdj
                val y = pos.yDirAdj
                val w = pos.widthDirAdj
                val h = pos.heightDir
            }
        }
    }
}

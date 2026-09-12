import re

content = open("app/src/main/java/com/linkecosystem/linkviewer/utils/PdfTextExtractor.kt").read()

# Make it cache the PDDocument
content = re.sub(
    r'private val fileLocks = ConcurrentHashMap<String, Any>\(\)',
    r'private var currentDoc: PDDocument? = null\n    private var currentDocPath: String? = null',
    content
)

content = re.sub(
    r'        val lock = fileLocks\.getOrPut\(file\.absolutePath\) \{ Any\(\) \}\n        synchronized\(lock\) \{',
    r'        synchronized(this) {',
    content
)

load_logic = """
            if (currentDocPath != file.absolutePath) {
                currentDoc?.close()
                currentDoc = PDDocument.load(file)
                currentDocPath = file.absolutePath
            }
            val doc = currentDoc ?: return PageTextData(emptyList(), 1f, 1f)
            
            var pWidth = 1f
            var pHeight = 1f
            val chars = mutableListOf<PdfChar>()
            try {
                if (doc.numberOfPages == 0 || pageIndex >= doc.numberOfPages) return@synchronized PageTextData(emptyList(), 1f, 1f)
                val page = doc.getPage(pageIndex)
                val cropBox = page.cropBox ?: page.mediaBox
                pWidth = cropBox.width
                pHeight = cropBox.height
                val cropX = cropBox.lowerLeftX
                val cropY = cropBox.lowerLeftY

                val stripper = object : PDFTextStripper() {
                    override fun writeString(text: String, textPositions: List<TextPosition>?) {
                        textPositions?.forEach { pos ->
                            // PDFTextStripper normalizes Y to be from the top of the CropBox/MediaBox.
                            // xDirAdj is usually absolute, so we subtract cropX.
                            val x = pos.xDirAdj - cropX
                            val y = pos.yDirAdj - pos.heightDir // yDirAdj is baseline, so subtract height to get top
                            val w = pos.widthDirAdj
                            val h = pos.heightDir
                            val uni = pos.unicode ?: return@forEach
                            if (uni.isNotBlank() && w > 0 && h > 0) {
                                chars.add(PdfChar(unicode = uni, bounds = RectF(x, y, x + w, y + h)))
                            }
                        }
                    }
                }
                stripper.sortByPosition = true
                stripper.startPage = pageIndex + 1
                stripper.endPage = pageIndex + 1
                stripper.getText(doc)
            } catch (e: Exception) {
                AppLogger.e("PdfTextExtractor page $pageIndex", e)
            }
"""

content = re.sub(
    r'            val chars = mutableListOf<PdfChar>\(\).*?AppLogger\.e\("PdfTextExtractor page \$pageIndex", e\)\n            \}',
    load_logic,
    content,
    flags=re.DOTALL
)

evict_logic = """
        synchronized(this) {
            val prefix = file.absolutePath
            pageCharsCache.keys.filter { it.startsWith(prefix) }.forEach { pageCharsCache.remove(it) }
            if (currentDocPath == prefix) {
                currentDoc?.close()
                currentDoc = null
                currentDocPath = null
            }
        }
"""
content = re.sub(
    r'        val prefix = file\.absolutePath\n        pageCharsCache.*?fileLocks\.remove\(prefix\)',
    evict_logic,
    content,
    flags=re.DOTALL
)

open("app/src/main/java/com/linkecosystem/linkviewer/utils/PdfTextExtractor.kt", "w").write(content)
print("Updated PdfTextExtractor.kt")

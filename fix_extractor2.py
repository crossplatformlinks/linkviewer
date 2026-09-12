import re

content = open("app/src/main/java/com/linkecosystem/linkviewer/utils/PdfTextExtractor.kt").read()

replacement = """
            if (currentDocPath != file.absolutePath) {
                currentDoc?.close()
                currentDoc = PDDocument.load(file)
                currentDocPath = file.absolutePath
                pageCharsCache.clear() // Clear cache when switching documents to save memory
            }
"""

content = content.replace("""
            if (currentDocPath != file.absolutePath) {
                currentDoc?.close()
                currentDoc = PDDocument.load(file)
                currentDocPath = file.absolutePath
            }""", replacement)

open("app/src/main/java/com/linkecosystem/linkviewer/utils/PdfTextExtractor.kt", "w").write(content)
print("Updated PdfTextExtractor.kt cache clear")

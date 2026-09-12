content = open("app/src/main/java/com/linkecosystem/linkviewer/utils/PdfTextExtractor.kt").read()

content = content.replace("synchronized(this) {", "return synchronized(this) {", 1)
content = content.replace("pageCharsCache[cacheKey]?.let { return it }", "pageCharsCache[cacheKey]?.let { return@synchronized it }", 1)
content = content.replace("val doc = currentDoc ?: return PageTextData", "val doc = currentDoc ?: return@synchronized PageTextData")
content = content.replace("return synchronized(this) {\n            val prefix", "synchronized(this) {\n            val prefix")
content = content.replace("return@synchronized@synchronized", "return@synchronized") # In case I doubled it

open("app/src/main/java/com/linkecosystem/linkviewer/utils/PdfTextExtractor.kt", "w").write(content)

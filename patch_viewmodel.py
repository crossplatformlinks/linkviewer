import re

with open("app/src/main/java/com/linkecosystem/linkviewer/ui/reader/ReaderViewModel.kt", "r") as f:
    content = f.read()

# Add _outline flow
new_flow = """
    private val _outline = MutableStateFlow<List<com.linkecosystem.linkviewer.utils.PdfContentsExtractor.OutlineEntry>>(emptyList())
    val outline: StateFlow<List<com.linkecosystem.linkviewer.utils.PdfContentsExtractor.OutlineEntry>> = _outline.asStateFlow()
"""
content = content.replace("private var textIndex: PdfTextIndex? = null", "private var textIndex: PdfTextIndex? = null\n" + new_flow)

# Update load()
old_load = """            if (cache != null) textIndex = PdfTextIndex(cache)
        } catch (t: Throwable) {"""
new_load = """            if (cache != null) {
                textIndex = PdfTextIndex(cache)
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    val settings = repository.getFileSettings(doc.id)
                    val outlineStr = settings?.outlineCache
                    if (outlineStr != null) {
                        _outline.value = com.linkecosystem.linkviewer.utils.PdfContentsExtractor.deserialize(outlineStr)
                    } else {
                        val extracted = com.linkecosystem.linkviewer.utils.PdfContentsExtractor.extract(cache)
                        _outline.value = extracted
                        val serialized = com.linkecosystem.linkviewer.utils.PdfContentsExtractor.serialize(extracted)
                        updateFileSettings { it.copy(outlineCache = serialized) }
                    }
                }
            }
        } catch (t: Throwable) {"""
content = content.replace(old_load, new_load)

# Update extractContents()
old_extract = """    suspend fun extractContents(): List<com.linkecosystem.linkviewer.utils.PdfContentsExtractor.OutlineEntry> {
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val uriStr = _document.value?.uri ?: return@withContext emptyList()
            val uri = android.net.Uri.parse(uriStr)
            val file = if (uri.scheme == "file") {
                java.io.File(uri.path!!)
            } else {
                java.io.File(repository.context.cacheDir, "pdf_cache_${_document.value?.id}.pdf")
            }
            if (file.exists()) {
                com.linkecosystem.linkviewer.utils.PdfContentsExtractor.extract(file)
            } else {
                emptyList()
            }
        }
    }"""
new_extract = """    fun getContents(): List<com.linkecosystem.linkviewer.utils.PdfContentsExtractor.OutlineEntry> {
        return _outline.value
    }"""
content = content.replace(old_extract, new_extract)

with open("app/src/main/java/com/linkecosystem/linkviewer/ui/reader/ReaderViewModel.kt", "w") as f:
    f.write(content)

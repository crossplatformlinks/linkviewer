import re

def update_pdf_adapter():
    filepath = 'app/src/main/java/com/linkecosystem/linkviewer/ui/library/PdfDocumentAdapter.kt'
    with open(filepath, 'r') as f:
        content = f.read()

    new_bind = """
    private fun bindThumbnail(
        imageView: android.widget.ImageView,
        doc: PdfDocument,
        targetWidth: Int
    ) {
        imageView.setImageResource(R.drawable.ic_document)
        if (showThumbnails && doc.thumbnailPath != null) {
            imageView.tag = doc.thumbnailPath
            val path = doc.thumbnailPath
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                val bitmap = ThumbnailUtils.load(path, targetWidth)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    if (imageView.tag == path && bitmap != null) {
                        imageView.setImageBitmap(bitmap)
                    }
                }
            }
        }
    }
"""
    # Replace the old bindThumbnail method using regex
    content = re.sub(r'private fun bindThumbnail\(.*?\n        \}\n        imageView\.setImageResource\(R\.drawable\.ic_document\)\n    \}', new_bind.strip(), content, flags=re.DOTALL)
    
    # Add kotlinx.coroutines.launch import if not present
    if 'import kotlinx.coroutines.launch' not in content:
        content = content.replace('import com.linkecosystem.linkviewer.R', 'import com.linkecosystem.linkviewer.R\nimport kotlinx.coroutines.launch')

    with open(filepath, 'w') as f:
        f.write(content)

def update_recent_adapter():
    filepath = 'app/src/main/java/com/linkecosystem/linkviewer/ui/library/RecentFilesAdapter.kt'
    with open(filepath, 'r') as f:
        content = f.read()

    old_bind = """if (doc.thumbnailPath != null) {
                ThumbnailUtils.load(doc.thumbnailPath, binding.itemThumbnail.width.takeIf { it > 0 } ?: 108)
                    ?.let { binding.itemThumbnail.setImageBitmap(it) }
            }"""
    
    new_bind = """binding.itemThumbnail.setImageResource(com.linkecosystem.linkviewer.R.drawable.ic_document)
            if (doc.thumbnailPath != null) {
                binding.itemThumbnail.tag = doc.thumbnailPath
                val path = doc.thumbnailPath
                val targetW = binding.itemThumbnail.width.takeIf { it > 0 } ?: 108
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    val bitmap = ThumbnailUtils.load(path, targetW)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        if (binding.itemThumbnail.tag == path && bitmap != null) {
                            binding.itemThumbnail.setImageBitmap(bitmap)
                        }
                    }
                }
            }"""
    
    content = content.replace(old_bind, new_bind)
    
    if 'import kotlinx.coroutines.launch' not in content:
        content = content.replace('import android.view.ViewGroup', 'import android.view.ViewGroup\nimport kotlinx.coroutines.launch')

    with open(filepath, 'w') as f:
        f.write(content)

update_pdf_adapter()
update_recent_adapter()
print("Updated adapters to load thumbnails asynchronously.")

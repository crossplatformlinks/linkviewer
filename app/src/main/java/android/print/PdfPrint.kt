package android.print

import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import java.io.File

class PdfPrint(
    private val printAttributes: PrintAttributes
) {
    interface Callback {
        fun onSuccess(file: File)
        fun onFailure(error: String)
    }

    fun print(printAdapter: PrintDocumentAdapter, path: File, callback: Callback) {
        printAdapter.onLayout(
            PrintAttributes.Builder().build(),
            printAttributes,
            CancellationSignal(),
            object : PrintDocumentAdapter.LayoutResultCallback() {
                override fun onLayoutFinished(info: PrintDocumentInfo, changed: Boolean) {
                    try {
                        val pfd = ParcelFileDescriptor.open(path, ParcelFileDescriptor.MODE_READ_WRITE or ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE)
                        printAdapter.onWrite(
                            arrayOf(PageRange.ALL_PAGES),
                            pfd,
                            CancellationSignal(),
                            object : PrintDocumentAdapter.WriteResultCallback() {
                                override fun onWriteFinished(pages: Array<out PageRange>?) {
                                    super.onWriteFinished(pages)
                                    pfd.close()
                                    callback.onSuccess(path)
                                }

                                override fun onWriteFailed(error: CharSequence?) {
                                    super.onWriteFailed(error)
                                    pfd.close()
                                    callback.onFailure(error?.toString() ?: "Write failed")
                                }
                                
                                override fun onWriteCancelled() {
                                    super.onWriteCancelled()
                                    pfd.close()
                                    callback.onFailure("Cancelled")
                                }
                            }
                        )
                    } catch (e: Exception) {
                        callback.onFailure(e.message ?: "Failed to open file")
                    }
                }

                override fun onLayoutFailed(error: CharSequence?) {
                    super.onLayoutFailed(error)
                    callback.onFailure(error?.toString() ?: "Layout failed")
                }
                
                override fun onLayoutCancelled() {
                    super.onLayoutCancelled()
                    callback.onFailure("Cancelled")
                }
            },
            null
        )
    }
}

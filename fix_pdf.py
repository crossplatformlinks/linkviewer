import os

file_path = "app/src/main/java/com/linkecosystem/linkviewer/ui/browser/BrowserDialogFragment.kt"
with open(file_path, "r") as f:
    content = f.read()

old_code = """            val printAdapter = wv.createPrintDocumentAdapter("print_job")
            
            val pfd = try {
                android.os.ParcelFileDescriptor.open(tempFile, android.os.ParcelFileDescriptor.MODE_READ_WRITE or android.os.ParcelFileDescriptor.MODE_CREATE or android.os.ParcelFileDescriptor.MODE_TRUNCATE)
            } catch (e: Exception) {
                showBrToast("Error creating temp file")
                return
            }

            printAdapter.onLayout(null, attributes, android.os.CancellationSignal(), object : android.print.PrintDocumentAdapter.LayoutResultCallback() {
                override fun onLayoutFinished(info: android.print.PrintDocumentInfo, changed: Boolean) {
                    printAdapter.onWrite(arrayOf(android.print.PageRange.ALL_PAGES), pfd, android.os.CancellationSignal(), object : android.print.PrintDocumentAdapter.WriteResultCallback() {
                        override fun onWriteFinished(pages: Array<out android.print.PageRange>?) {
                            pfd.close()
                            activity?.runOnUiThread {
                                try {
                                    val fd = android.os.ParcelFileDescriptor.open(tempFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                                    pdfRenderer = android.graphics.pdf.PdfRenderer(fd)
                                    recyclerView.adapter = PdfPreviewAdapter(pdfRenderer!!)
                                    progressBar.visibility = android.view.View.GONE
                                    recyclerView.visibility = android.view.View.VISIBLE
                                    btnSave.isEnabled = true
                                    btnSave.alpha = 1f
                                } catch (e: Exception) {
                                    showBrToast("Failed to preview PDF")
                                    progressBar.visibility = android.view.View.GONE
                                }
                            }
                        }
                        override fun onWriteFailed(error: CharSequence?) {
                            pfd.close()
                            activity?.runOnUiThread { 
                                showBrToast("Write failed")
                                progressBar.visibility = android.view.View.GONE
                            }
                        }
                    })
                }
                override fun onLayoutFailed(error: CharSequence?) {
                    pfd.close()
                    activity?.runOnUiThread { 
                        showBrToast("Layout failed")
                        progressBar.visibility = android.view.View.GONE
                    }
                }
            }, null)"""

new_code = """            val printAdapter = wv.createPrintDocumentAdapter("print_job")
            
            val pdfPrint = android.print.PdfPrint(attributes)
            pdfPrint.print(printAdapter, tempFile, object : android.print.PdfPrint.Callback {
                override fun onSuccess(file: java.io.File) {
                    activity?.runOnUiThread {
                        try {
                            val fd = android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                            pdfRenderer = android.graphics.pdf.PdfRenderer(fd)
                            recyclerView.adapter = PdfPreviewAdapter(pdfRenderer!!)
                            progressBar.visibility = android.view.View.GONE
                            recyclerView.visibility = android.view.View.VISIBLE
                            btnSave.isEnabled = true
                            btnSave.alpha = 1f
                        } catch (e: Exception) {
                            showBrToast("Failed to preview PDF")
                            progressBar.visibility = android.view.View.GONE
                        }
                    }
                }

                override fun onFailure(error: String) {
                    activity?.runOnUiThread { 
                        showBrToast("Print failed: $error")
                        progressBar.visibility = android.view.View.GONE
                    }
                }
            })"""

content = content.replace(old_code, new_code)
with open(file_path, "w") as f:
    f.write(content)


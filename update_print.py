import os

file_path = "app/src/main/java/com/linkecosystem/linkviewer/ui/browser/BrowserDialogFragment.kt"
with open(file_path, "r") as f:
    content = f.read()

start_idx = content.find("private fun printCurrentPage()")
end_idx = content.find("    // ──────────────────────────────────────────────────────────────────────────\n    // Confirm dialog")

if start_idx == -1 or end_idx == -1:
    print("Could not find bounds.")
    exit(1)

new_print_code = """private var pdfRenderer: android.graphics.pdf.PdfRenderer? = null
    private var tempPdfFile: java.io.File? = null

    private fun printCurrentPage() {
        val wv = currentWebView() ?: return
        val pageTitle = wv.title ?: wv.url ?: "Page"
        val safeTitle = (pageTitle.replace(Regex("[^a-zA-Z0-9_\\\\- ]"), "").trim().take(80)).ifBlank { "page" }
        val pageUrl   = wv.url ?: ""
        val ctx       = requireContext()

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_s1))
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
            clipToOutline = true
        }

        val hdr = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(20.dp, 16.dp, 16.dp, 12.dp)
            setBackgroundColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_s2))
        }
        val hdrIcon = android.widget.ImageView(ctx).apply {
            setImageResource(android.R.drawable.ic_menu_share)
            setColorFilter(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_accent))
            layoutParams = LinearLayout.LayoutParams(20.dp, 20.dp)
        }
        val hdrText = android.widget.TextView(ctx).apply {
            text = "Print Preview"
            textSize = 15f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_text))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(10.dp, 0, 0, 0) }
        }
        val subText = android.widget.TextView(ctx).apply {
            text = pageTitle
            textSize = 11f
            setTextColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_muted))
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        hdr.addView(hdrIcon)
        hdr.addView(hdrText)
        root.addView(hdr)

        val urlRow = android.widget.TextView(ctx).apply {
            text = pageUrl
            textSize = 11f
            setTextColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_dim))
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(20.dp, 6.dp, 20.dp, 10.dp)
            setBackgroundColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_s2))
        }
        root.addView(urlRow)

        val settingsRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(16.dp, 8.dp, 16.dp, 8.dp)
            setBackgroundColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_s1))
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        val sizeSpinner = android.widget.Spinner(ctx).apply {
            adapter = android.widget.ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, arrayOf("ISO A4", "NA Letter"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val styleSpinner = android.widget.Spinner(ctx).apply {
            adapter = android.widget.ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, arrayOf("Portrait", "Landscape"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        
        settingsRow.addView(android.widget.TextView(ctx).apply { text = "Size: "; setTextColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_text)) })
        settingsRow.addView(sizeSpinner)
        settingsRow.addView(android.widget.TextView(ctx).apply { text = "  Style: "; setTextColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_text)) })
        settingsRow.addView(styleSpinner)
        root.addView(settingsRow)

        root.addView(android.view.View(ctx).apply {
            setBackgroundColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_line))
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1))

        val previewContainer = android.widget.FrameLayout(ctx).apply {
            setBackgroundColor(android.graphics.Color.WHITE)
        }
        val recyclerView = androidx.recyclerview.widget.RecyclerView(ctx).apply {
            layoutManager = androidx.recyclerview.widget.LinearLayoutManager(ctx)
            layoutParams = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val progressBar = android.widget.ProgressBar(ctx).apply {
            layoutParams = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply { gravity = android.view.Gravity.CENTER }
        }
        previewContainer.addView(recyclerView)
        previewContainer.addView(progressBar)

        root.addView(previewContainer, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        root.addView(android.view.View(ctx).apply {
            setBackgroundColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_line))
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1))

        val btnRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.END
            setPadding(12.dp, 12.dp, 12.dp, 12.dp)
            setBackgroundColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_s2))
        }
        val btnCancel = android.widget.TextView(ctx).apply {
            text = "Cancel"
            textSize = 13f
            setTextColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_muted))
            setPadding(16.dp, 10.dp, 16.dp, 10.dp)
            isClickable = true; isFocusable = true
        }
        val btnSave = android.widget.TextView(ctx).apply {
            text = "Save PDF"
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_accent_ink))
            setBackgroundColor(ctx.getColor(com.linkecosystem.linkviewer.R.color.br_accent))
            setPadding(20.dp, 10.dp, 20.dp, 10.dp)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(8.dp, 0, 0, 0) }
            isClickable = true; isFocusable = true
            isEnabled = false
            alpha = 0.5f
        }
        btnRow.addView(btnCancel)
        btnRow.addView(btnSave)
        root.addView(btnRow)

        val dlg = androidx.appcompat.app.AlertDialog.Builder(ctx).setView(root).create()
        dlg.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnCancel.setOnClickListener { 
            dlg.dismiss() 
            pdfRenderer?.close()
            pdfRenderer = null
        }
        dlg.setOnCancelListener {
            pdfRenderer?.close()
            pdfRenderer = null
        }

        btnSave.setOnClickListener {
            dlg.dismiss()
            pdfRenderer?.close()
            pdfRenderer = null
            tempPdfFile?.let { tmp ->
                val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date())
                val filename = "${safeTitle}_${stamp}.pdf"
                val destDir = java.io.File(ctx.getExternalFilesDir(null), "printed_pdfs").also { it.mkdirs() }
                val dest = uniqueFile(destDir, filename)
                Thread {
                    try {
                        tmp.copyTo(dest, true)
                        printedPdfDb.insert(pageUrl, dest.name)
                        activity?.runOnUiThread { showBrToast("Saved \\"${dest.name}\\" in Printed PDFs") }
                    } catch (e: Exception) {
                        activity?.runOnUiThread { showBrToast("Failed to save PDF") }
                    }
                }.start()
            }
        }

        dlg.show()
        val dm = resources.displayMetrics
        dlg.window?.setLayout((dm.widthPixels * 0.88).toInt(), (dm.heightPixels * 0.75).toInt())

        fun generatePdf() {
            progressBar.visibility = android.view.View.VISIBLE
            recyclerView.visibility = android.view.View.GONE
            btnSave.isEnabled = false
            btnSave.alpha = 0.5f
            
            pdfRenderer?.close()
            pdfRenderer = null

            val isPortrait = styleSpinner.selectedItemPosition == 0
            val isA4 = sizeSpinner.selectedItemPosition == 0

            val mediaSize = if (isA4) {
                if (isPortrait) android.print.PrintAttributes.MediaSize.ISO_A4 else android.print.PrintAttributes.MediaSize.ISO_A4.asLandscape()
            } else {
                if (isPortrait) android.print.PrintAttributes.MediaSize.NA_LETTER else android.print.PrintAttributes.MediaSize.NA_LETTER.asLandscape()
            }

            val attributes = android.print.PrintAttributes.Builder()
                .setMediaSize(mediaSize)
                .setResolution(android.print.PrintAttributes.Resolution("pdf", "pdf", 600, 600))
                .setMinMargins(android.print.PrintAttributes.Margins.NO_MARGINS)
                .build()

            val tempFile = java.io.File(ctx.cacheDir, "temp_preview.pdf")
            tempPdfFile = tempFile

            val printAdapter = wv.createPrintDocumentAdapter("print_job")
            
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
            }, null)
        }

        var initialized = false
        val listener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                if (initialized) generatePdf()
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
        sizeSpinner.onItemSelectedListener = listener
        styleSpinner.onItemSelectedListener = listener
        initialized = true
        generatePdf()
    }

    class PdfPreviewAdapter(private val renderer: android.graphics.pdf.PdfRenderer) : androidx.recyclerview.widget.RecyclerView.Adapter<PdfPreviewAdapter.VH>() {
        inner class VH(val img: android.widget.ImageView) : androidx.recyclerview.widget.RecyclerView.ViewHolder(img)
        override fun getItemCount() = renderer.pageCount
        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): VH {
            val img = android.widget.ImageView(parent.context).apply {
                layoutParams = android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
                adjustViewBounds = true
                setPadding(0, 0, 0, 32)
                setBackgroundColor(android.graphics.Color.WHITE)
            }
            return VH(img)
        }
        override fun onBindViewHolder(holder: VH, position: Int) {
            val page = renderer.openPage(position)
            // scale bitmap to screen width for preview
            val w = holder.itemView.resources.displayMetrics.widthPixels
            val h = (w.toFloat() / page.width * page.height).toInt()
            val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            canvas.drawColor(android.graphics.Color.WHITE)
            page.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            holder.img.setImageBitmap(bmp)
        }
    }

"""

new_content = content[:start_idx] + new_print_code + "\n    " + content[end_idx:]

with open(file_path, "w") as f:
    f.write(new_content)

print("Patch applied successfully.")

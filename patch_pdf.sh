#!/bin/bash
sed -i 's/CommonUtils.RENDER_SCALE).toInt().coerceAtLeast(displayWidth)/CommonUtils.RENDER_SCALE * parentView.getZoomScale()).toInt().coerceAtLeast(displayWidth).coerceAtMost(displayWidth * 4)/' app/src/main/java/com/rajat/pdfviewer/PdfViewAdapter.kt

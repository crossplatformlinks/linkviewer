package com.linkecosystem.linkviewer.ui.reader

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import com.linkecosystem.linkviewer.data.model.PdfAnnotation
import com.linkecosystem.linkviewer.utils.PageTextData
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

class PdfSelectionView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    interface Listener {
        fun onSelectionChanged(hasSelection: Boolean, rects: List<RectF>?, text: String?)
        fun onAnnotationClicked(annotation: PdfAnnotation, rect: RectF)
        fun onPageSingleTapped()
    }

    var listener: Listener? = null

    var pageTextData: PageTextData? = null
        set(value) {
            field = value
            updateScale()
            invalidate()
        }

    var annotations: List<PdfAnnotation> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    private var scaleXF = 1f
    private var scaleYF = 1f

    private var selectionStartIdx = -1
    private var selectionEndIdx = -1

    private val highlightPaint = Paint().apply {
        style = Paint.Style.FILL
    }
    
    private val underlinePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    private val selectionPaint = Paint().apply {
        style = Paint.Style.FILL
        color = Color.argb(100, 0, 150, 255)
    }
    
    private val handlePaint = Paint().apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#0096FF")
    }

    private var draggingHandle: HandleType? = null

    enum class HandleType { START, END }

    private val handleRadius = 24f
    private val handleTouchRadius = 60f

    private var startHandleCenter = PointF()
    private var endHandleCenter = PointF()

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean {
            return true
        }

        override fun onLongPress(e: MotionEvent) {
            if (pageTextData == null) return
            val idx = findCharIndexAt(e.x, e.y)
            if (idx != -1) {
                // Select word
                selectWordAt(idx)
                parent?.requestDisallowInterceptTouchEvent(true)
            }
        }

        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            if (hasSelection()) {
                clearSelection()
                return true
            } else {
                val clickedAnno = findAnnotationAt(e.x, e.y)
                if (clickedAnno != null) {
                    val rects = parseRects(clickedAnno.rectsJson)
                    val rect = rects.firstOrNull() ?: RectF(e.x, e.y, e.x, e.y)
                    listener?.onAnnotationClicked(clickedAnno, mapRectToView(rect))
                    return true
                } else {
                    listener?.onPageSingleTapped()
                    return true
                }
            }
            return false
        }
    })

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateScale()
    }

    private fun updateScale() {
        val data = pageTextData ?: return
        if (data.pageWidth > 0 && data.pageHeight > 0) {
            scaleXF = width.toFloat() / data.pageWidth
            scaleYF = height.toFloat() / data.pageHeight
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        var handled = gestureDetector.onTouchEvent(event)
        
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (hasSelection()) {
                    if (isTouchOnHandle(event.x, event.y, startHandleCenter)) {
                        draggingHandle = HandleType.START
                        parent?.requestDisallowInterceptTouchEvent(true)
                        handled = true
                    } else if (isTouchOnHandle(event.x, event.y, endHandleCenter)) {
                        draggingHandle = HandleType.END
                        parent?.requestDisallowInterceptTouchEvent(true)
                        handled = true
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (draggingHandle != null) {
                    val idx = findCharIndexAt(event.x, event.y)
                    if (idx != -1) {
                        if (draggingHandle == HandleType.START) {
                            selectionStartIdx = minOf(idx, selectionEndIdx)
                        } else {
                            selectionEndIdx = maxOf(idx, selectionStartIdx)
                        }
                        notifySelectionChanged()
                        invalidate()
                    }
                    handled = true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (draggingHandle != null) {
                    draggingHandle = null
                    handled = true
                }
            }
        }

        return handled || super.onTouchEvent(event)
    }

    private fun isTouchOnHandle(x: Float, y: Float, handleCenter: PointF): Boolean {
        val dx = x - handleCenter.x
        val dy = y - handleCenter.y
        return dx * dx + dy * dy <= handleTouchRadius * handleTouchRadius
    }

    private fun findCharIndexAt(x: Float, y: Float): Int {
        val data = pageTextData ?: return -1
        val pdfX = x / scaleXF
        val pdfY = y / scaleYF
        // Expand touch target slightly
        val touchRect = RectF(pdfX - 10, pdfY - 10, pdfX + 10, pdfY + 10)
        
        for (i in data.chars.indices) {
            if (RectF.intersects(data.chars[i].bounds, touchRect)) {
                return i
            }
        }
        return -1
    }

    private fun findAnnotationAt(x: Float, y: Float): PdfAnnotation? {
        val pdfX = x / scaleXF
        val pdfY = y / scaleYF
        
        for (anno in annotations) {
            val rects = parseRects(anno.rectsJson)
            for (rect in rects) {
                // expand hit box
                if (rect.contains(pdfX, pdfY) || RectF(rect.left - 5, rect.top - 5, rect.right + 5, rect.bottom + 5).contains(pdfX, pdfY)) {
                    return anno
                }
            }
        }
        return null
    }

    private fun selectWordAt(idx: Int) {
        val data = pageTextData ?: return
        var start = idx
        var end = idx
        while (start > 0 && data.chars[start - 1].unicode.isNotBlank() && !data.chars[start - 1].unicode.matches(Regex("\\s"))) {
            start--
        }
        while (end < data.chars.size - 1 && data.chars[end + 1].unicode.isNotBlank() && !data.chars[end + 1].unicode.matches(Regex("\\s"))) {
            end++
        }
        selectionStartIdx = start
        selectionEndIdx = end
        notifySelectionChanged()
        invalidate()
    }

    fun clearSelection() {
        selectionStartIdx = -1
        selectionEndIdx = -1
        notifySelectionChanged()
        invalidate()
    }

    fun hasSelection() = selectionStartIdx != -1 && selectionEndIdx != -1 && selectionStartIdx <= selectionEndIdx

    private fun notifySelectionChanged() {
        if (!hasSelection()) {
            listener?.onSelectionChanged(false, null, null)
            return
        }
        val data = pageTextData ?: return
        val rects = mutableListOf<RectF>()
        val sb = java.lang.StringBuilder()
        for (i in selectionStartIdx..selectionEndIdx) {
            rects.add(data.chars[i].bounds)
            sb.append(data.chars[i].unicode)
        }
        val merged = mergeRects(rects)
        val viewRects = merged.map { mapRectToView(it) }
        listener?.onSelectionChanged(true, viewRects, sb.toString())
    }

    private fun mapRectToView(r: RectF): RectF {
        return RectF(r.left * scaleXF, r.top * scaleYF, r.right * scaleXF, r.bottom * scaleYF)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        // Draw saved annotations
        for (anno in annotations) {
            val rects = parseRects(anno.rectsJson)
            if (anno.type == "HIGHLIGHT") {
                highlightPaint.color = anno.color
                for (r in rects) {
                    canvas.drawRect(mapRectToView(r), highlightPaint)
                }
            } else if (anno.type == "UNDERLINE") {
                underlinePaint.color = anno.color
                for (r in rects) {
                    val vr = mapRectToView(r)
                    canvas.drawLine(vr.left, vr.bottom, vr.right, vr.bottom, underlinePaint)
                }
            }
        }

        // Draw active selection
        if (hasSelection()) {
            val data = pageTextData ?: return
            val rects = mutableListOf<RectF>()
            for (i in selectionStartIdx..selectionEndIdx) {
                rects.add(data.chars[i].bounds)
            }
            val merged = mergeRects(rects).map { mapRectToView(it) }
            for (r in merged) {
                canvas.drawRect(r, selectionPaint)
            }

            if (merged.isNotEmpty()) {
                val first = merged.first()
                val last = merged.last()
                
                startHandleCenter.set(first.left, first.top)
                endHandleCenter.set(last.right, last.bottom)
                
                // Draw drop handle style
                canvas.drawCircle(startHandleCenter.x, startHandleCenter.y - handleRadius, handleRadius, handlePaint)
                canvas.drawLine(startHandleCenter.x, startHandleCenter.y - handleRadius, startHandleCenter.x, first.bottom, handlePaint)
                
                canvas.drawCircle(endHandleCenter.x, endHandleCenter.y + handleRadius, handleRadius, handlePaint)
                canvas.drawLine(endHandleCenter.x, last.top, endHandleCenter.x, endHandleCenter.y + handleRadius, handlePaint)
            }
        }
    }

    private fun mergeRects(rects: List<RectF>): List<RectF> {
        if (rects.isEmpty()) return emptyList()
        val merged = mutableListOf<RectF>()
        var current = RectF(rects[0])
        for (i in 1 until rects.size) {
            val next = rects[i]
            // If roughly on the same line and adjacent
            if (abs(current.centerY() - next.centerY()) < current.height() / 2 && next.left - current.right < current.height()) {
                current.union(next)
            } else {
                merged.add(current)
                current = RectF(next)
            }
        }
        merged.add(current)
        return merged
    }

    companion object {
        fun serializeRects(rects: List<RectF>): String {
            val arr = JSONArray()
            rects.forEach {
                val obj = JSONObject()
                obj.put("l", it.left.toDouble())
                obj.put("t", it.top.toDouble())
                obj.put("r", it.right.toDouble())
                obj.put("b", it.bottom.toDouble())
                arr.put(obj)
            }
            return arr.toString()
        }

        fun parseRects(json: String): List<RectF> {
            val list = mutableListOf<RectF>()
            try {
                val arr = JSONArray(json)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(RectF(
                        obj.getDouble("l").toFloat(),
                        obj.getDouble("t").toFloat(),
                        obj.getDouble("r").toFloat(),
                        obj.getDouble("b").toFloat()
                    ))
                }
            } catch (e: Exception) { }
            return list
        }
    }
}

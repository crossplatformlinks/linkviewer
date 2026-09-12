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
        fun onSelectionChanged(hasSelection: Boolean, rects: List<RectF>?, text: String?, isDragging: Boolean, view: PdfSelectionView)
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

    // Scale from PDF coordinate space → view pixels
    private var scaleXF = 0f
    private var scaleYF = 0f

    // Zoom/pan state from PinchZoomRecyclerView – kept in sync by ReaderActivity.
    // Used to inverse-transform touches and forward-transform reported rects so they
    // are always in true screen-relative coordinates regardless of zoom level.
    private var zoomScale = 1f
    private var panX = 0f
    private var panY = 0f

    fun setZoomState(scale: Float, px: Float, py: Float) {
        zoomScale = scale
        panX = px
        panY = py
    }

    private var selectionStartIdx = -1
    private var selectionEndIdx = -1

    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val underlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        strokeCap = Paint.Cap.ROUND
    }

    private val selectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(80, 33, 150, 243)
    }

    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#2196F3")
    }

    private var draggingHandle: HandleType? = null

    enum class HandleType { START, END }

    private val handleRadius = 20f
    private val handleTouchRadius = 56f

    private var startHandleCenter = PointF()
    private var endHandleCenter = PointF()

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true

        override fun onLongPress(e: MotionEvent) {
            val data = pageTextData ?: return
            if (data.chars.isEmpty()) return
            val idx = findClosestCharIndexAt(e.x, e.y)
            if (idx != -1) {
                selectWordAt(idx)
                parent?.requestDisallowInterceptTouchEvent(true)
            }
        }

        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            if (hasSelection()) {
                clearSelection()
                return true
            }
            val clickedAnno = findAnnotationAt(e.x, e.y)
            if (clickedAnno != null) {
                val rects = parseRects(clickedAnno.rectsJson)
                val rect = rects.firstOrNull()?.let { mapRectToView(it) } ?: RectF(e.x, e.y, e.x + 1f, e.y + 1f)
                listener?.onAnnotationClicked(clickedAnno, rect)
                return true
            }
            listener?.onPageSingleTapped()
            return true
        }
    })

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateScale()
    }

    private fun updateScale() {
        val data = pageTextData ?: return
        if (width > 0 && height > 0 && data.pageWidth > 0 && data.pageHeight > 0) {
            scaleXF = width.toFloat() / data.pageWidth
            scaleYF = height.toFloat() / data.pageHeight
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        var handled = gestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (hasSelection()) {
                    when {
                        isTouchOnHandle(event.x, event.y, startHandleCenter) -> {
                            draggingHandle = HandleType.START
                            parent?.requestDisallowInterceptTouchEvent(true)
                            notifySelectionChanged(isDragging = true)
                            handled = true
                        }
                        isTouchOnHandle(event.x, event.y, endHandleCenter) -> {
                            draggingHandle = HandleType.END
                            parent?.requestDisallowInterceptTouchEvent(true)
                            notifySelectionChanged(isDragging = true)
                            handled = true
                        }
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (draggingHandle != null) {
                    val idx = findClosestCharIndexAt(event.x, event.y)
                    if (idx != -1) {
                        if (draggingHandle == HandleType.START) {
                            selectionStartIdx = minOf(idx, selectionEndIdx)
                        } else {
                            selectionEndIdx = maxOf(idx, selectionStartIdx)
                        }
                        notifySelectionChanged(isDragging = true)
                        invalidate()
                    }
                    handled = true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (draggingHandle != null) {
                    draggingHandle = null
                    notifySelectionChanged(isDragging = false)
                    handled = true
                }
            }
        }

        return handled
    }

    private fun isTouchOnHandle(x: Float, y: Float, handleCenter: PointF): Boolean {
        val vx = toViewX(x)
        val vy = toViewY(y)
        val dx = vx - handleCenter.x
        val dy = vy - handleCenter.y
        return dx * dx + dy * dy <= handleTouchRadius * handleTouchRadius
    }

    /** Converts a raw touch x (in PdfSelectionView local space) to unzoomed view-local x. */
    private fun toViewX(x: Float) = if (zoomScale > 0f) (x - panX) / zoomScale else x
    /** Converts a raw touch y (in PdfSelectionView local space) to unzoomed view-local y. */
    private fun toViewY(y: Float) = if (zoomScale > 0f) (y - panY) / zoomScale else y

    private fun findClosestCharIndexAt(x: Float, y: Float): Int {
        val data = pageTextData ?: return -1
        if (scaleXF <= 0f || scaleYF <= 0f) return -1
        // Inverse-transform: screen touch → unscaled view-local → PDF coords
        val pdfX = toViewX(x) / scaleXF
        val pdfY = toViewY(y) / scaleYF
        
        var closestIdx = -1
        var minDistance = Float.MAX_VALUE
        
        // Find closest character in a slightly expanded vertical band
        for (i in data.chars.indices) {
            val bounds = data.chars[i].bounds
            val dx = maxOf(0f, maxOf(bounds.left - pdfX, pdfX - bounds.right))
            val dy = maxOf(0f, maxOf(bounds.top - pdfY, pdfY - bounds.bottom))
            
            // heavily penalize vertical distance so we snap to the nearest line first
            val dist = dx * dx + (dy * dy * 25f)
            
            if (dist < minDistance) {
                minDistance = dist
                closestIdx = i
            }
        }
        return closestIdx
    }

    private fun findAnnotationAt(x: Float, y: Float): PdfAnnotation? {
        if (scaleXF <= 0f || scaleYF <= 0f) return null
        val pdfX = toViewX(x) / scaleXF
        val pdfY = toViewY(y) / scaleYF
        for (anno in annotations) {
            val rects = parseRects(anno.rectsJson)
            for (rect in rects) {
                val expanded = RectF(rect.left - 5f, rect.top - 8f, rect.right + 5f, rect.bottom + 8f)
                if (expanded.contains(pdfX, pdfY)) return anno
            }
        }
        return null
    }

    private fun selectWordAt(idx: Int) {
        val data = pageTextData ?: return
        var start = idx
        var end = idx
        val charHeight = data.chars[idx].bounds.height()

        while (start > 0) {
            val curr = data.chars[start]
            val prev = data.chars[start - 1]
            if (prev.unicode.isBlank()) break
            if (abs(curr.bounds.centerY() - prev.bounds.centerY()) > charHeight * 0.5f) break
            if (curr.bounds.left - prev.bounds.right > charHeight * 0.12f) break
            start--
        }

        while (end < data.chars.size - 1) {
            val curr = data.chars[end]
            val next = data.chars[end + 1]
            if (next.unicode.isBlank()) break
            if (abs(next.bounds.centerY() - curr.bounds.centerY()) > charHeight * 0.5f) break
            if (next.bounds.left - curr.bounds.right > charHeight * 0.12f) break
            end++
        }

        selectionStartIdx = start
        selectionEndIdx = end
        notifySelectionChanged(isDragging = false)
        invalidate()
    }

    fun clearSelection() {
        selectionStartIdx = -1
        selectionEndIdx = -1
        notifySelectionChanged(isDragging = false)
        invalidate()
    }

    fun hasSelection() = selectionStartIdx in 0..selectionEndIdx

    private fun notifySelectionChanged(isDragging: Boolean) {
        if (!hasSelection()) {
            listener?.onSelectionChanged(false, null, null, false, this)
            return
        }
        if (isDragging) {
            listener?.onSelectionChanged(true, emptyList(), "", true, this)
            return
        }
        val data = pageTextData ?: return
        val rawRects = mutableListOf<RectF>()
        val sb = StringBuilder()
        
        for (i in selectionStartIdx..selectionEndIdx) {
            rawRects.add(data.chars[i].bounds)
            
            if (i > selectionStartIdx) {
                val prev = data.chars[i - 1]
                val curr = data.chars[i]
                val charHeight = curr.bounds.height()
                
                if (abs(curr.bounds.centerY() - prev.bounds.centerY()) > charHeight * 0.5f) {
                    sb.append("\n")
                } else if (curr.bounds.left - prev.bounds.right > charHeight * 0.08f) {
                    sb.append(" ")
                }
            }
            sb.append(data.chars[i].unicode)
        }
        
        val merged = mergeRects(rawRects)
        val viewRects = merged.map { mapRectToView(it) }
        listener?.onSelectionChanged(true, viewRects, sb.toString(), isDragging, this)
    }

    private fun mapRectToView(r: RectF): RectF {
        if (scaleXF <= 0f || scaleYF <= 0f) return RectF(r)
        return RectF(r.left * scaleXF, r.top * scaleYF, r.right * scaleXF, r.bottom * scaleYF)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (scaleXF <= 0f || scaleYF <= 0f) return

        // Draw saved annotations
        for (anno in annotations) {
            val rects = parseRects(anno.rectsJson)
            when (anno.type) {
                "HIGHLIGHT" -> {
                    highlightPaint.color = anno.color
                    for (r in rects) canvas.drawRect(mapRectToView(r), highlightPaint)
                }
                "UNDERLINE" -> {
                    underlinePaint.color = anno.color
                    for (r in rects) {
                        val vr = mapRectToView(r)
                        canvas.drawLine(vr.left, vr.bottom, vr.right, vr.bottom, underlinePaint)
                    }
                }
            }
        }

        // Draw active selection highlight + handles
        if (hasSelection()) {
            val data = pageTextData ?: return
            val rawRects = mutableListOf<RectF>()
            for (i in selectionStartIdx..selectionEndIdx) rawRects.add(data.chars[i].bounds)
            val merged = mergeRects(rawRects).map { mapRectToView(it) }
            for (r in merged) canvas.drawRect(r, selectionPaint)

            if (merged.isNotEmpty()) {
                val first = merged.first()
                val last = merged.last()

                startHandleCenter.set(first.left, first.top)
                endHandleCenter.set(last.right, last.bottom)

                // Start handle: circle above, vertical line down to text top
                canvas.drawCircle(first.left, first.top - handleRadius, handleRadius, handlePaint)
                canvas.drawRect(first.left - 2f, first.top - handleRadius * 2, first.left + 2f, first.bottom, handlePaint)

                // End handle: circle below, vertical line up to text bottom
                canvas.drawCircle(last.right, last.bottom + handleRadius, handleRadius, handlePaint)
                canvas.drawRect(last.right - 2f, last.top, last.right + 2f, last.bottom + handleRadius * 2, handlePaint)
            }
        }
    }

    private fun mergeRects(rects: List<RectF>): List<RectF> {
        if (rects.isEmpty()) return emptyList()
        val merged = mutableListOf<RectF>()
        var current = RectF(rects[0])
        for (i in 1 until rects.size) {
            val next = rects[i]
            val sameRow = abs(current.centerY() - next.centerY()) < current.height() * 0.6f
            if (sameRow) {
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
            } catch (_: Exception) {}
            return list
        }
    }
}

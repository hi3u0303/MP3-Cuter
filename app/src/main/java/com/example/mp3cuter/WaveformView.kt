package com.example.mp3cuter

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class WaveformView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val waveformPaint = Paint().apply {
        color = Color.parseColor("#4DFFFFFF")
        strokeWidth = 2f
        isAntiAlias = true
    }

    private val selectionPaint = Paint().apply {
        color = Color.parseColor("#4DFFD700")
        isAntiAlias = true
    }

    private val handlePaint = Paint().apply {
        color = Color.parseColor("#FFFFD700")
        strokeWidth = 4f
        isAntiAlias = true
    }

    private val currentPositionPaint = Paint().apply {
        color = Color.parseColor("#FFFF0000")
        strokeWidth = 3f
        isAntiAlias = true
    }

    private var waveformData = generateSampleWaveform()
    private var duration = 10f // seconds
    private var startSelection = 0f
    private var endSelection = 0f
    private var currentPosition = 0f
    private var isDragging = false
    private var dragHandle = DragHandle.NONE
    private var lastTouchX = 0f

    private var onSelectionChangeListener: ((Float, Float) -> Unit)? = null

    enum class DragHandle {
        NONE, START, END, SELECTION
    }

    fun setOnSelectionChangeListener(listener: (Float, Float) -> Unit) {
        onSelectionChangeListener = listener
    }

    fun setDuration(durationSeconds: Float) {
        duration = durationSeconds
        endSelection = duration
        invalidate()
    }

    fun setSelection(start: Float, end: Float) {
        startSelection = max(0f, min(start, duration))
        endSelection = max(startSelection, min(end, duration))
        invalidate()
    }

    fun setCurrentPosition(position: Float) {
        currentPosition = max(0f, min(position, duration))
        invalidate()
    }

    fun clearSelection() {
        startSelection = 0f
        endSelection = duration
        invalidate()
    }

    private fun generateSampleWaveform(): FloatArray {
        val samples = 200
        return FloatArray(samples) { i ->
            val x = i.toFloat() / samples * 4 * Math.PI
            (kotlin.math.sin(x) * 0.8f + kotlin.math.sin(x * 3) * 0.3f + Random.nextFloat() * 0.2f - 0.1f).toFloat()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = width.toFloat()
        val height = height.toFloat()
        val centerY = height / 2

        // Draw waveform
        drawWaveform(canvas, width, height, centerY)

        // Draw selection overlay
        if (startSelection < endSelection) {
            drawSelection(canvas, width, height)
        }

        // Draw selection handles
        if (startSelection < endSelection) {
            drawHandles(canvas, width, height)
        }

        // Draw current position
        drawCurrentPosition(canvas, width, height)
    }

    private fun drawWaveform(canvas: Canvas, width: Float, height: Float, centerY: Float) {
        val barWidth = width / waveformData.size
        val maxAmplitude = height * 0.4f

        for (i in waveformData.indices) {
            val x = i * barWidth + barWidth / 2
            val amplitude = abs(waveformData[i]) * maxAmplitude
            
            canvas.drawLine(
                x, centerY - amplitude,
                x, centerY + amplitude,
                waveformPaint
            )
        }
    }

    private fun drawSelection(canvas: Canvas, width: Float, height: Float) {
        val startX = (startSelection / duration) * width
        val endX = (endSelection / duration) * width
        
        canvas.drawRect(startX, 0f, endX, height, selectionPaint)
    }

    private fun drawHandles(canvas: Canvas, width: Float, height: Float) {
        val startX = (startSelection / duration) * width
        val endX = (endSelection / duration) * width
        
        // Start handle
        canvas.drawLine(startX, 0f, startX, height, handlePaint)
        
        // End handle
        canvas.drawLine(endX, 0f, endX, height, handlePaint)
    }

    private fun drawCurrentPosition(canvas: Canvas, width: Float, height: Float) {
        val positionX = (currentPosition / duration) * width
        canvas.drawLine(positionX, 0f, positionX, height, currentPositionPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val width = width.toFloat()

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = x
                dragHandle = getDragHandle(x, width)
                isDragging = true
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isDragging) {
                    handleDrag(x, width)
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                isDragging = false
                dragHandle = DragHandle.NONE
                return true
            }
        }

        return super.onTouchEvent(event)
    }

    private fun getDragHandle(x: Float, width: Float): DragHandle {
        val startX = (startSelection / duration) * width
        val endX = (endSelection / duration) * width
        val handleTolerance = 30f

        return when {
            abs(x - startX) < handleTolerance -> DragHandle.START
            abs(x - endX) < handleTolerance -> DragHandle.END
            x > startX && x < endX -> DragHandle.SELECTION
            else -> DragHandle.NONE
        }
    }

    private fun handleDrag(x: Float, width: Float) {
        val timePosition = (x / width) * duration
        val clampedPosition = max(0f, min(timePosition, duration))

        when (dragHandle) {
            DragHandle.START -> {
                startSelection = min(clampedPosition, endSelection - 0.1f)
                onSelectionChangeListener?.invoke(startSelection, endSelection)
            }
            
            DragHandle.END -> {
                endSelection = max(clampedPosition, startSelection + 0.1f)
                onSelectionChangeListener?.invoke(startSelection, endSelection)
            }
            
            DragHandle.SELECTION -> {
                val deltaX = x - lastTouchX
                val deltaTime = (deltaX / width) * duration
                val selectionDuration = endSelection - startSelection
                
                var newStart = startSelection + deltaTime
                var newEnd = endSelection + deltaTime
                
                // Keep selection within bounds
                if (newStart < 0) {
                    newStart = 0f
                    newEnd = selectionDuration
                } else if (newEnd > duration) {
                    newEnd = duration
                    newStart = duration - selectionDuration
                }
                
                startSelection = newStart
                endSelection = newEnd
                onSelectionChangeListener?.invoke(startSelection, endSelection)
                lastTouchX = x
            }
            
            DragHandle.NONE -> {
                // Create new selection
                val minTime = min(clampedPosition, currentPosition)
                val maxTime = max(clampedPosition, currentPosition)
                startSelection = minTime
                endSelection = maxTime
                onSelectionChangeListener?.invoke(startSelection, endSelection)
            }
        }
    }
}

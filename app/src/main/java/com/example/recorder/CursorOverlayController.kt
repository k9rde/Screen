package com.example.recorder

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import com.example.model.CursorSizeOption
import com.example.model.CursorStyle
import kotlin.math.abs

/**
 * Displays a smooth, draggable Dark Liquid Glass mouse cursor overlay over the screen
 * so viewers can follow pointer highlights directly inside screen recordings.
 */
class CursorOverlayController(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var cursorView: FloatingCursorView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    fun show(style: CursorStyle, sizeOption: CursorSizeOption) {
        if (!Settings.canDrawOverlays(context)) return

        val existing = cursorView
        if (existing != null) {
            existing.updateAppearance(style, sizeOption)
            val lp = layoutParams ?: return
            val px = existing.targetBoxPx
            lp.width = px
            lp.height = px
            runCatching { windowManager.updateViewLayout(existing, lp) }
            return
        }

        val view = FloatingCursorView(context, style, sizeOption)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val boxPx = view.targetBoxPx
        val dm = context.resources.displayMetrics
        val params = WindowManager.LayoutParams(
            boxPx,
            boxPx,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (dm.widthPixels * 0.42f).toInt()
            y = (dm.heightPixels * 0.36f).toInt()
        }

        view.attachDragHandler(windowManager, params)
        runCatching {
            windowManager.addView(view, params)
            cursorView = view
            layoutParams = params
        }
    }

    fun hide() {
        val view = cursorView ?: return
        runCatching { windowManager.removeViewImmediate(view) }
        cursorView = null
        layoutParams = null
    }

    private class FloatingCursorView(
        context: Context,
        private var cursorStyle: CursorStyle,
        private var sizeOption: CursorSizeOption
    ) : View(context) {

        private val density = context.resources.displayMetrics.density
        val targetBoxPx: Int
            get() = (54f * density * sizeOption.scaleFactor).toInt().coerceAtLeast(64)

        private var pulseProgress = 0f
        private var isPressed = false

        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(65, 56, 189, 248)
        }
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(235, 45, 212, 191)
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(245, 248, 250, 252)
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = Color.rgb(4, 18, 30)
        }
        private val arrowPath = Path()

        fun updateAppearance(style: CursorStyle, size: CursorSizeOption) {
            cursorStyle = style
            sizeOption = size
            invalidate()
        }

        @SuppressLint("ClickableViewAccessibility")
        fun attachDragHandler(wm: WindowManager, params: WindowManager.LayoutParams) {
            var initialX = 0
            var initialY = 0
            var touchX = 0f
            var touchY = 0f

            setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        isPressed = true
                        pulseProgress = 1f
                        invalidate()
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - touchX).toInt()
                        val dy = (event.rawY - touchY).toInt()
                        if (abs(dx) > 1 || abs(dy) > 1) {
                            val dm = context.resources.displayMetrics
                            val maxX = (dm.widthPixels - width).coerceAtLeast(0)
                            val maxY = (dm.heightPixels - height).coerceAtLeast(0)
                            params.x = (initialX + dx).coerceIn(0, maxX)
                            params.y = (initialY + dy).coerceIn(0, maxY)
                            runCatching { wm.updateViewLayout(this, params) }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        isPressed = false
                        postDelayed({
                            pulseProgress = 0f
                            invalidate()
                        }, 160L)
                        true
                    }
                    else -> false
                }
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val s = sizeOption.scaleFactor * density

            when (cursorStyle) {
                CursorStyle.CLASSIC_ARROW -> {
                    val tipX = w * 0.24f
                    val tipY = h * 0.18f

                    // Ambient cyan-teal halo
                    glowPaint.color = if (isPressed) Color.argb(120, 45, 212, 191) else Color.argb(70, 56, 189, 248)
                    canvas.drawCircle(tipX + 6f * s, tipY + 8f * s, 16f * s, glowPaint)

                    if (pulseProgress > 0f) {
                        ringPaint.strokeWidth = 2.2f * s
                        ringPaint.color = Color.argb(210, 56, 189, 248)
                        canvas.drawCircle(tipX + 3f * s, tipY + 3f * s, 14f * s, ringPaint)
                    }

                    arrowPath.reset()
                    arrowPath.moveTo(tipX, tipY)
                    arrowPath.lineTo(tipX, tipY + 26f * s)
                    arrowPath.lineTo(tipX + 6.8f * s, tipY + 20.5f * s)
                    arrowPath.lineTo(tipX + 12.2f * s, tipY + 30.5f * s)
                    arrowPath.lineTo(tipX + 16.2f * s, tipY + 28.5f * s)
                    arrowPath.lineTo(tipX + 10.8f * s, tipY + 18.6f * s)
                    arrowPath.lineTo(tipX + 19.2f * s, tipY + 18.2f * s)
                    arrowPath.close()

                    fillPaint.color = Color.WHITE
                    canvas.drawPath(arrowPath, fillPaint)

                    strokePaint.strokeWidth = 2.1f * s
                    strokePaint.color = Color.rgb(6, 24, 42)
                    canvas.drawPath(arrowPath, strokePaint)
                }

                CursorStyle.NEON_RING -> {
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    glowPaint.color = if (isPressed) Color.argb(110, 45, 212, 191) else Color.argb(55, 56, 189, 248)
                    canvas.drawCircle(cx, cy, 19f * s, glowPaint)

                    ringPaint.strokeWidth = 3.2f * s
                    ringPaint.color = Color.rgb(56, 189, 248)
                    canvas.drawCircle(cx, cy, 13.5f * s, ringPaint)

                    fillPaint.color = Color.rgb(45, 212, 191)
                    canvas.drawCircle(cx, cy, 4.2f * s, fillPaint)
                }

                CursorStyle.LASER_DOT -> {
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    glowPaint.color = if (isPressed) Color.argb(145, 56, 189, 248) else Color.argb(95, 45, 212, 191)
                    canvas.drawCircle(cx, cy, 17f * s, glowPaint)

                    fillPaint.color = Color.rgb(56, 189, 248)
                    canvas.drawCircle(cx, cy, 8.2f * s, fillPaint)

                    ringPaint.strokeWidth = 2.0f * s
                    ringPaint.color = Color.WHITE
                    canvas.drawCircle(cx, cy, 8.2f * s, ringPaint)
                }
            }
        }
    }
}

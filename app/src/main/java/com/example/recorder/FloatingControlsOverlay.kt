package com.example.recorder

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * Floating Liquid Glass Pill (Dynamic Island style) + Fade-Out Ink Annotation Layer.
 * Both overlays are managed cleanly via WindowManager and gated by user Settings toggles
 * and just-in-time SYSTEM_ALERT_WINDOW permission.
 */
class FloatingControlsOverlay(
    private val context: Context,
    private val onPauseResume: () -> Unit,
    private val onStop: () -> Unit,
    private val onSaveClip: () -> Unit,
    private val onBookmark: () -> Unit,
    private val onToggleInk: () -> Unit
) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = context.resources.displayMetrics.density

    private var pillContainer: FrameLayout? = null
    private var pillParams: WindowManager.LayoutParams? = null
    private var timerTextView: TextView? = null
    private var pauseBtnView: TextView? = null
    private var bookmarkBtnView: TextView? = null
    private var inkBtnView: TextView? = null
    private var dotView: View? = null
    private var expandedRow: LinearLayout? = null
    private var isCollapsed = false
    private var isReplayMode = false

    private var inkCanvasView: FadeOutInkView? = null
    private var inkExitBar: LinearLayout? = null

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun dp(v: Int): Int = (v * density).toInt()

    @SuppressLint("ClickableViewAccessibility", "SetTextI18n")
    fun showPill(
        replayMode: Boolean,
        accentColorInt: Int,
        showBookmarks: Boolean,
        showInk: Boolean
    ) {
        if (!Settings.canDrawOverlays(context)) return
        isReplayMode = replayMode

        if (pillContainer != null) {
            bookmarkBtnView?.visibility = if (!replayMode && showBookmarks) View.VISIBLE else View.GONE
            inkBtnView?.visibility = if (showInk) View.VISIBLE else View.GONE
            return
        }

        val container = object : FrameLayout(context) {
            private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.2f * density
            }
            private val rect = RectF()

            override fun dispatchDraw(canvas: Canvas) {
                rect.set(1f * density, 1f * density, width - 1f * density, height - 1f * density)
                val r = height / 2f
                bgPaint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    Color.argb(215, 7, 22, 40),
                    Color.argb(200, 6, 30, 44),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, r, r, bgPaint)
                borderPaint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    Color.argb(180, 255, 255, 255),
                    Color.argb(150, Color.red(accentColorInt), Color.green(accentColorInt), Color.blue(accentColorInt)),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, r, r, borderPaint)
                super.dispatchDraw(canvas)
            }
        }
        container.setWillNotDraw(false)
        container.setPadding(dp(10), dp(6), dp(10), dp(6))

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val recDot = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(10), dp(10)).apply {
                marginEnd = dp(6)
            }
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(if (replayMode) accentColorInt else Color.rgb(255, 59, 48))
            }
        }
        row.addView(recDot)

        val timer = TextView(context).apply {
            text = if (replayMode) "REP" else "00:00"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setPadding(0, 0, dp(8), 0)
        }
        timerTextView = timer
        row.addView(timer)

        fun makeActionChip(label: String, tint: Int, onClick: () -> Unit): TextView {
            return TextView(context).apply {
                text = label
                setTextColor(tint)
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                minWidth = dp(32)
                minHeight = dp(32)
                setPadding(dp(7), dp(4), dp(7), dp(4))
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    setColor(Color.argb(45, Color.red(tint), Color.green(tint), Color.blue(tint)))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(4) }
                setOnClickListener { onClick() }
            }
        }

        if (replayMode) {
            row.addView(makeActionChip("★", accentColorInt, onSaveClip))
        } else {
            val pBtn = makeActionChip("❚❚", accentColorInt, onPauseResume)
            pauseBtnView = pBtn
            row.addView(pBtn)

            val bBtn = makeActionChip("⚑", Color.rgb(255, 214, 10), onBookmark).apply {
                visibility = if (showBookmarks) View.VISIBLE else View.GONE
            }
            bookmarkBtnView = bBtn
            row.addView(bBtn)
        }

        val iBtn = makeActionChip("✎", accentColorInt, onToggleInk).apply {
            visibility = if (showInk) View.VISIBLE else View.GONE
        }
        inkBtnView = iBtn
        row.addView(iBtn)

        row.addView(makeActionChip("■", Color.rgb(255, 105, 97), onStop))

        val minBtn = makeActionChip("−", Color.argb(220, 181, 202, 224)) {
            toggleCollapse()
        }
        row.addView(minBtn)

        expandedRow = row
        container.addView(row)

        val collapsedDot = View(context).apply {
            layoutParams = FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER)
            visibility = View.GONE
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(if (replayMode) accentColorInt else Color.rgb(255, 59, 48))
                setStroke(dp(2), Color.WHITE)
            }
            setOnClickListener { toggleCollapse() }
        }
        dotView = collapsedDot
        container.addView(collapsedDot)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(90)
        }

        var initX = 0
        var initY = 0
        var downX = 0f
        var downY = 0f
        var dragging = false
        container.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initX = params.x
                    initY = params.y
                    downX = ev.rawX
                    downY = ev.rawY
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (ev.rawX - downX).toInt()
                    val dy = (ev.rawY - downY).toInt()
                    if (abs(dx) > 6 || abs(dy) > 6) {
                        dragging = true
                        val dm = context.resources.displayMetrics
                        params.x = (initX + dx).coerceIn(0, (dm.widthPixels - container.width).coerceAtLeast(0))
                        params.y = (initY + dy).coerceIn(0, (dm.heightPixels - container.height).coerceAtLeast(0))
                        runCatching { wm.updateViewLayout(container, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragging && isCollapsed) toggleCollapse()
                    true
                }
                else -> false
            }
        }

        runCatching {
            wm.addView(container, params)
            pillContainer = container
            pillParams = params
        }
    }

    private fun toggleCollapse() {
        isCollapsed = !isCollapsed
        expandedRow?.visibility = if (isCollapsed) View.GONE else View.VISIBLE
        dotView?.visibility = if (isCollapsed) View.VISIBLE else View.GONE
        val c = pillContainer ?: return
        val lp = pillParams ?: return
        runCatching { wm.updateViewLayout(c, lp) }
    }

    @SuppressLint("SetTextI18n")
    fun updatePillState(elapsedMs: Long, isPaused: Boolean, bookmarkCount: Int) {
        val totalSec = (elapsedMs / 1000L).coerceAtLeast(0L)
        val mm = totalSec / 60L
        val ss = totalSec % 60L
        timerTextView?.text = if (isReplayMode) {
            "REP ${ss}s"
        } else {
            String.format("%02d:%02d", mm, ss)
        }
        pauseBtnView?.text = if (isPaused) "▶" else "❚❚"
        if (bookmarkCount > 0) {
            bookmarkBtnView?.text = "⚑$bookmarkCount"
        } else {
            bookmarkBtnView?.text = "⚑"
        }
    }

    fun hidePill() {
        hideInkLayer()
        val view = pillContainer ?: return
        runCatching { wm.removeViewImmediate(view) }
        pillContainer = null
        pillParams = null
        timerTextView = null
        pauseBtnView = null
        bookmarkBtnView = null
        inkBtnView = null
        dotView = null
        expandedRow = null
        isCollapsed = false
    }

    fun setInkLayerVisible(visible: Boolean, accentColorInt: Int) {
        if (!visible) {
            hideInkLayer()
            return
        }
        if (!Settings.canDrawOverlays(context)) return
        if (inkCanvasView != null) return

        val inkView = FadeOutInkView(context, accentColorInt)
        val fullParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        )

        val exitBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(24).toFloat()
                setColor(Color.argb(225, 8, 22, 42))
                setStroke(dp(1), accentColorInt)
            }
            val label = TextView(context).apply {
                text = "✕ إيقاف الرسم"
                setTextColor(Color.WHITE)
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
            }
            addView(label)
            setOnClickListener {
                ScreenRecordStateHolder.setInkModeActive(false)
                hideInkLayer()
            }
        }
        val barParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(48)
        }

        runCatching {
            wm.addView(inkView, fullParams)
            wm.addView(exitBar, barParams)
            inkCanvasView = inkView
            inkExitBar = exitBar
        }
    }

    private fun hideInkLayer() {
        inkCanvasView?.let {
            it.stopFadeLoop()
            runCatching { wm.removeViewImmediate(it) }
        }
        inkExitBar?.let { runCatching { wm.removeViewImmediate(it) } }
        inkCanvasView = null
        inkExitBar = null
    }

    /**
     * Smooth glowing ink strokes that fade away automatically after ~2.2 seconds.
     */
    private class FadeOutInkView(
        context: Context,
        private val strokeColor: Int
    ) : View(context) {

        private data class InkStroke(
            val path: Path,
            var alpha: Float = 1f,
            var lastTouchMs: Long = System.currentTimeMillis()
        )

        private val strokes = mutableListOf<InkStroke>()
        private var currentStroke: InkStroke? = null
        private val density = context.resources.displayMetrics.density
        private val handler = Handler(Looper.getMainLooper())

        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = 10f * density
        }
        private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = 4.2f * density
        }

        private val fadeRunnable = object : Runnable {
            override fun run() {
                val now = System.currentTimeMillis()
                var changed = false
                val iter = strokes.iterator()
                while (iter.hasNext()) {
                    val s = iter.next()
                    val age = now - s.lastTouchMs
                    if (s !== currentStroke && age > 900L) {
                        val nextAlpha = (1f - (age - 900L) / 1300f).coerceIn(0f, 1f)
                        if (nextAlpha <= 0.01f) {
                            iter.remove()
                        } else {
                            s.alpha = nextAlpha
                        }
                        changed = true
                    }
                }
                if (changed) invalidate()
                if (strokes.isNotEmpty()) {
                    handler.postDelayed(this, 16L)
                }
            }
        }

        fun stopFadeLoop() {
            handler.removeCallbacks(fadeRunnable)
            strokes.clear()
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val path = Path().apply { moveTo(event.x, event.y) }
                    val stroke = InkStroke(path = path, alpha = 1f, lastTouchMs = System.currentTimeMillis())
                    currentStroke = stroke
                    strokes.add(stroke)
                    handler.removeCallbacks(fadeRunnable)
                    handler.postDelayed(fadeRunnable, 16L)
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    currentStroke?.let {
                        it.path.lineTo(event.x, event.y)
                        it.lastTouchMs = System.currentTimeMillis()
                        invalidate()
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    currentStroke?.lastTouchMs = System.currentTimeMillis()
                    currentStroke = null
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val r = Color.red(strokeColor)
            val g = Color.green(strokeColor)
            val b = Color.blue(strokeColor)
            for (s in strokes) {
                glowPaint.color = Color.argb((s.alpha * 115f).toInt(), r, g, b)
                corePaint.color = Color.argb((s.alpha * 255f).toInt(), 248, 250, 252)
                canvas.drawPath(s.path, glowPaint)
                canvas.drawPath(s.path, corePaint)
            }
        }
    }
}

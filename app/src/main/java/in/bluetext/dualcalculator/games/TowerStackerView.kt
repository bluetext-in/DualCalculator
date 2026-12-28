package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class TowerStackerView(
    context: Context,
    private val gameKey: String = "tower_stacker",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    data class StackBlock(
        var left: Float,
        var right: Float,
        val level: Int,
        val colorTop: Int,
        val colorBottom: Int,
        var popScale: Float = 0f
    ) {
        val width: Float get() = right - left
    }

    data class FallingSlice(
        var left: Float,
        var right: Float,
        var y: Float,
        var vy: Float,
        var vx: Float,
        val colorTop: Int,
        val colorBottom: Int,
        var alpha: Float = 1f
    )

    data class PopRing(
        var cx: Float,
        var cy: Float,
        var halfWidth: Float,
        var alpha: Float = 1f,
        var expand: Float = 0f
    )

    private val toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: RuntimeException) {
        null
    }

    private val scoreView: TextView
    private val gameCanvas: StackerCanvas

    private var score = 0
    private var combo = 0
    private var isGameOver = false

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.parseColor("#0F172A"))

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
        }

        val titleView = TextView(context).apply {
            text = "TOWER STACKER"
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        scoreView = TextView(context).apply {
            text = "Score: 0"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
        }

        header.addView(titleView)
        header.addView(scoreView)
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        gameCanvas = StackerCanvas(context)
        addView(gameCanvas, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    private fun playTone(tone: Int, durationMs: Int = 70) {
        if (!isSoundOn()) return
        try {
            toneGenerator?.startTone(tone, durationMs)
        } catch (_: RuntimeException) {
        }
    }

    private fun updateScoreText(bonusText: String = "") {
        scoreView.text = if (bonusText.isEmpty()) "Score: $score" else "Score: $score  $bonusText"
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        gameCanvas.stopLoop()
        try {
            toneGenerator?.release()
        } catch (_: RuntimeException) {
        }
    }

    private inner class StackerCanvas(context: Context) : View(context) {

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 255, 255, 255)
        }
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeWidth = 4f
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textAlign = Paint.Align.CENTER
        }
        private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 15, 23, 42)
        }
        private val rect = RectF()

        private val blocks = mutableListOf<StackBlock>()
        private val slices = mutableListOf<FallingSlice>()
        private val popRings = mutableListOf<PopRing>()

        private var activeBlock: StackBlock? = null
        private var direction = 1f
        private var speed = 0f
        private var blockHeight = 0f
        private var baseY = 0f
        private var cameraY = 0f
        private var targetCameraY = 0f
        private var perfectTolerance = 0f
        private var initialized = false
        private var lastFrameNanos = 0L
        private var running = false
        private var feedbackText = ""
        private var feedbackAlpha = 0f

        private val palette = listOf(
            Color.parseColor("#38BDF8") to Color.parseColor("#0284C7"),
            Color.parseColor("#34D399") to Color.parseColor("#059669"),
            Color.parseColor("#FBBF24") to Color.parseColor("#D97706"),
            Color.parseColor("#F472B6") to Color.parseColor("#DB2777"),
            Color.parseColor("#A78BFA") to Color.parseColor("#7C3AED"),
            Color.parseColor("#FB7185") to Color.parseColor("#E11D48")
        )

        private val frameRunnable = object : Runnable {
            override fun run() {
                if (!running) return
                val now = System.nanoTime()
                val dt = if (lastFrameNanos == 0L) 1f / 60f else ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastFrameNanos = now
                update(dt)
                invalidate()
                postOnAnimation(this)
            }
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            if (w > 0 && h > 0) {
                blockHeight = max(28f, min(h * 0.055f, 52f))
                baseY = h * 0.78f
                perfectTolerance = max(8f, w * 0.018f)
                bgPaint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    Color.parseColor("#0F172A"),
                    Color.parseColor("#1E293B"),
                    Shader.TileMode.CLAMP
                )
                if (!initialized) {
                    resetGame()
                    initialized = true
                }
                startLoop()
            }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            if (initialized) startLoop()
        }

        fun startLoop() {
            if (running) return
            running = true
            lastFrameNanos = 0L
            postOnAnimation(frameRunnable)
        }

        fun stopLoop() {
            running = false
            removeCallbacks(frameRunnable)
        }

        private fun colorsForLevel(level: Int): Pair<Int, Int> {
            return palette[level % palette.size]
        }

        private fun resetGame() {
            blocks.clear()
            slices.clear()
            popRings.clear()
            score = 0
            combo = 0
            isGameOver = false
            cameraY = 0f
            targetCameraY = 0f
            feedbackText = ""
            feedbackAlpha = 0f
            updateScoreText()

            val startWidth = width * 0.56f
            val startLeft = (width - startWidth) / 2f
            val (top, bottom) = colorsForLevel(0)
            blocks.add(StackBlock(startLeft, startLeft + startWidth, 0, top, bottom))
            spawnNextBlock()
        }

        private fun spawnNextBlock() {
            val topBlock = blocks.last()
            val level = topBlock.level + 1
            val w = topBlock.width
            val (topColor, bottomColor) = colorsForLevel(level)
            val fromLeft = level % 2 == 1
            val left = if (fromLeft) -w * 0.25f else width - w * 0.75f
            direction = if (fromLeft) 1f else -1f
            speed = width * (0.48f + min(level * 0.022f, 0.55f))
            activeBlock = StackBlock(left, left + w, level, topColor, bottomColor)

            val desiredTopY = baseY - (level + 2) * blockHeight
            val minVisibleY = height * 0.42f
            targetCameraY = max(0f, minVisibleY - desiredTopY)
        }

        private fun dropActiveBlock() {
            val active = activeBlock ?: return
            val prev = blocks.last()
            val diff = active.left - prev.left

            if (abs(diff) <= perfectTolerance) {
                combo++
                val bonus = 10 + combo * 5
                score += bonus
                active.left = prev.left
                active.right = prev.right
                active.popScale = 1f
                blocks.add(active)
                val y = blockScreenY(active.level)
                popRings.add(
                    PopRing(
                        cx = (active.left + active.right) / 2f,
                        cy = y + blockHeight / 2f,
                        halfWidth = active.width / 2f
                    )
                )
                feedbackText = if (combo > 1) "PERFECT x$combo!" else "PERFECT!"
                feedbackAlpha = 1f
                updateScoreText("+$bonus")
                playTone(ToneGenerator.TONE_PROP_ACK, 90)
                spawnNextBlock()
                return
            }

            val overlapLeft = max(active.left, prev.left)
            val overlapRight = min(active.right, prev.right)
            val overlapWidth = overlapRight - overlapLeft

            if (overlapWidth <= 0f) {
                // Complete miss
                val y = blockWorldY(active.level)
                slices.add(
                    FallingSlice(
                        left = active.left,
                        right = active.right,
                        y = y,
                        vy = 0f,
                        vx = direction * width * 0.08f,
                        colorTop = active.colorTop,
                        colorBottom = active.colorBottom
                    )
                )
                activeBlock = null
                isGameOver = true
                playTone(ToneGenerator.TONE_SUP_ERROR, 260)
                onScore(gameKey, score)
                return
            }

            // Trim overhang into falling slice
            val y = blockWorldY(active.level)
            if (active.left < prev.left) {
                slices.add(
                    FallingSlice(
                        left = active.left,
                        right = prev.left,
                        y = y,
                        vy = 0f,
                        vx = -width * 0.12f,
                        colorTop = active.colorTop,
                        colorBottom = active.colorBottom
                    )
                )
            } else if (active.right > prev.right) {
                slices.add(
                    FallingSlice(
                        left = prev.right,
                        right = active.right,
                        y = y,
                        vy = 0f,
                        vx = width * 0.12f,
                        colorTop = active.colorTop,
                        colorBottom = active.colorBottom
                    )
                )
            }

            combo = 0
            score += 10
            active.left = overlapLeft
            active.right = overlapRight
            blocks.add(active)
            updateScoreText()
            playTone(ToneGenerator.TONE_PROP_BEEP, 55)
            spawnNextBlock()
        }

        private fun blockWorldY(level: Int): Float = baseY - (level + 1) * blockHeight

        private fun blockScreenY(level: Int): Float = blockWorldY(level) + cameraY

        private fun update(dt: Float) {
            cameraY += (targetCameraY - cameraY) * min(1f, dt * 6f)

            val active = activeBlock
            if (!isGameOver && active != null) {
                val dx = direction * speed * dt
                active.left += dx
                active.right += dx
                if (active.right >= width + active.width * 0.15f) {
                    direction = -1f
                } else if (active.left <= -active.width * 0.15f) {
                    direction = 1f
                }
            }

            for (block in blocks) {
                if (block.popScale > 0f) {
                    block.popScale = max(0f, block.popScale - dt * 3.5f)
                }
            }

            val gravity = height * 1.9f
            val sliceIt = slices.iterator()
            while (sliceIt.hasNext()) {
                val s = sliceIt.next()
                s.vy += gravity * dt
                s.y += s.vy * dt
                s.left += s.vx * dt
                s.right += s.vx * dt
                s.alpha = max(0f, s.alpha - dt * 0.9f)
                if (s.alpha <= 0f || s.y + cameraY > height + 100f) {
                    sliceIt.remove()
                }
            }

            val ringIt = popRings.iterator()
            while (ringIt.hasNext()) {
                val r = ringIt.next()
                r.expand += dt * 42f
                r.alpha = max(0f, r.alpha - dt * 2.2f)
                if (r.alpha <= 0f) ringIt.remove()
            }

            if (feedbackAlpha > 0f) {
                feedbackAlpha = max(0f, feedbackAlpha - dt * 1.4f)
            }
        }

        private fun drawBlock(canvas: Canvas, left: Float, top: Float, right: Float, height: Float, colorTop: Int, colorBottom: Int, alpha: Int = 255) {
            blockPaint.shader = LinearGradient(
                left, top, left, top + height,
                colorTop, colorBottom, Shader.TileMode.CLAMP
            )
            blockPaint.alpha = alpha
            rect.set(left, top, right, top + height - 2f)
            canvas.drawRoundRect(rect, 8f, 8f, blockPaint)

            highlightPaint.alpha = (60 * alpha) / 255
            canvas.drawRect(left + 6f, top + 3f, max(left + 6f, right - 6f), top + 7f, highlightPaint)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            for (b in blocks) {
                val y = blockScreenY(b.level)
                if (y > height + blockHeight || y + blockHeight < -blockHeight) continue
                val expand = b.popScale * 6f
                drawBlock(canvas, b.left - expand, y, b.right + expand, blockHeight, b.colorTop, b.colorBottom)
            }

            activeBlock?.let { a ->
                val y = blockScreenY(a.level)
                drawBlock(canvas, a.left, y, a.right, blockHeight, a.colorTop, a.colorBottom)
            }

            for (s in slices) {
                val y = s.y + cameraY
                drawBlock(
                    canvas,
                    s.left,
                    y,
                    s.right,
                    blockHeight,
                    s.colorTop,
                    s.colorBottom,
                    (s.alpha * 255).toInt()
                )
            }

            for (r in popRings) {
                ringPaint.alpha = (r.alpha * 220).toInt()
                rect.set(
                    r.cx - r.halfWidth - r.expand,
                    r.cy - blockHeight / 2f - r.expand * 0.4f,
                    r.cx + r.halfWidth + r.expand,
                    r.cy + blockHeight / 2f + r.expand * 0.4f
                )
                canvas.drawRoundRect(rect, 10f, 10f, ringPaint)
            }

            if (feedbackAlpha > 0f && feedbackText.isNotEmpty()) {
                textPaint.textSize = max(24f, width * 0.055f)
                textPaint.alpha = (feedbackAlpha * 255).toInt()
                canvas.drawText(feedbackText, width / 2f, height * 0.22f, textPaint)
                textPaint.alpha = 255
            }

            if (blocks.size == 1 && !isGameOver) {
                subTextPaint.textSize = max(14f, width * 0.036f)
                canvas.drawText("Tap anywhere to drop", width / 2f, height * 0.16f, subTextPaint)
            }

            if (isGameOver) {
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
                textPaint.textSize = max(30f, width * 0.08f)
                canvas.drawText("GAME OVER", width / 2f, height * 0.42f, textPaint)
                subTextPaint.textSize = max(18f, width * 0.048f)
                canvas.drawText("Score: $score", width / 2f, height * 0.49f, subTextPaint)
                subTextPaint.textSize = max(14f, width * 0.038f)
                canvas.drawText("Tap to play again", width / 2f, height * 0.56f, subTextPaint)
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN) {
                if (isGameOver) {
                    resetGame()
                } else {
                    dropActiveBlock()
                }
                return true
            }
            return super.onTouchEvent(event)
        }
    }
}

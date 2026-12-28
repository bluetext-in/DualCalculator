package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private data class GridPos(val row: Int, val col: Int)

private data class PopFx(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Int,
    var life: Float,
    val radius: Float
)

class BubblePopView(
    context: Context,
    private val gameKey: String = "bubble_pop",
    private val isSoundOn: () -> Boolean = { true },
    private val onScore: (String, Int) -> Unit = { _, _ -> }
) : LinearLayout(context) {

    private val toneGen: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (_: Throwable) {
        null
    }

    private val statusText: TextView
    private val gameCanvas: BubbleCanvasView

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.parseColor("#050714"))
        gravity = Gravity.CENTER_HORIZONTAL

        statusText = TextView(context).apply {
            setTextColor(Color.parseColor("#E0E7FF"))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(16, 12, 16, 8)
            text = "Score: 0  |  Drop in: 6"
        }
        addView(
            statusText,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )

        gameCanvas = BubbleCanvasView(context)
        addView(
            gameCanvas,
            LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        )

        val btnRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(8, 8, 8, 12)
        }

        fun makeBtn(label: String, onClick: () -> Unit): Button {
            return Button(context).apply {
                text = label
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#1B224A"))
                setOnClickListener { onClick() }
                val lp = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(6, 0, 6, 0)
                }
                layoutParams = lp
            }
        }

        btnRow.addView(makeBtn("Swap") { gameCanvas.swapColors() })
        btnRow.addView(makeBtn("Hint") { gameCanvas.showHint() })
        btnRow.addView(makeBtn("Shuffle") { gameCanvas.shuffleBoard() })
        btnRow.addView(makeBtn("Restart") { gameCanvas.restart() })

        addView(
            btnRow,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )
    }

    private fun playTone(tone: Int, durationMs: Int = 55) {
        if (!isSoundOn()) return
        try {
            toneGen?.startTone(tone, durationMs)
        } catch (_: Throwable) {
        }
    }

    override fun onDetachedFromWindow() {
        gameCanvas.stopLoop()
        try {
            toneGen?.release()
        } catch (_: Throwable) {
        }
        super.onDetachedFromWindow()
    }

    private inner class BubbleCanvasView(context: Context) : View(context) {

        private val fieldW = 360f
        private val fieldH = 520f
        private val rows = 14
        private val cols = 9
        private val loseRow = 12

        private val bubbleR = 18f
        private val bubbleD = bubbleR * 2f
        private val rowH = (bubbleD * sqrt(3.0) / 2.0).toFloat()
        private val padX = (fieldW - (cols * bubbleD + bubbleR)) / 2f
        private val padY = 16f

        private val cannonX = 180f
        private val cannonY = 474f
        private val shotSpeed = 800f
        private val shotsPerDrop = 6

        private val palette = intArrayOf(
            Color.parseColor("#FF4D6D"), // 0: circle
            Color.parseColor("#00B4D8"), // 1: square
            Color.parseColor("#06D6A0"), // 2: triangle
            Color.parseColor("#FFD166"), // 3: diamond
            Color.parseColor("#9B5DE5"), // 4: +
            Color.parseColor("#FF8C42")  // 5: X
        )

        private val grid = Array(rows) { IntArray(cols) { -1 } }
        private val particles = mutableListOf<PopFx>()

        private var curColor = 0
        private var nextColor = 1
        private var aimAngle = (-PI / 2.0).toFloat()
        private var isAiming = false

        private var flying = false
        private var flyX = cannonX
        private var flyY = cannonY
        private var flyVx = 0f
        private var flyVy = 0f
        private var flyColor = 0

        private var score = 0
        private var shotsUntilDrop = shotsPerDrop
        private var gameOver = false
        private var hintTarget: GridPos? = null
        private var hintTimer = 0f

        private var scale = 1f
        private var offsetX = 0f
        private var offsetY = 0f

        private var running = true
        private var lastTimeNs = 0L

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#070A1F")
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A356E")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        private val loseLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#88FF4D6D")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
        }
        private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val bubbleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#44FFFFFF")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        private val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#99E0E7FF")
            style = Paint.Style.FILL
        }
        private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF00F5D4")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        private val cannonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B4782")
            style = Paint.Style.FILL
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 24f
        }
        private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B8C1EC")
            textAlign = Paint.Align.CENTER
            textSize = 14f
        }
        private val tmpPath = Path()
        private val tmpRect = RectF()

        private val ticker = object : Runnable {
            override fun run() {
                if (!running) return
                val now = System.nanoTime()
                val dt = if (lastTimeNs == 0L) 0.016f else ((now - lastTimeNs) / 1_000_000_000f).coerceAtMost(0.05f)
                lastTimeNs = now
                update(dt)
                invalidate()
                postOnAnimation(this)
            }
        }

        init {
            restart()
            postOnAnimation(ticker)
        }

        fun stopLoop() {
            running = false
            removeCallbacks(ticker)
        }

        fun restart() {
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    grid[r][c] = -1
                }
            }
            for (r in 0 until 5) {
                for (c in 0 until cols) {
                    grid[r][c] = Random.nextInt(palette.size)
                }
            }
            particles.clear()
            score = 0
            shotsUntilDrop = shotsPerDrop
            flying = false
            isAiming = false
            gameOver = false
            hintTarget = null
            hintTimer = 0f
            curColor = pickAvailableColor()
            nextColor = pickAvailableColor()
            aimAngle = (-PI / 2.0).toFloat()
            updateStatus()
            invalidate()
        }

        fun swapColors() {
            if (gameOver || flying) return
            val tmp = curColor
            curColor = nextColor
            nextColor = tmp
            hintTarget = null
            playTone(ToneGenerator.TONE_PROP_BEEP, 35)
            invalidate()
        }

        fun showHint() {
            if (gameOver || flying) return
            var best: GridPos? = null
            var bestScore = -1
            for (r in 0 until loseRow) {
                for (c in 0 until cols) {
                    if (grid[r][c] != -1) continue
                    val neighbors = getNeighbors(r, c)
                    val touchesFilled = r == 0 || neighbors.any { grid[it.row][it.col] != -1 }
                    if (!touchesFilled) continue
                    val sameCount = neighbors.count { grid[it.row][it.col] == curColor }
                    val scoreVal = sameCount * 10 + (rows - r)
                    if (scoreVal > bestScore) {
                        bestScore = scoreVal
                        best = GridPos(r, c)
                    }
                }
            }
            hintTarget = best
            hintTimer = 2.5f
            if (best != null) {
                val (tx, ty) = cellCenter(best.row, best.col)
                val angle = atan2(ty - cannonY, tx - cannonX)
                aimAngle = clampAim(angle)
                playTone(ToneGenerator.TONE_PROP_ACK, 40)
            }
            invalidate()
        }

        fun shuffleBoard() {
            if (gameOver || flying) return
            val occupied = mutableListOf<GridPos>()
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (grid[r][c] != -1) occupied.add(GridPos(r, c))
                }
            }
            if (occupied.isEmpty()) return
            for (pos in occupied) {
                grid[pos.row][pos.col] = Random.nextInt(palette.size)
            }
            hintTarget = null
            curColor = pickAvailableColor()
            nextColor = pickAvailableColor()
            playTone(ToneGenerator.TONE_PROP_BEEP2, 50)
            invalidate()
        }

        private fun updateStatus() {
            statusText.text = if (gameOver) {
                "Game Over  |  Score: $score"
            } else {
                "Score: $score  |  Drop in: $shotsUntilDrop"
            }
        }

        private fun pickAvailableColor(): Int {
            val present = mutableSetOf<Int>()
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val v = grid[r][c]
                    if (v >= 0) present.add(v)
                }
            }
            return if (present.isNotEmpty()) present.random() else Random.nextInt(palette.size)
        }

        private fun cellCenter(row: Int, col: Int): Pair<Float, Float> {
            val offset = if (row % 2 == 1) bubbleR else 0f
            val x = padX + bubbleR + col * bubbleD + offset
            val y = padY + bubbleR + row * rowH
            return x to y
        }

        private fun getNeighbors(row: Int, col: Int): List<GridPos> {
            val isOdd = row % 2 == 1
            val deltas = if (isOdd) {
                arrayOf(
                    0 to -1, 0 to 1,
                    -1 to 0, -1 to 1,
                    1 to 0, 1 to 1
                )
            } else {
                arrayOf(
                    0 to -1, 0 to 1,
                    -1 to -1, -1 to 0,
                    1 to -1, 1 to 0
                )
            }
            val result = ArrayList<GridPos>(6)
            for ((dr, dc) in deltas) {
                val nr = row + dr
                val nc = col + dc
                if (nr in 0 until rows && nc in 0 until cols) {
                    result.add(GridPos(nr, nc))
                }
            }
            return result
        }

        private fun clampAim(angle: Float): Float {
            val minA = (-PI + 0.21).toFloat()
            val maxA = (-0.21).toFloat()
            var a = angle
            if (a > 0f) {
                a = if (a > PI / 2) minA else maxA
            }
            return a.coerceIn(minA, maxA)
        }

        private fun update(dt: Float) {
            if (hintTimer > 0f) {
                hintTimer -= dt
                if (hintTimer <= 0f) hintTarget = null
            }

            val it = particles.iterator()
            while (it.hasNext()) {
                val p = it.next()
                p.life -= dt
                if (p.life <= 0f) {
                    it.remove()
                } else {
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.vy += 420f * dt
                }
            }

            if (!flying || gameOver) return

            val steps = 8
            val subDt = dt / steps
            for (s in 0 until steps) {
                flyX += flyVx * subDt
                flyY += flyVy * subDt

                if (flyX - bubbleR <= 0f) {
                    flyX = bubbleR
                    flyVx = abs(flyVx)
                    playTone(ToneGenerator.TONE_PROP_BEEP, 20)
                } else if (flyX + bubbleR >= fieldW) {
                    flyX = fieldW - bubbleR
                    flyVx = -abs(flyVx)
                    playTone(ToneGenerator.TONE_PROP_BEEP, 20)
                }

                if (flyY - bubbleR <= padY || hitsAnyBubble(flyX, flyY)) {
                    snapAndResolve()
                    break
                }
            }
        }

        private fun hitsAnyBubble(x: Float, y: Float): Boolean {
            val hitDist = bubbleD * 0.88f
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (grid[r][c] == -1) continue
                    val (cx, cy) = cellCenter(r, c)
                    if (hypot(x - cx, y - cy) <= hitDist) {
                        return true
                    }
                }
            }
            return false
        }

        private fun snapAndResolve() {
            flying = false
            var bestR = 0
            var bestC = 0
            var bestDist = Float.MAX_VALUE
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (grid[r][c] != -1) continue
                    val (cx, cy) = cellCenter(r, c)
                    val d = hypot(flyX - cx, flyY - cy)
                    if (d < bestDist) {
                        bestDist = d
                        bestR = r
                        bestC = c
                    }
                }
            }
            grid[bestR][bestC] = flyColor
            hintTarget = null

            val cluster = findCluster(bestR, bestC, flyColor)
            var gained = 0
            if (cluster.size >= 3) {
                for (pos in cluster) {
                    val (cx, cy) = cellCenter(pos.row, pos.col)
                    spawnPopFx(cx, cy, palette[flyColor])
                    grid[pos.row][pos.col] = -1
                    gained += 10
                }
                val floating = findFloatingBubbles()
                for (pos in floating) {
                    val colorIdx = grid[pos.row][pos.col]
                    val (cx, cy) = cellCenter(pos.row, pos.col)
                    spawnPopFx(cx, cy, palette[colorIdx], drop = true)
                    grid[pos.row][pos.col] = -1
                    gained += 20
                }
                playTone(ToneGenerator.TONE_PROP_ACK, 70)
            } else {
                playTone(ToneGenerator.TONE_PROP_BEEP, 30)
            }

            if (gained > 0) {
                score += gained
                onScore(gameKey, score)
            }

            shotsUntilDrop--
            if (shotsUntilDrop <= 0) {
                shotsUntilDrop = shotsPerDrop
                dropCeiling()
            }

            if (checkGameOver()) {
                gameOver = true
                playTone(ToneGenerator.TONE_SUP_ERROR, 180)
            } else {
                curColor = nextColor
                nextColor = pickAvailableColor()
            }
            updateStatus()
        }

        private fun findCluster(startR: Int, startC: Int, color: Int): List<GridPos> {
            val visited = HashSet<GridPos>()
            val queue = ArrayDeque<GridPos>()
            val start = GridPos(startR, startC)
            queue.add(start)
            visited.add(start)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                for (n in getNeighbors(cur.row, cur.col)) {
                    if (n !in visited && grid[n.row][n.col] == color) {
                        visited.add(n)
                        queue.add(n)
                    }
                }
            }
            return visited.toList()
        }

        private fun findFloatingBubbles(): List<GridPos> {
            val anchored = HashSet<GridPos>()
            val queue = ArrayDeque<GridPos>()
            for (c in 0 until cols) {
                if (grid[0][c] != -1) {
                    val p = GridPos(0, c)
                    anchored.add(p)
                    queue.add(p)
                }
            }
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                for (n in getNeighbors(cur.row, cur.col)) {
                    if (n !in anchored && grid[n.row][n.col] != -1) {
                        anchored.add(n)
                        queue.add(n)
                    }
                }
            }
            val floating = mutableListOf<GridPos>()
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (grid[r][c] != -1 && GridPos(r, c) !in anchored) {
                        floating.add(GridPos(r, c))
                    }
                }
            }
            return floating
        }

        private fun dropCeiling() {
            for (r in rows - 1 downTo 1) {
                for (c in 0 until cols) {
                    grid[r][c] = grid[r - 1][c]
                }
            }
            for (c in 0 until cols) {
                grid[0][c] = Random.nextInt(palette.size)
            }
            playTone(ToneGenerator.TONE_PROP_NACK, 65)
        }

        private fun checkGameOver(): Boolean {
            for (r in loseRow until rows) {
                for (c in 0 until cols) {
                    if (grid[r][c] != -1) return true
                }
            }
            return false
        }

        private fun spawnPopFx(x: Float, y: Float, color: Int, drop: Boolean = false) {
            val count = if (drop) 4 else 5
            for (i in 0 until count) {
                val ang = Random.nextFloat() * (2f * PI.toFloat())
                val spd = if (drop) 40f + Random.nextFloat() * 70f else 80f + Random.nextFloat() * 110f
                particles.add(
                    PopFx(
                        x = x,
                        y = y,
                        vx = cos(ang) * spd,
                        vy = sin(ang) * spd - if (drop) 20f else 60f,
                        color = color,
                        life = 0.45f + Random.nextFloat() * 0.25f,
                        radius = if (drop) 6f else 4f
                    )
                )
            }
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (gameOver || flying) return true
            val lx = (event.x - offsetX) / scale
            val ly = (event.y - offsetY) / scale

            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    isAiming = true
                    aimAngle = clampAim(atan2(ly - cannonY, lx - cannonX))
                    invalidate()
                }
                MotionEvent.ACTION_UP -> {
                    isAiming = false
                    aimAngle = clampAim(atan2(ly - cannonY, lx - cannonX))
                    flyX = cannonX
                    flyY = cannonY
                    flyVx = cos(aimAngle) * shotSpeed
                    flyVy = sin(aimAngle) * shotSpeed
                    flyColor = curColor
                    flying = true
                    playTone(ToneGenerator.TONE_PROP_BEEP, 30)
                    invalidate()
                }
                MotionEvent.ACTION_CANCEL -> {
                    isAiming = false
                    invalidate()
                }
            }
            return true
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val vw = width.toFloat()
            val vh = height.toFloat()
            if (vw <= 0f || vh <= 0f) return

            scale = minOf(vw / fieldW, vh / fieldH)
            offsetX = (vw - fieldW * scale) / 2f
            offsetY = (vh - fieldH * scale) / 2f

            canvas.save()
            canvas.translate(offsetX, offsetY)
            canvas.scale(scale, scale)

            // Field background & border
            canvas.drawRect(0f, 0f, fieldW, fieldH, bgPaint)
            canvas.drawRect(0f, 0f, fieldW, fieldH, borderPaint)

            // Lose threshold line
            val loseY = padY + loseRow * rowH
            canvas.drawLine(0f, loseY, fieldW, loseY, loseLinePaint)

            // Aim guide
            if (!gameOver && !flying) {
                drawAimGuide(canvas)
            }

            // Hint highlight
            hintTarget?.let { h ->
                val (hx, hy) = cellCenter(h.row, h.col)
                canvas.drawCircle(hx, hy, bubbleR + 2f, hintPaint)
            }

            // Bubbles
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val colorIdx = grid[r][c]
                    if (colorIdx < 0) continue
                    val (cx, cy) = cellCenter(r, c)
                    drawBubble(canvas, cx, cy, bubbleR - 1f, colorIdx)
                }
            }

            // Flying bubble
            if (flying) {
                drawBubble(canvas, flyX, flyY, bubbleR - 1f, flyColor)
            }

            // Particles
            for (p in particles) {
                bubblePaint.color = p.color
                bubblePaint.alpha = (p.life / 0.7f * 255f).roundToInt().coerceIn(0, 255)
                canvas.drawCircle(p.x, p.y, p.radius, bubblePaint)
            }
            bubblePaint.alpha = 255

            // Cannon base & barrel
            canvas.save()
            canvas.translate(cannonX, cannonY)
            canvas.rotate((aimAngle * 180f / PI.toFloat()) + 90f)
            tmpRect.set(-10f, -34f, 10f, 6f)
            canvas.drawRoundRect(tmpRect, 6f, 6f, cannonPaint)
            canvas.restore()

            canvas.drawCircle(cannonX, cannonY, 22f, cannonPaint)
            drawBubble(canvas, cannonX, cannonY, bubbleR - 2f, curColor)

            // Next bubble preview
            drawBubble(canvas, 54f, 478f, 12f, nextColor)
            subTextPaint.textSize = 11f
            canvas.drawText("NEXT", 54f, 508f, subTextPaint)

            if (gameOver) {
                bgPaint.color = Color.parseColor("#CC050714")
                canvas.drawRect(0f, 0f, fieldW, fieldH, bgPaint)
                bgPaint.color = Color.parseColor("#070A1F")
                canvas.drawText("GAME OVER", fieldW / 2f, fieldH / 2f - 12f, textPaint)
                subTextPaint.textSize = 14f
                canvas.drawText("Score: $score", fieldW / 2f, fieldH / 2f + 18f, subTextPaint)
            }

            canvas.restore()
        }

        private fun drawAimGuide(canvas: Canvas) {
            var gx = cannonX
            var gy = cannonY
            var gvx = cos(aimAngle)
            var gvy = sin(aimAngle)
            val step = 6f
            var dist = 0f
            var nextDot = 24f

            while (dist < 480f) {
                gx += gvx * step
                gy += gvy * step
                dist += step

                if (gx - bubbleR <= 0f) {
                    gx = bubbleR
                    gvx = abs(gvx)
                } else if (gx + bubbleR >= fieldW) {
                    gx = fieldW - bubbleR
                    gvx = -abs(gvx)
                }

                if (gy - bubbleR <= padY || hitsAnyBubble(gx, gy)) {
                    canvas.drawCircle(gx, gy, 3.5f, guidePaint)
                    break
                }

                if (dist >= nextDot) {
                    canvas.drawCircle(gx, gy, if (isAiming) 3f else 2.2f, guidePaint)
                    nextDot += 16f
                }
            }
        }

        private fun drawBubble(canvas: Canvas, cx: Float, cy: Float, r: Float, colorIdx: Int) {
            bubblePaint.color = palette[colorIdx % palette.size]
            canvas.drawCircle(cx, cy, r, bubblePaint)
            canvas.drawCircle(cx, cy, r, bubbleStrokePaint)

            val s = r * 0.42f
            when (colorIdx % 6) {
                0 -> { // circle
                    canvas.drawCircle(cx, cy, s, symbolPaint)
                }
                1 -> { // square
                    canvas.drawRect(cx - s, cy - s, cx + s, cy + s, symbolPaint)
                }
                2 -> { // triangle
                    tmpPath.reset()
                    tmpPath.moveTo(cx, cy - s)
                    tmpPath.lineTo(cx + s, cy + s * 0.85f)
                    tmpPath.lineTo(cx - s, cy + s * 0.85f)
                    tmpPath.close()
                    canvas.drawPath(tmpPath, symbolPaint)
                }
                3 -> { // diamond
                    tmpPath.reset()
                    tmpPath.moveTo(cx, cy - s * 1.1f)
                    tmpPath.lineTo(cx + s, cy)
                    tmpPath.lineTo(cx, cy + s * 1.1f)
                    tmpPath.lineTo(cx - s, cy)
                    tmpPath.close()
                    canvas.drawPath(tmpPath, symbolPaint)
                }
                4 -> { // +
                    canvas.drawLine(cx - s, cy, cx + s, cy, symbolPaint)
                    canvas.drawLine(cx, cy - s, cx, cy + s, symbolPaint)
                }
                5 -> { // X
                    val d = s * 0.85f
                    canvas.drawLine(cx - d, cy - d, cx + d, cy + d, symbolPaint)
                    canvas.drawLine(cx + d, cy - d, cx - d, cy + d, symbolPaint)
                }
            }
        }
    }
}

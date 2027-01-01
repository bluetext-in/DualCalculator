package `in`.bluetext.dualcalculator.games
import android.content.Context
import android.graphics.*
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import `in`.bluetext.dualcalculator.games.core.*
import kotlin.math.*
class FlappySkyView(
    context: Context,
    internal val gameKey: String = "flappy_sky",
    internal val isSoundOn: () -> Boolean = { true },
    internal val onScore: (String, Int) -> Unit = { _, _ -> },
    internal val gameContext: GameContext? = null
) : LinearLayout(context), PausableGame, GameSession {
    internal val juice = (gameContext?.juice as? GameJuice) ?: GameJuice()
    internal var onEndCallback: ((EndSummary) -> Unit)? = null
    internal var currentLevelId = 1
    internal enum class GameState { READY, PLAYING, GAME_OVER }
    internal val gameCanvas = FlappyCanvasView(context)
    internal var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (_: Exception) {
        null
    }
    init {
        orientation = VERTICAL
        addView(
            gameCanvas,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )
    }
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        gameCanvas.stopLoop()
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
            // Ignore release errors.
        }
        toneGenerator = null
    }
    override fun pauseGame() { gameCanvas.stopLoop() }
    override fun resumeGame() { gameCanvas.lastFrameNanos = 0L; gameCanvas.startLoop() }
    override fun start() { gameCanvas.startGame() }
    override fun pause() = pauseGame()
    override fun resume() = resumeGame()
    override fun restart() { gameCanvas.resetWorld(); gameCanvas.startGame() }
    override fun dispose() { gameCanvas.stopLoop() }
    override fun saveState(): String = FlappyWorlds.saveJson(this)
    override fun restoreState(state: String) = FlappyWorlds.restoreJson(this, state)
    internal inner class FlappyCanvasView(context: Context) : View(context) {
        internal val viewport = GameViewport(1080f, 1920f)
        init {
            ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                viewport.updateInsets(bars.left, bars.top, bars.right, bars.bottom); insets
            }
        }
        internal val paints = FlappyPaints()
        internal val skyPaint get() = paints.skyPaint
        internal val groundPaint get() = paints.groundPaint
        internal val groundStripePaint get() = paints.groundStripePaint
        internal val dirtPaint get() = paints.dirtPaint
        internal val scorePaint get() = paints.scorePaint
        internal val titlePaint get() = paints.titlePaint
        internal val subtitlePaint get() = paints.subtitlePaint
        internal val ctaPaint get() = paints.ctaPaint
        internal val pipePaint get() = paints.pipePaint
        internal val pipeDarkPaint get() = paints.pipeDarkPaint
        internal val pipeLightPaint get() = paints.pipeLightPaint
        internal val cloudPaint get() = paints.cloudPaint
        internal val pipes = ArcadePool(6) { Pipe() }
        internal val clouds = ArcadePool(5) { Cloud() }
        internal val tempRect = RectF()
        internal var state = GameState.READY
        internal var score = 0
        internal var runScore = 0
        internal var bestScore = 0
        internal var birdX = 0f
        internal var birdY = 0f
        internal var previousBirdY = 0f
        internal var previousWingPhase = 0f
        internal var flapSquash = 0f
        internal var blinkTimer = 2f
        internal var birdVelocity = 0f
        internal var birdRadius = 24f
        internal var wingPhase = 0f
        internal var groundOffset = 0f
        internal var worldScroll = 0f
        internal var appliedWorldId = -1
        internal var groundHeight = 80f
        internal var pipeWidth = 100f
        internal var pipeSpacing = 420f
        internal var pipeSpeed = 5.5f
        internal var basePipeSpeed = 410f
        internal var speedTier = 0
        internal var activeWorldId = 1
        internal var activePower = 0
        internal var shieldCharges = 0
        internal var boostTimer = 0f
        internal var slowTimer = 0f
        internal var nearMissCooldown = 0f
        internal var powerupsCollected = 0
        internal var recoveryInputs = 0
        internal var gravity = 0.62f
        internal var flapImpulse = -12.5f
        internal var timeSeconds = 0f
        internal var lastFrameNanos = 0L
        internal val fixedClock = FixedStepClock()
        internal var renderBirdY = 0f
        internal val fixedStep = FrameStep { step ->
            previousBirdY = birdY
            previousWingPhase = wingPhase
            for (i in 0 until pipes.size) {
                pipes[i].previousX = pipes[i].x
                pipes[i].previousGap = pipes[i].gapTop
            }
            update(step)
        }
        internal fun drawFlightStatus(canvas: Canvas,p: Paint) =
            this.flappycanvasview_drawFlightStatus(canvas, p)
        internal fun flap() = this@FlappySkyView.flappycanvasview_flap(this)
        internal var isRunning = false
        internal var scoreReported = false
        internal val frameRunnable = object : Runnable {
            override fun run() {
                if (!isRunning) return
                val now = System.nanoTime()
                val dt = if (lastFrameNanos == 0L) {
                    1f / 60f
                } else {
                    ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                }
                lastFrameNanos = now
                fixedClock.advance(dt,fixedStep)
                invalidate()
                if (isRunning) postOnAnimation(this)
            }
        }
        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            if (onEndCallback == null) startLoop()
        }
        override fun onDetachedFromWindow() {
            super.onDetachedFromWindow()
            stopLoop()
        }
        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { super.onSizeChanged(w, h, oldw, oldh); this@FlappySkyView.flappycanvasview_onSizeChangedImpl(this, w, h, oldw, oldh) }
        internal fun initClouds(w: Int, h: Int) = this@FlappySkyView.flappycanvasview_initClouds(this, w, h)
        internal fun resetWorld() = this@FlappySkyView.flappycanvasview_resetWorld(this)
        internal fun startGame() = this@FlappySkyView.flappycanvasview_startGame(this)
        internal fun spawnPipe(startX: Float) = this@FlappySkyView.flappycanvasview_spawnPipe(this, startX)
        internal fun startLoop() = this@FlappySkyView.flappycanvasview_startLoop(this)
        internal fun stopLoop() = this@FlappySkyView.flappycanvasview_stopLoop(this)
        internal fun update(dt: Float) = this@FlappySkyView.flappycanvasview_update(this, dt)
        internal fun collidesWithPipe(pipe: Pipe): Boolean = this@FlappySkyView.flappycanvasview_collidesWithPipe(this, pipe)
        internal fun triggerGameOver(cleared: Boolean = false) =
            this@FlappySkyView.flappycanvasview_triggerGameOver(this, cleared)
        internal fun renderInterpolation() = fixedClock.interpolation
        internal fun collect(type: Int, x: Float, y: Float) = this@FlappySkyView.flappycanvasview_collect(this,type,x,y)
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.action == MotionEvent.ACTION_DOWN) {
                performClick()
                when (state) {
                    GameState.READY -> startGame()
                    GameState.PLAYING -> {
                        flap()
                    }
                    GameState.GAME_OVER -> startGame()
                }
                return true
            }
            return super.onTouchEvent(event)
        }
        override fun performClick(): Boolean {
            return super.performClick()
        }
        override fun onDraw(canvas: Canvas) { super.onDraw(canvas); this@FlappySkyView.flappycanvasview_onDrawImpl(this, canvas) }
        internal fun drawCloud(canvas: Canvas, cloud: Cloud) = this@FlappySkyView.flappycanvasview_drawCloud(this, canvas, cloud)
        internal fun drawPipe(canvas: Canvas, pipe: Pipe, playableH: Float) = this@FlappySkyView.flappycanvasview_drawPipe(this, canvas, pipe, playableH)
        internal fun drawBird(canvas: Canvas) = this@FlappySkyView.flappycanvasview_drawBird(this, canvas)
        internal fun drawOverlayCard(canvas: Canvas,
            w: Float,
            h: Float,
            title: String,
            subtitle: String,
            cta: String) = this@FlappySkyView.flappycanvasview_drawOverlayCard(this, canvas, w, h, title, subtitle, cta)
    }
}

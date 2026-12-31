package `in`.bluetext.dualcalculator.games.ui

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.util.LruCache
import android.view.View
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import `in`.bluetext.dualcalculator.GameDef
import kotlinx.coroutines.*

/** One software-rendered illustration per title/size. Only the light sweep moves. */
internal class GameCoverArt(ctx: Context, private val game: GameDef, private val sweep: Boolean = false) : View(ctx) {
    private val frame = Rect()
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val gleam = Paint()
    private val matrix = Matrix()
    private var picture: Bitmap? = null
    private var job: Job? = null
    private var visible = false
    private var epoch = 0L

    init {
        background = GameTheme.surface(ctx,GameTheme.Panel,GameTheme.Border)
        clipToOutline = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        frame.set(0,0,w,h)
        if (w <= 0 || h <= 0) return
        gleam.shader = LinearGradient(0f,0f,w*.42f,h*.15f,
            intArrayOf(0,0x22ffffff,0),null,Shader.TileMode.CLAMP)
        if (isAttachedToWindow) load()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        visible = isVisible
        if (visible) invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (width > 0 && height > 0) load()
    }
    override fun onDetachedFromWindow() {
        job?.cancel()
        picture = null
        super.onDetachedFromWindow()
    }

    private fun load() {
        job?.cancel()
        val w = minOf(width, 960)
        val h = (height * w.toFloat() / width).toInt().coerceIn(1,720)
        val key = "${game.id}:$w:$h"
        picture = cache.get(key)
        if (picture != null) { invalidate(); return }
        val owner = checkNotNull(findViewTreeLifecycleOwner())
        job = owner.lifecycleScope.launch {
            picture = withContext(renderer) {
                cache.get(key) ?: paintCover(w,h,game).also { cache.put(key,it) }
            }
            epoch = SystemClock.uptimeMillis()
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val image = picture ?: return
        canvas.drawBitmap(image,null,frame,ink)
        if (visible && (sweep || isSelected)) {
            val progress = ((SystemClock.uptimeMillis() - epoch) % 6000) / 1600f
            if (progress < 1f) {
                matrix.setTranslate((progress * 1.7f - .55f) * width,0f)
                gleam.shader.setLocalMatrix(matrix)
                canvas.drawRect(frame,gleam)
                postInvalidateOnAnimation()
            } else postInvalidateDelayed(((3.75f-progress)*1600).toLong().coerceAtLeast(16L))
        }
    }

    companion object {
        private val renderer = Dispatchers.Default.limitedParallelism(2)
        private val cache = object : LruCache<String,Bitmap>(16 * 1024 * 1024) {
            override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
        }
    }
}

private fun paintCover(w: Int, h: Int, game: GameDef): Bitmap {
    val bmp = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val key = game.id.hashCode()
    val accent = GameTheme.accent(game.category)
    val sky = GameTheme.mix(game.primary,accent,.3f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(0f,0f,w.toFloat(),h.toFloat(),
        intArrayOf(GameTheme.mix(sky,GameTheme.Night,.34f),game.secondary,GameTheme.Deep),null,Shader.TileMode.CLAMP)
    c.drawPaint(paint)
    val s = minOf(w/320f,h/200f)
    c.save()
    c.translate(w/2f,h/2f)
    c.scale(s,s)
    val brush = CoverBrush(c,accent)
    brush.halo(-40f,-30f,170f,accent)
    val rng = kotlin.random.Random(key)
    for (i in 0..78) {
        brush.dot(rng.nextFloat()*560-280,rng.nextFloat()*240-120,
            rng.nextFloat()*1.65f+.25f,0x50ffffff)
    }
    c.save()
    c.rotate(-22f)
    for (i in 0..5) {
        brush.line(-390f,-100f+i*42,390f,-100f+i*42,if (i % 2 == 0) 2f else 10f,0x0cffffff)
    }
    c.restore()
    brush.motif(game.engine)
    c.restore()
    paint.shader = RadialGradient(w*.5f,h*.44f,maxOf(w,h)*.64f,
        intArrayOf(0,0x0905070d,0xa005070d.toInt()),floatArrayOf(0f,.55f,1f),Shader.TileMode.CLAMP)
    c.drawPaint(paint)
    return bmp
}

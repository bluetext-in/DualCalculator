package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Matrix
import android.graphics.RectF

internal class FlappyPaints {
    val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val groundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#86EFAC") }
    val groundStripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4ADE80") }
    val dirtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D6A77A") }
    val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(225, 255, 255, 255) }
    val cloudShadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x28778bb5.toInt() }
    val cloudGlintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xaaffffff.toInt() }
    val pipePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22C55E") }
    val pipeDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#16A34A") }
    val pipeLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4ADE80") }
    val pipeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#14532D"); style = Paint.Style.STROKE; strokeWidth = 3f
    }
    val pipeRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2f; color = 0xcaffffff.toInt()
    }
    val pipeSheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val pipeWearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1740180a }
    val pipMatrix = Matrix()
    val birdBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FACC15") }
    val birdShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44000718 }
    val birdBellyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF08A") }
    val birdWingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EAB308") }
    val birdOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#713F12"); style = Paint.Style.STROKE; strokeWidth = 3f
    }
    val birdSpecularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xcaffffec.toInt() }
    val featherPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; strokeWidth = 4f; strokeCap = Paint.Cap.ROUND; alpha = 138
    }
    val birdBeakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F97316") }
    val eyeWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    val eyePupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
    val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(6f, 0f, 3f, Color.argb(140, 15, 23, 42))
    }
    val overlayBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 15, 23, 42) }
    val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 255, 255, 255) }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A"); textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#334155"); textAlign = Paint.Align.CENTER
    }
    val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0284C7"); textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val gradePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.TRANSPARENT }
    val fogPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val sunGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val skyTopShade = Paint(Paint.ANTI_ALIAS_FLAG)
    val shadows = arrayOfNulls<android.graphics.Bitmap>(3)
    val digits = ArcadeDigits()
    var birdSkin = -1
    val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign=Paint.Align.CENTER;typeface=Typeface.create("sans-serif-black",Typeface.NORMAL)
    }
    val groundSheen = Paint(Paint.ANTI_ALIAS_FLAG)
    val powerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; strokeWidth = 5f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val powerGlowColors = intArrayOf(0xff69e5ff.toInt(), 0xffffdc73.toInt(), 0xffcb8cff.toInt())
    private val powerGlowMatrices = Array(3) { Matrix() }
    private val powerGlowShaders = Array(3) { index ->
        RadialGradient(0f, 0f, 27f,
            intArrayOf(Color.WHITE, powerGlowColors[index], powerGlowColors[index]),
            null, Shader.TileMode.CLAMP)
    }

    fun setPowerGlow(type: Int, x: Float, y: Float) {
        val index = (type - 1).coerceIn(0, powerGlowShaders.lastIndex)
        powerGlowMatrices[index].setTranslate(x - 5f, y - 6f)
        powerGlowShaders[index].setLocalMatrix(powerGlowMatrices[index])
        powerPaint.shader = powerGlowShaders[index]
    }

    fun applySkin(id: String) {
        val key = when (id) { "bird_phoenix" -> 1; "bird_mint" -> 2; else -> 0 }
        if (key == birdSkin) return
        birdSkin = key
        val base = when (key) { 1 -> 0xffe84e56.toInt(); 2 -> 0xff2dd4bf.toInt(); else -> 0xfffacc15.toInt() }
        val belly = when (key) { 1 -> 0xffffcc93.toInt(); 2 -> 0xffd8fff5.toInt(); else -> 0xfffef5a6.toInt() }
        val wing = when (key) { 1 -> 0xffb82c51.toInt(); 2 -> 0xff0f8179.toInt(); else -> 0xffe4a80a.toInt() }
        birdBodyPaint.color = base
        birdBodyPaint.shader = RadialGradient(-18f,-23f,90f,
            intArrayOf(0xfff9e2a4.toInt(),base,0xff614532.toInt()),null,Shader.TileMode.CLAMP)
        birdBellyPaint.color = belly
        birdBellyPaint.shader = LinearGradient(0f,0f,42f,46f,Color.WHITE,belly,Shader.TileMode.CLAMP)
        birdWingPaint.color = wing
        birdWingPaint.shader = LinearGradient(-35f,-20f,8f,35f,Color.WHITE,wing,Shader.TileMode.CLAMP)
    }

    fun applyWorld(world: FlappyWorld) {
        groundSheen.shader=LinearGradient(0f,0f,0f,34f,0x48ffffff,0x00ffffff,Shader.TileMode.CLAMP)
        fogPaint.shader=LinearGradient(0f,0f,0f,1920f,0x00d6f4ff,0x00d6f4ff,Shader.TileMode.CLAMP)
        val top=world.pipeLight
        pipePaint.shader=LinearGradient(0f,0f,175f,0f,
            intArrayOf(top,world.pipeMain,world.pipeMain,world.pipeDark,world.pipeDark),floatArrayOf(0f,.13f,.52f,.84f,1f),Shader.TileMode.CLAMP)
        pipeSheenPaint.shader=LinearGradient(0f,0f,0f,48f,intArrayOf(0x47ffffff,0x00ffffff,0x15ffffff),null,Shader.TileMode.CLAMP)
        birdOutlinePaint.color=if (world.id>=3) 0xff172540.toInt() else 0xff70442b.toInt()
    }
}

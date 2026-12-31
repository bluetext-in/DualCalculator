package `in`.bluetext.dualcalculator.games

import android.graphics.Color
import android.view.MotionEvent
import kotlin.math.atan2
import kotlin.math.hypot

internal fun createBallRunZones(): List<BallRunView.ZonePalette> = listOf(
    BallRunView.ZonePalette(
        "Neon Dusk", Color.parseColor("#160B2E"), Color.parseColor("#541C68"), Color.parseColor("#F97352"),
        Color.parseColor("#FFE169"), Color.parseColor("#FF4D8D"), Color.parseColor("#2A1B4E"),
        Color.parseColor("#3D286B"), Color.parseColor("#00F5FF"), Color.parseColor("#FF5CA8")
    ),
    BallRunView.ZonePalette(
        "Glacier", Color.parseColor("#081B2E"), Color.parseColor("#14496E"), Color.parseColor("#7CE8FF"),
        Color.parseColor("#E8FCFF"), Color.parseColor("#38BDF8"), Color.parseColor("#14314A"),
        Color.parseColor("#1E4566"), Color.parseColor("#7DD3FC"), Color.parseColor("#38BDF8")
    ),
    BallRunView.ZonePalette(
        "Ember Ridge", Color.parseColor("#210A08"), Color.parseColor("#6E1D14"), Color.parseColor("#FB923C"),
        Color.parseColor("#FEF08A"), Color.parseColor("#EF4444"), Color.parseColor("#3A1814"),
        Color.parseColor("#52231D"), Color.parseColor("#FB923C"), Color.parseColor("#F97316")
    ),
    BallRunView.ZonePalette(
        "Toxic Bloom", Color.parseColor("#071D15"), Color.parseColor("#14533C"), Color.parseColor("#84CC16"),
        Color.parseColor("#ECFCCB"), Color.parseColor("#22C55E"), Color.parseColor("#133227"),
        Color.parseColor("#1D4A3A"), Color.parseColor("#4ADE80"), Color.parseColor("#84CC16")
    ),
    BallRunView.ZonePalette(
        "Aurora", Color.parseColor("#0A1026"), Color.parseColor("#1E3A5F"), Color.parseColor("#2DD4BF"),
        Color.parseColor("#C4B5FD"), Color.parseColor("#2DD4BF"), Color.parseColor("#1A2342"),
        Color.parseColor("#263561"), Color.parseColor("#A78BFA"), Color.parseColor("#2DD4BF")
    )
)

internal fun ArrowDuelView.handleDuelTouch(view: ArrowDuelView.DuelCanvasView, event: MotionEvent): Boolean = with(view) {
    val wx = screenToWorldX(event.x)
    val wy = screenToWorldY(event.y)
    if (phase == ArrowDuelView.Phase.MATCH_OVER && event.actionMasked == MotionEvent.ACTION_DOWN) {
        restartMatch(); invalidate(); return@with true
    }
    if (phase != ArrowDuelView.Phase.PLAYER_AIM) return@with true
    when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
            isDragging = true; dragStartX = wx; dragStartY = wy; dragCurX = wx; dragCurY = wy; return@with true
        }
        MotionEvent.ACTION_MOVE -> {
            if (isDragging) {
                dragCurX = wx; dragCurY = wy
                val pullX = dragStartX - dragCurX; val pullY = dragStartY - dragCurY
                val dist = hypot(pullX, pullY).coerceAtMost(maxDragDist)
                leftArcher.aimPower = (dist / maxDragDist).coerceIn(0f, 1f)
                if (dist > 6f) leftArcher.aimAngle = atan2(pullY, pullX)
            }
            return@with true
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            if (isDragging) {
                isDragging = false
                val pullX = dragStartX - dragCurX; val pullY = dragStartY - dragCurY
                val dist = hypot(pullX, pullY)
                if (dist > 14f) {
                    val power = (dist.coerceAtMost(maxDragDist) / maxDragDist).coerceIn(0.18f, 1f)
                    val angle = atan2(pullY, pullX)
                    leftArcher.aimAngle = angle; leftArcher.aimPower = power
                    fireArrow(true, angle, power)
                }
            }
            return@with true
        }
    }
    false
}

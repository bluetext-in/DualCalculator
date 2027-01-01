package `in`.bluetext.dualcalculator.games

import android.media.ToneGenerator
import android.os.SystemClock

internal fun WoodBlockPuzzleView.emitPlacementFeedback(row: Int, col: Int, color: Int, cleared: Int) {
    val view = canvasView
    val x = if (view.cellSize > 0f) (col + 0.5f) * view.cellSize + view.boardLeft else view.width * 0.5f
    val y = if (view.cellSize > 0f) (row + 0.5f) * view.cellSize + view.boardTop else view.height * 0.5f
    view.feedbackUntil = SystemClock.uptimeMillis() + 720L
    if (cleared > 0) {
        ctx.juice.shake(5f + cleared, 0.15f)
        ctx.juice.burst(x, y, 0xFFFFD982.toInt(), (cleared * 8).coerceAtMost(36))
        ctx.haptics.medium()
    } else {
        ctx.juice.burst(x, y, color, 5)
        ctx.haptics.light()
    }
    view.invalidate()
}

internal fun WoodBlockPuzzleView.actionSound(tone: Int) {
    when (tone) {
        ToneGenerator.TONE_SUP_ERROR -> {
            ctx.audio.playSfx("over")
            ctx.haptics.error()
        }
        ToneGenerator.TONE_PROP_ACK -> {
            ctx.audio.playSfx("coin", combo)
            ctx.haptics.medium()
        }
        ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD -> {
            ctx.audio.playSfx("win")
            ctx.haptics.success()
        }
        else -> ctx.audio.playMaterial("wood", if (tone == ToneGenerator.TONE_PROP_BEEP) 0.65f else 1f)
    }
}

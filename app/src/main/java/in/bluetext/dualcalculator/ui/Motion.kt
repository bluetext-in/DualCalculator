package `in`.bluetext.dualcalculator.ui

import android.content.Context
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View

object Motion {

    fun animationsEnabled(ctx: Context): Boolean {
        return try {
            Settings.Global.getFloat(
                ctx.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        } catch (_: Exception) {
            true
        }
    }

    fun pop(view: View) {
        if (!animationsEnabled(view.context)) return
        view.animate().cancel()
        view.scaleX = 0.98f
        view.scaleY = 0.98f
        view.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(140L)
            .start()
    }

    fun emojiBounce(view: View) {
        if (!animationsEnabled(view.context)) return
        view.animate().cancel()
        view.alpha = 0.4f
        view.scaleX = 0.8f
        view.scaleY = 0.8f
        view.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(220L)
            .start()
    }

    fun shake(view: View) {
        if (!animationsEnabled(view.context)) return
        view.animate().cancel()
        view.translationX = 0f
        val d = 50L
        view.animate().translationX(-12f).setDuration(d).withEndAction {
            view.animate().translationX(12f).setDuration(d).withEndAction {
                view.animate().translationX(-8f).setDuration(d).withEndAction {
                    view.animate().translationX(8f).setDuration(d).withEndAction {
                        view.animate().translationX(0f).setDuration(d).start()
                    }.start()
                }.start()
            }.start()
        }.start()
    }

    fun cancelAll(vararg views: View) {
        for (v in views) {
            v.animate().cancel()
            v.scaleX = 1f
            v.scaleY = 1f
            v.alpha = 1f
            v.translationX = 0f
        }
    }

    fun haptic(view: View, enabled: Boolean) {
        if (enabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
}

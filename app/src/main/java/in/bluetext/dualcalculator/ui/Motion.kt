package `in`.bluetext.dualcalculator.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Context
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import java.util.WeakHashMap

object Motion {

    private val activeShakes = WeakHashMap<View, ObjectAnimator>()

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

    private fun resetTransforms(view: View) {
        view.scaleX = 1f
        view.scaleY = 1f
        view.translationX = 0f
        view.alpha = 1f
    }

    private fun cancelViewAnimations(view: View) {
        view.animate().cancel()
        activeShakes.remove(view)?.cancel()
        resetTransforms(view)
    }

    fun pop(view: View) {
        if (!animationsEnabled(view.context)) return
        cancelViewAnimations(view)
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
        cancelViewAnimations(view)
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
        cancelViewAnimations(view)
        val density = view.resources.displayMetrics.density
        val anim = ObjectAnimator.ofFloat(
            view,
            View.TRANSLATION_X,
            0f,
            -12f * density,
            12f * density,
            -8f * density,
            8f * density,
            0f
        ).apply {
            duration = 250L
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: Animator) {
                    view.translationX = 0f
                    activeShakes.remove(view)
                }

                override fun onAnimationEnd(animation: Animator) {
                    view.translationX = 0f
                    activeShakes.remove(view)
                }
            })
        }
        activeShakes[view] = anim
        anim.start()
    }

    fun cancelAll(vararg views: View) {
        for (v in views) {
            cancelViewAnimations(v)
        }
    }

    fun haptic(view: View, enabled: Boolean) {
        if (enabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
}

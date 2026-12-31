package `in`.bluetext.dualcalculator.games

import android.content.Context
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewConfiguration
import android.widget.FrameLayout

internal class MineZoom(context: Context) : FrameLayout(context) {
    private var expert = false
    private var zoom = 1f
    private var x0 = 0f
    private var y0 = 0f
    private var pan = false
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val detector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            zoom = (zoom * detector.scaleFactor).coerceIn(1f, 4f)
            adjust(0f, 0f)
            return true
        }
    })

    fun reset(enabled: Boolean) {
        expert = enabled
        zoom = 1f
        pan = false
    }

    private fun adjust(dx: Float, dy: Float) {
        val board = getChildAt(0) ?: return
        board.scaleX = zoom
        board.scaleY = zoom
        val limitX = maxOf(0f, (board.width * zoom - width) / 2)
        val limitY = maxOf(0f, (board.height * zoom - height) / 2)
        board.translationX = (board.translationX + dx).coerceIn(-limitX, limitX)
        board.translationY = (board.translationY + dy).coerceIn(-limitY, limitY)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (expert) {
            detector.onTouchEvent(event)
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                pan = false
                x0 = event.x
                y0 = event.y
            }
            if (event.pointerCount > 1 || zoom > 1 && kotlin.math.hypot(event.x - x0, event.y - y0) > slop) pan = true
            if (pan) {
                if (event.pointerCount == 1 && event.actionMasked == MotionEvent.ACTION_MOVE) adjust(event.x - x0, event.y - y0)
                val index = if (event.actionMasked == MotionEvent.ACTION_POINTER_UP && event.actionIndex == 0) 1 else 0
                x0 = event.getX(index)
                y0 = event.getY(index)
            }
        }
        return super.dispatchTouchEvent(event)
    }

    override fun onInterceptTouchEvent(ev: MotionEvent) = pan
    override fun onTouchEvent(event: MotionEvent) = expert
}

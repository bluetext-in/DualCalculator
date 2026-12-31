package `in`.bluetext.dualcalculator.games

import android.graphics.Canvas
import android.graphics.Paint

internal class ArcadePool<T>(capacity: Int, create: () -> T) {
    private val items = MutableList(capacity) { create() }
    var size = 0
        private set
    val lastIndex get() = size - 1
    val indices get() = 0 until size
    operator fun get(index: Int) = items[index]
    fun isNotEmpty() = size != 0
    fun clear() { size = 0 }
    fun acquire(): T {
        if (size == items.size) removeAt(0)
        return items[size++]
    }
    fun removeAt(index: Int) {
        val item = items[index]
        size--
        for (i in index until size) items[i] = items[i + 1]
        items[size] = item
    }
}

internal class ArcadeDigits {
    private val digits = CharArray(10)
    fun draw(canvas: Canvas, value: Int, x: Float, y: Float, paint: Paint) {
        var n = value
        var i = digits.size
        do {
            digits[--i] = '0' + n % 10
            n /= 10
        } while (n > 0)
        canvas.drawText(digits, i, digits.size - i, x, y, paint)
    }
}

package `in`.bluetext.dualcalculator.calc

object ToolResultBus {
    private var listener: ((String, String) -> Unit)? = null

    fun register(onSave: (String, String) -> Unit) {
        listener = onSave
    }

    fun unregister() {
        listener = null
    }

    fun saveToHistory(expr: String, result: String): Boolean {
        val cb = listener ?: return false
        cb(expr, result)
        return true
    }
}

package `in`.bluetext.dualcalculator.core.tools.registry

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ToolCategory(
    val title: String,
    val shortTitle: String,
    val mainColor: Color,
    val lightContainer: Color,
    val darkContainer: Color
) {
    IMAGE("Image Tools", "Image", Color(0xFF7C4DFF), Color(0xFFEADDFF), Color(0xFF4F378B)),
    PDF("PDF Tools", "PDF", Color(0xFFE5484D), Color(0xFFFFDAD6), Color(0xFF8C1D18)),
    CONVERT("Convert & Files", "Convert", Color(0xFF14B8A6), Color(0xFFC9F2EC), Color(0xFF0B5D55)),
    TEXT("Text Tools", "Text", Color(0xFF3B82F6), Color(0xFFD8E2FF), Color(0xFF1E3A8A)),
    CALC("Calculators & Converters", "Calculators", Color(0xFFF59E0B), Color(0xFFFFE5B4), Color(0xFF7A4B00)),
    GENERATORS("Random & Generators", "Generators", Color(0xFFEC4899), Color(0xFFFFD8EA), Color(0xFF86164F)),
    DEVICE("Device & Sensors", "Device", Color(0xFF22C55E), Color(0xFFC8F5D5), Color(0xFF14532D)),
    WIRELESS("Wireless", "Wireless", Color(0xFF6366F1), Color(0xFFE0E0FF), Color(0xFF312E81))
}

data class ToolSpec(
    val id: String,
    val name: String,
    val shortDesc: String,
    val category: ToolCategory,
    val icon: ImageVector,
    val batch: Boolean = false,
    val hardware: ToolHardware = ToolHardware.NONE,
    val keywords: String = "",
    val routeId: String? = null
) {
    val isImplemented: Boolean get() = routeId != null
}

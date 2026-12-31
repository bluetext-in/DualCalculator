package `in`.bluetext.dualcalculator.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme

@Preview(name = "Small 4\" Phone", widthDp = 320, heightDp = 568, showBackground = true)
@Preview(name = "Pixel 4", widthDp = 393, heightDp = 829, showBackground = true)
@Preview(name = "Medium Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Preview(name = "Landscape Phone", widthDp = 829, heightDp = 393, showBackground = true)
@Preview(name = "Foldable Unfolded", widthDp = 673, heightDp = 841, showBackground = true)
@Preview(name = "Tablet", widthDp = 1024, heightDp = 768, showBackground = true)
@Preview(name = "Desktop", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun MainCalculatorFormFactorPreviews() {
    DualCalcTheme(dynamicColor = false, darkTheme = false) {
        MainCalculatorScreen(uiState = CalculatorUiState(expression = "128 × 4 + 32", result = "544"))
    }
}

@Preview(name = "Calculator Dark", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun MainCalculatorScreenDarkPreview() {
    DualCalcTheme(dynamicColor = false, darkTheme = true) {
        MainCalculatorScreen(uiState = CalculatorUiState(expression = "69+69+32+69", result = "239"))
    }
}

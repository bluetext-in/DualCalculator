package `in`.bluetext.dualcalculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import `in`.bluetext.dualcalculator.ui.theme.DualCalcTheme

class MediaToolsActivity : ComponentActivity() {

    enum class Mode(val title: String, val pickLabel: String) {
        GALLERY("Gallery", "Select Photos"),
        VIDEO("Video Player", "Pick Video"),
        MUSIC("Music Player", "Pick Audio"),
        DOCUMENTS("Documents", "Pick Files"),
        ARCHIVES("Archives", "Pick ZIP"),
        BROWSER("Browser", "Go")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val modeName = intent.getStringExtra(EXTRA_MODE) ?: Mode.GALLERY.name
        val mode = Mode.entries.firstOrNull { it.name == modeName } ?: Mode.GALLERY

        setContent {
            DualCalcTheme {
                MediaToolsScreen(
                    mode = mode,
                    initialUri = intent.dataString,
                    onBack = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
    }
}

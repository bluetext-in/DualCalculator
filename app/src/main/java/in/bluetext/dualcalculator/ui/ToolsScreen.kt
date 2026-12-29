package `in`.bluetext.dualcalculator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ToolTile(
    val id: String,
    val label: String,
    val icon: String,
    val bg: Color
)

@Composable
fun ToolsScreen(
    onToolClick: (String) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }

    val finance = listOf(
        ToolTile("emi", "EMI", "💰", Color(0xFFCCF5EC)),
        ToolTile("gst", "GST", "🧾", Color(0xFFFFDAD6)),
        ToolTile("mortgage", "Mortgage", "🏠", Color(0xFFE5D4FF)),
        ToolTile("discount", "Discount", "🏷️", Color(0xFFFFF0B8))
    )
    val converters = listOf(
        ToolTile("units", "Units", "📏", Color(0xFFD9F7C5)),
        ToolTile("currency", "Currency", "💱", Color(0xFFCFE8FF)),
        ToolTile("date", "Date", "📅", Color(0xFFFFF0B8)),
        ToolTile("graph", "Graph", "📊", Color(0xFFE5D4FF))
    )
    val media = listOf(
        ToolTile("gallery", "Gallery", "🖼️", Color(0xFFFFDAD6)),
        ToolTile("video", "Video", "🎬", Color(0xFFCFE8FF)),
        ToolTile("music", "Music", "🎵", Color(0xFFCCF5EC)),
        ToolTile("browser", "Browser", "🌐", Color(0xFFE5D4FF))
    )
    val imagePdf = listOf(
        ToolTile("img_compress", "Img Studio", "🎨", Color(0xFFFFE0B2)),
        ToolTile("img_to_pdf", "Img → PDF", "📄", Color(0xFFF8BBD0))
    )
    val utilities = listOf(
        ToolTile("text_tools", "Text Tools", "📝", Color(0xFFDCEDC8)),
        ToolTile("pass_gen", "Pass/UUID", "🔑", Color(0xFFB3E5FC)),
        ToolTile("random_gen", "Random", "🎲", Color(0xFFE1BEE7)),
        ToolTile("stopwatch", "Stopwatch", "⏱️", Color(0xFFFFF9C4))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Tools",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.onBackground
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.primaryContainer,
                modifier = Modifier.clickable { onBack() }
            ) {
                Text(
                    text = "Done",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onPrimaryContainer
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search tools") },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = colors.surfaceVariant,
                focusedContainerColor = colors.surfaceVariant,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = colors.primary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(18.dp))

        ToolSection("Finance", finance.filter { it.label.contains(query, true) }, onToolClick)
        Spacer(Modifier.height(18.dp))
        ToolSection("Converters", converters.filter { it.label.contains(query, true) }, onToolClick)
        Spacer(Modifier.height(18.dp))
        ToolSection("Media", media.filter { it.label.contains(query, true) }, onToolClick)
        Spacer(Modifier.height(18.dp))
        ToolSection("Image & PDF", imagePdf.filter { it.label.contains(query, true) }, onToolClick)
        Spacer(Modifier.height(18.dp))
        ToolSection("Utilities", utilities.filter { it.label.contains(query, true) }, onToolClick)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ToolSection(
    title: String,
    items: List<ToolTile>,
    onToolClick: (String) -> Unit
) {
    if (items.isEmpty()) return
    Text(
        text = title,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = 10.dp)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { item ->
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp)
                    .clickable { onToolClick(item.id) },
                shape = RoundedCornerShape(22.dp),
                color = item.bg
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = item.icon, fontSize = 26.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF14211E),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

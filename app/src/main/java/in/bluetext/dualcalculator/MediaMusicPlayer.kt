package `in`.bluetext.dualcalculator

import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
internal fun MusicContent(uri: Uri?) {
    if (uri == null) {
        EmptyMediaHint("Tap \"Pick Audio\" to play music in-app and optionally move it to your locker.")
        return
    }
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography

    var savedPosMs by rememberSaveable(uri.toString()) { mutableIntStateOf(0) }
    var savedPlaying by rememberSaveable(uri.toString()) { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(savedPlaying) }
    var loadError by remember(uri) { mutableStateOf(false) }

    val player = remember(uri) {
        runCatching {
            MediaPlayer().apply {
                setDataSource(context, uri)
                prepare()
                if (savedPosMs > 0) seekTo(savedPosMs)
                if (savedPlaying) start()
            }
        }.onFailure { loadError = true }.getOrNull()
    }

    DisposableEffect(player) {
        onDispose {
            runCatching {
                player?.let {
                    savedPosMs = it.currentPosition
                    savedPlaying = it.isPlaying
                    it.stop()
                    it.release()
                }
            }
        }
    }

    LaunchedEffect(player) {
        if (player == null) return@LaunchedEffect
        while (isActive) {
            runCatching {
                savedPosMs = player.currentPosition
                isPlaying = player.isPlaying
                savedPlaying = isPlaying
            }
            delay(500L)
        }
    }

    if (loadError || player == null) {
        EmptyMediaHint("Could not play this audio file.")
        return
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerLow,
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(shape = CircleShape, color = colors.primaryContainer, modifier = Modifier.size(88.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(44.dp))
                    }
                }
                Text(
                    text = uri.lastPathSegment ?: "Audio",
                    style = typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Button(
                    onClick = {
                        runCatching {
                            if (player.isPlaying) {
                                player.pause(); isPlaying = false; savedPlaying = false
                            } else {
                                player.start(); isPlaying = true; savedPlaying = true
                            }
                        }
                    },
                    shape = CircleShape
                ) {
                    Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isPlaying) "Pause" else "Play")
                }
            }
        }
    }
}

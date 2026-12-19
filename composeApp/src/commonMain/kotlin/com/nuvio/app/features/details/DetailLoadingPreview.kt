package com.nuvio.app.features.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import nuvio.composeapp.generated.resources.launch_symbol
import nuvio.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.NuvioLoadingIndicator
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.library.LibraryRepository
import com.nuvio.app.features.watchprogress.WatchProgressRepository

/** Artwork already known for a title, shown while its details load instead of a black screen. */
internal data class DetailLoadingArtwork(
    val name: String?,
    val background: String?,
    val logo: String?,
    val genres: List<String> = emptyList(),
    /** The portrait poster, shown whole while the details load. */
    val poster: String? = null,
)

/** Remembers the artwork of the posters the user opened, so the details screen can show it at once. */
internal object DetailPreviewStore {
    private val entries = LinkedHashMap<String, DetailLoadingArtwork>()

    fun put(preview: MetaPreview) {
        val artwork = DetailLoadingArtwork(
            name = preview.name.takeIf { it.isNotBlank() },
            background = preview.banner ?: preview.poster,
            logo = preview.logo,
            genres = preview.genres,
            poster = preview.poster,
        )
        if (artwork.background == null && artwork.logo == null) return
        entries.remove(key(preview.type, preview.id))
        entries[key(preview.type, preview.id)] = artwork
        while (entries.size > 64) entries.remove(entries.keys.first())
    }

    /** From the opened poster, else from the library or the playback progress of the title. */
    fun find(type: String, id: String): DetailLoadingArtwork? {
        entries[key(type, id)]?.let { return it }
        LibraryRepository.uiState.value.items.firstOrNull { it.id == id }?.let { item ->
            return DetailLoadingArtwork(item.name, item.banner ?: item.poster, item.logo, poster = item.poster)
        }
        WatchProgressRepository.uiState.value.entries.firstOrNull { it.parentMetaId == id }?.let { entry ->
            return DetailLoadingArtwork(entry.title, entry.background ?: entry.poster, entry.logo, poster = entry.poster)
        }
        return null
    }

    private fun key(type: String, id: String) = "$type:$id"
}

@Composable
internal fun DetailLoadingPlaceholder(type: String, id: String, modifier: Modifier = Modifier) {
    // As in version 1.4.0, without the spinning wheel: the title's artwork under a dark veil, its
    // logo in the middle, and a thin bar that fills by itself (fast first, slower near the end).
    val artwork = remember(type, id) { runCatching { DetailPreviewStore.find(type, id) }.getOrNull() }
    val imageUrl = artwork?.background ?: artwork?.poster
    val progress = remember(type, id) { Animatable(0f) }
    LaunchedEffect(type, id) {
        progress.animateTo(0.92f, tween(durationMillis = 7000, easing = FastOutSlowInEasing))
    }
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.35f),
                            0.6f to Color.Black.copy(alpha = 0.6f),
                            1f to MaterialTheme.colorScheme.background,
                        ),
                    ),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            var logoFailed by remember(artwork?.logo) { mutableStateOf(false) }
            if (artwork?.logo != null && !logoFailed) {
                AsyncImage(
                    model = artwork.logo,
                    contentDescription = artwork.name,
                    contentScale = ContentScale.Fit,
                    onError = { logoFailed = true },
                    modifier = Modifier.fillMaxWidth(0.7f).height(110.dp),
                )
            } else if (artwork?.name != null) {
                Text(
                    text = artwork.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                )
            } else {
                Image(
                    painter = painterResource(Res.drawable.launch_symbol),
                    contentDescription = null,
                    modifier = Modifier.size(96.dp),
                )
            }
            // The thin bar: a pill track with a white fill that follows [progress].
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color.White.copy(alpha = 0.18f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Color.White.copy(alpha = 0.9f)),
                )
            }
        }
    }
}

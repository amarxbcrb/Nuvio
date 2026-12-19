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
)

/** Remembers the artwork of the posters the user opened, so the details screen can show it at once. */
internal object DetailPreviewStore {
    private val entries = LinkedHashMap<String, DetailLoadingArtwork>()

    fun put(preview: MetaPreview) {
        val artwork = DetailLoadingArtwork(
            name = preview.name.takeIf { it.isNotBlank() },
            background = preview.banner ?: preview.poster,
            logo = preview.logo,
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
            return DetailLoadingArtwork(item.name, item.banner ?: item.poster, item.logo)
        }
        WatchProgressRepository.uiState.value.entries.firstOrNull { it.parentMetaId == id }?.let { entry ->
            return DetailLoadingArtwork(entry.title, entry.background ?: entry.poster, entry.logo)
        }
        return null
    }

    private fun key(type: String, id: String) = "$type:$id"
}

@Composable
internal fun DetailLoadingPlaceholder(type: String, id: String, modifier: Modifier = Modifier) {
    // Looks like the page about to appear (its artwork on top fading out, its logo), so opening
    // a title never shows a black screen and the page then takes over without a jump.
    val artwork = remember(type, id) { runCatching { DetailPreviewStore.find(type, id) }.getOrNull() }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxSize().background(Color.Black)) {
        val heroHeight = maxHeight * 0.62f
        if (artwork?.background != null) {
            AsyncImage(
                model = artwork.background,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
                    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = Array(17) { index ->
                                    val t = index / 16f
                                    val progress = t * t * t * (t * (t * 6f - 15f) + 10f)
                                    t to Color.Black.copy(alpha = 1f - progress)
                                },
                                startY = size.height * 0.58f,
                                endY = size.height,
                            ),
                            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                        )
                    },
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = heroHeight - 120.dp)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            var logoFailed by remember(artwork?.logo) { mutableStateOf(false) }
            if (artwork?.logo != null && !logoFailed) {
                AsyncImage(
                    model = artwork.logo,
                    contentDescription = artwork.name,
                    contentScale = ContentScale.Fit,
                    onError = { logoFailed = true },
                    modifier = Modifier.fillMaxWidth(0.7f).height(90.dp),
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
                // Nothing known about the title yet: the Nuvio logo instead of an empty black screen.
                Image(
                    painter = painterResource(Res.drawable.launch_symbol),
                    contentDescription = null,
                    modifier = Modifier.size(96.dp),
                )
            }
            NuvioLoadingIndicator(modifier = Modifier.size(28.dp))
        }
    }
}

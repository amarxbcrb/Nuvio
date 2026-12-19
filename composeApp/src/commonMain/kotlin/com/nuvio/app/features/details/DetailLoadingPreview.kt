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
    // The whole poster, centred over its own blurred copy, while the details load: no spinner, no
    // black screen. The page then takes over.
    val artwork = remember(type, id) { runCatching { DetailPreviewStore.find(type, id) }.getOrNull() }
    val posterUrl = artwork?.poster ?: artwork?.background
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (posterUrl == null) {
            // Nothing known about the title yet: the Nuvio logo instead of an empty black screen.
            Image(
                painter = painterResource(Res.drawable.launch_symbol),
                contentDescription = null,
                modifier = Modifier.align(Alignment.Center).size(96.dp),
            )
            return@BoxWithConstraints
        }
        val backdrop = com.nuvio.app.core.ui.rememberArtworkBackdrop(imageUrl = posterUrl)
        com.nuvio.app.core.ui.ArtworkBackdrop(image = backdrop)
        AsyncImage(
            model = posterUrl,
            contentDescription = artwork?.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 72.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp)),
        )
    }
}

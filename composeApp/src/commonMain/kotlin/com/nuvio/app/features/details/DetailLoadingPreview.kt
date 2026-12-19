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
    val genres: List<String> = emptyList(),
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
    // The page is drawn at once with what the poster already told us: the same blurred background
    // and the same hero (artwork fading out, logo, genres) as the finished page, so the details
    // simply fill in under it with no black screen and no jump.
    val artwork = remember(type, id) { runCatching { DetailPreviewStore.find(type, id) }.getOrNull() }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (artwork?.background == null && artwork?.logo == null) {
            // Nothing known about the title yet: the Nuvio logo instead of an empty black screen.
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Image(
                    painter = painterResource(Res.drawable.launch_symbol),
                    contentDescription = null,
                    modifier = Modifier.size(96.dp),
                )
                NuvioLoadingIndicator(modifier = Modifier.size(28.dp))
            }
            return@BoxWithConstraints
        }
        val isTablet = minOf(maxWidth, maxHeight) >= 600.dp || maxWidth >= 720.dp
        val backdrop = com.nuvio.app.core.ui.rememberArtworkBackdrop(imageUrl = artwork.background)
        com.nuvio.app.core.ui.ArtworkBackdrop(image = backdrop)
        val provisional = remember(type, id, artwork) {
            MetaDetails(
                id = id,
                type = type,
                name = artwork.name.orEmpty(),
                background = artwork.background,
                logo = artwork.logo,
                genres = artwork.genres,
            )
        }
        Column(modifier = Modifier.fillMaxSize()) {
            com.nuvio.app.features.details.components.DetailHero(
                meta = provisional,
                isTablet = isTablet,
                cinematicBackground = true,
            )
            Box(modifier = Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                NuvioLoadingIndicator(modifier = Modifier.size(28.dp))
            }
        }
    }
}

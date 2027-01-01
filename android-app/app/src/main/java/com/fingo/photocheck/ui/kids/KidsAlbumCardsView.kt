package com.fingo.photocheck.ui.kids

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.fingo.photocheck.R
import com.fingo.photocheck.model.MediaItem
import com.fingo.photocheck.model.MediaType
import com.fingo.photocheck.ui.theme.PhotoCheckThemeTokens

data class KidsAlbumSummary(
    val name: String,
    val coverItem: MediaItem,
    val totalCount: Int,
    val hasImages: Boolean,
    val hasVideos: Boolean
)

@Composable
fun KidsAlbumCardsView(
    mediaList: List<MediaItem>,
    onAlbumClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val albums = remember(mediaList) {
        mediaList
            .groupBy { it.bucketName.ifBlank { "Galereya" } }
            .map { (name, items) ->
                KidsAlbumSummary(
                    name = name,
                    coverItem = items.first(),
                    totalCount = items.size,
                    hasImages = items.any { it.mediaType == MediaType.IMAGE },
                    hasVideos = items.any { it.mediaType == MediaType.VIDEO }
                )
            }
            .sortedByDescending { it.totalCount }
    }

    if (albums.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.kids_albums_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.kids_albums_empty_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(albums, key = { it.name }) { album ->
            StackedAlbumCard(
                album = album,
                onClick = { onAlbumClick(album.name) }
            )
        }
    }
}

@Composable
private fun StackedAlbumCard(
    album: KidsAlbumSummary,
    onClick: () -> Unit
) {
    val tokens = PhotoCheckThemeTokens.colors
    val context = LocalContext.current
    val subtitle = when {
        album.hasImages && album.hasVideos -> stringResource(R.string.kids_media_photos_videos)
        album.hasVideos -> stringResource(R.string.kids_media_videos_only)
        else -> stringResource(R.string.kids_media_photos_only)
    }

    val coverRequest = remember(album.coverItem.uri, album.coverItem.mediaType) {
        ImageRequest.Builder(context)
            .data(album.coverItem.uri)
            .apply {
                if (album.coverItem.mediaType == MediaType.VIDEO) {
                    videoFrameMillis(1000L)
                    decoderFactory(VideoFrameDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        // Back stack peek layer 2
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = tokens.stackLayer2,
            border = BorderStroke(1.dp, tokens.border),
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(20.dp)
                .align(Alignment.TopCenter)
        ) {}

        // Mid stack peek layer 1
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = tokens.stackLayer1,
            border = BorderStroke(1.dp, tokens.border),
            modifier = Modifier
                .padding(top = 5.dp)
                .fillMaxWidth(0.89f)
                .height(20.dp)
                .align(Alignment.TopCenter)
        ) {}

        // Main Cover Card
        Box(
            modifier = Modifier
                .padding(top = 10.dp)
                .fillMaxWidth()
                .aspectRatio(0.82f)
                .shadow(8.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            AsyncImage(
                model = coverRequest,
                contentDescription = album.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Bottom dark scrim for reliable text contrast on any photo
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.12f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )

            // Frosted count badge
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.52f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = album.totalCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }

            // Album title and media type subtitle
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
        }
    }
}

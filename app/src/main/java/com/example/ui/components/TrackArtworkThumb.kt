package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Stream
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.TrackEntity
import com.example.data.TrackSourceType
import kotlin.math.abs

private val placeholderTints = listOf(
    Color(0xFF147CE5) to Color(0xFF69B1FF),
    Color(0xFF0C7C86) to Color(0xFF56C8D3),
    Color(0xFF5B5CE6) to Color(0xFF9C9EFF),
    Color(0xFFD65A4F) to Color(0xFFF59D94),
    Color(0xFF2B8A61) to Color(0xFF68C99D),
    Color(0xFFB8731A) to Color(0xFFF0B45A),
)

/**
 * Always renders a polished song thumbnail: real album art / YouTube thumbnail when available,
 * otherwise our illustrated vinyl-on-clouds cover blended with a tasteful deterministic song palette.
 */
@Composable
fun TrackArtworkThumb(
    track: TrackEntity?,
    size: Dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier,
    showCornerBadge: Boolean = false,
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val thumbUri = track?.thumbnailUri
    val seed = abs((track?.title ?: "smilesleep").hashCode())
    val (c1, c2) = placeholderTints[seed % placeholderTints.size]

    Box(
        modifier = modifier
            .size(size)
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        if (!thumbUri.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = thumbUri,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    IllustratedVinylFallback(c1 = c1, c2 = c2, track = track, size = size)
                },
                error = {
                    IllustratedVinylFallback(c1 = c1, c2 = c2, track = track, size = size)
                },
            )
        } else {
            IllustratedVinylFallback(c1 = c1, c2 = c2, track = track, size = size)
        }

        if (showCornerBadge && track != null) {
            val icon = when (track.parsedSource) {
                TrackSourceType.DOWNLOADED_URL -> Icons.Rounded.DownloadDone
                TrackSourceType.STREAM_URL -> Icons.Rounded.Stream
                TrackSourceType.YOUTUBE_LINK -> Icons.Rounded.Link
                else -> Icons.Rounded.MusicNote
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.34f).coerceIn(18.dp, 28.dp))
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size((size * 0.2f).coerceIn(11.dp, 16.dp)),
                )
            }
        }
    }
}

@Composable
private fun IllustratedVinylFallback(
    c1: Color,
    c2: Color,
    track: TrackEntity?,
    size: Dp,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(c1, c2))),
        contentAlignment = Alignment.Center,
    ) {
        // Use our custom generated vinyl-on-clouds artwork blended crisply
        Image(
            painter = painterResource(id = R.drawable.img_track_placeholder),
            contentDescription = track?.title ?: "Music track",
            contentScale = ContentScale.Crop,
            alpha = 0.88f,
            modifier = Modifier.fillMaxSize(),
        )
        // Subtle color-wash tint so every song looks subtly distinct and cohesive
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, c1.copy(alpha = 0.24f)),
                    ),
                ),
        )
        // For larger artwork (hero/mini), subtle white disc glyph if pure ambient
        if (track == null && size >= 48.dp) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(size * 0.36f),
            )
        }
    }
}

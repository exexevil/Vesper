package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.VesperHairline
import com.example.ui.theme.VesperTheme

enum class ArtworkBucket(val normalPx: Int, val lightweightPx: Int) {
    LIST_THUMB(192, 128),
    CARD(480, 320),
    PLAYER(960, 640),
}

enum class PlaceholderKind {
    TRACK,
    ALBUM,
    ARTIST,
    FOLDER,
}

@Composable
fun ArtworkImage(
    artworkUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    bucket: ArtworkBucket = ArtworkBucket.LIST_THUMB,
    cornerRadius: Dp? = null,
    shape: Shape? = null,
    placeholderKind: PlaceholderKind = PlaceholderKind.TRACK,
    monogramLabel: String? = null,
) {
    val tokens = VesperTheme.tokens
    val context = LocalContext.current
    val resolvedShape = shape ?: RoundedCornerShape(cornerRadius ?: tokens.artworkCorner)
    val targetPx = if (tokens.settings.lightweightArtwork) bucket.lightweightPx else bucket.normalPx

    val request = remember(artworkUri, targetPx, tokens.reduceMotion) {
        if (artworkUri.isNullOrBlank()) {
            null
        } else {
            ImageRequest.Builder(context)
                .data(artworkUri)
                .size(targetPx, targetPx)
                .memoryCacheKey("$artworkUri@$targetPx")
                .diskCacheKey("$artworkUri@$targetPx")
                .crossfade(if (tokens.reduceMotion) 0 else 180)
                .build()
        }
    }

    Box(
        modifier = modifier
            .clip(resolvedShape)
            .border(0.5.dp, VesperHairline, resolvedShape),
        contentAlignment = Alignment.Center,
    ) {
        if (request == null) {
            ArtworkPlaceholder(kind = placeholderKind, label = monogramLabel, bucket = bucket)
        } else {
            SubcomposeAsyncImage(
                model = request,
                contentDescription = contentDescription ?: stringResource(R.string.cd_artwork),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    ArtworkPlaceholder(kind = placeholderKind, label = monogramLabel, bucket = bucket)
                },
                error = {
                    ArtworkPlaceholder(kind = placeholderKind, label = monogramLabel, bucket = bucket)
                },
            )
        }
    }
}

@Composable
private fun ArtworkPlaceholder(
    kind: PlaceholderKind,
    label: String?,
    bucket: ArtworkBucket,
) {
    val accent = VesperTheme.tokens.accent
    val icon: ImageVector = when (kind) {
        PlaceholderKind.TRACK -> Icons.Rounded.MusicNote
        PlaceholderKind.ALBUM -> Icons.Rounded.Album
        PlaceholderKind.ARTIST -> Icons.Rounded.Person
        PlaceholderKind.FOLDER -> Icons.Rounded.Folder
    }
    val iconSize = when (bucket) {
        ArtworkBucket.LIST_THUMB -> 20.dp
        ArtworkBucket.CARD -> 36.dp
        ArtworkBucket.PLAYER -> 64.dp
    }
    val monogram = remember(label) {
        label?.trim()?.take(1)?.uppercase()?.takeIf { it.isNotEmpty() && it[0].isLetterOrDigit() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1F232D),
                        Color(0xFF151820),
                        accent.copy(alpha = 0.14f),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (monogram != null && bucket != ArtworkBucket.LIST_THUMB) {
            Text(
                text = monogram,
                style = if (bucket == ArtworkBucket.PLAYER) {
                    MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    MaterialTheme.typography.headlineMedium
                },
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

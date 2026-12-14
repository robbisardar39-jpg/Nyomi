package eu.kanade.presentation.library.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmapOrNull
import androidx.palette.graphics.Palette
import coil3.asDrawable
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Size
import eu.kanade.tachiyomi.data.coil.getBestColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tachiyomi.domain.manga.model.Manga

@Composable
fun rememberLibraryAmbientColors(
    activeManga: Manga?,
    fallbackPrimary: Color = Color(0xFFB45309),
    fallbackSecondary: Color = Color(0xFF78350F),
): Pair<Color, Color> {
    val context = LocalContext.current
    val cache = remember { mutableStateMapOf<Long, Pair<Color, Color>>() }

    LaunchedEffect(activeManga?.id, activeManga?.thumbnailUrl, activeManga?.coverLastModified) {
        val manga = activeManga ?: return@LaunchedEffect
        if (cache.containsKey(manga.id)) return@LaunchedEffect

        val colors = withContext(Dispatchers.IO) {
            val request = ImageRequest.Builder(context)
                .data(manga)
                .size(Size(128, 128))
                .allowHardware(false)
                .build()

            val result = context.imageLoader.execute(request) as? SuccessResult ?: return@withContext null
            val bitmap = result.image.asDrawable(context.resources).toBitmapOrNull()
                ?: return@withContext null

            withContext(Dispatchers.Default) {
                val palette = Palette.from(bitmap).generate()

                val primaryInt = palette.getBestColor()
                    ?: palette.vibrantSwatch?.rgb
                    ?: palette.mutedSwatch?.rgb
                    ?: palette.dominantSwatch?.rgb
                    ?: fallbackPrimary.toArgb()

                val secondaryInt = palette.darkMutedSwatch?.rgb
                    ?: palette.mutedSwatch?.rgb
                    ?: palette.darkVibrantSwatch?.rgb
                    ?: fallbackSecondary.toArgb()

                Color(primaryInt) to Color(secondaryInt)
            }
        }

        if (colors != null) {
            cache[manga.id] = colors
        }
    }

    val targetPair = activeManga?.let { cache[it.id] } ?: (fallbackPrimary to fallbackSecondary)
    val animatedPrimary by animateColorAsState(
        targetValue = targetPair.first,
        animationSpec = tween(durationMillis = 700),
        label = "ambientPrimary",
    )
    val animatedSecondary by animateColorAsState(
        targetValue = targetPair.second,
        animationSpec = tween(durationMillis = 700),
        label = "ambientSecondary",
    )

    return animatedPrimary to animatedSecondary
}

@Composable
fun LibraryAmbientBackdrop(
    manga: Manga?,
    modifier: Modifier = Modifier,
    blurRadius: Int = 28,
    overlayColor: Color = MaterialTheme.colorScheme.surface,
) {
    if (manga == null) return

    val accentTint = MaterialTheme.colorScheme.primaryContainer
    Box(modifier = modifier.fillMaxSize()) {
        AsyncImage(
            model = manga,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .blur(blurRadius.dp),
            contentScale = ContentScale.Crop,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            overlayColor.copy(alpha = 0.76f),
                            accentTint.copy(alpha = 0.28f),
                            overlayColor.copy(alpha = 0.92f),
                        ),
                    ),
                ),
        )
    }
}

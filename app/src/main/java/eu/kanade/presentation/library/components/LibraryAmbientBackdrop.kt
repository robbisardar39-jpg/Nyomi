package eu.kanade.presentation.library.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmapOrNull
import androidx.palette.graphics.Palette
import coil3.asDrawable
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
    fallbackPrimary: Color = Color(0xFF4F46E5),
    fallbackSecondary: Color = Color(0xFF0EA5E9),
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

                val secondaryInt = palette.lightVibrantSwatch?.rgb
                    ?: palette.darkVibrantSwatch?.rgb
                    ?: palette.mutedSwatch?.rgb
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
        animationSpec = tween(durationMillis = 650),
        label = "ambientPrimary",
    )
    val animatedSecondary by animateColorAsState(
        targetValue = targetPair.second,
        animationSpec = tween(durationMillis = 650),
        label = "ambientSecondary",
    )

    return animatedPrimary to animatedSecondary
}

@Composable
fun LibraryAmbientBackdrop(
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    baseColor: Color = Color(0xFF070709),
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .drawBehind {
                val w = size.width
                val h = size.height

                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.24f),
                            primaryColor.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        center = Offset(x = w * 0.18f, y = h * 0.16f),
                        radius = maxOf(w, h) * 0.65f,
                    ),
                )

                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryColor.copy(alpha = 0.20f),
                            secondaryColor.copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                        center = Offset(x = w * 0.85f, y = h * 0.48f),
                        radius = maxOf(w, h) * 0.70f,
                    ),
                )

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            baseColor.copy(alpha = 0.55f),
                            Color.Transparent,
                            baseColor.copy(alpha = 0.75f),
                        ),
                    ),
                )
            },
    )
}

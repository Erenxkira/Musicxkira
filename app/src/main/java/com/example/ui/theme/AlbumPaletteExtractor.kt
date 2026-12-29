package com.example.ui.theme

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class AmbientPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
) {
    companion object {
        val DefaultDark = AmbientPalette(
            primary = Color(0xFF1D4E89),
            secondary = Color(0xFF5B3F9E),
            tertiary = Color(0xFF0E7490),
        )

        val DefaultLight = AmbientPalette(
            primary = Color(0xFF7DD3FC),
            secondary = Color(0xFFC4B5FD),
            tertiary = Color(0xFFFBCFE8),
        )
    }
}

object AlbumPaletteExtractor {
    private val cache = ConcurrentHashMap<String, AmbientPalette>()

    suspend fun extract(
        context: Context,
        imageUrl: String?,
        isDark: Boolean,
    ): AmbientPalette {
        val fallback = if (isDark) AmbientPalette.DefaultDark else AmbientPalette.DefaultLight
        if (imageUrl.isNullOrBlank()) return fallback
        val cacheKey = "${imageUrl}_$isDark"
        cache[cacheKey]?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val loader = coil.Coil.imageLoader(context)
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(160)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request)
                val bitmap = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                    ?: return@withContext fallback

                val palette = Palette.from(bitmap).maximumColorCount(16).generate()

                val extracted = if (isDark) {
                    val p = palette.vibrantSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb
                        ?: palette.darkVibrantSwatch?.rgb
                    val s = palette.mutedSwatch?.rgb
                        ?: palette.darkMutedSwatch?.rgb
                        ?: palette.lightVibrantSwatch?.rgb
                    val t = palette.lightVibrantSwatch?.rgb
                        ?: palette.darkVibrantSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb

                    AmbientPalette(
                        primary = p?.let { Color(it) } ?: fallback.primary,
                        secondary = s?.let { Color(it) } ?: fallback.secondary,
                        tertiary = t?.let { Color(it) } ?: fallback.tertiary,
                    )
                } else {
                    val p = palette.lightVibrantSwatch?.rgb
                        ?: palette.vibrantSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb
                    val s = palette.lightMutedSwatch?.rgb
                        ?: palette.mutedSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb
                    val t = palette.vibrantSwatch?.rgb
                        ?: palette.lightVibrantSwatch?.rgb
                        ?: palette.mutedSwatch?.rgb

                    AmbientPalette(
                        primary = p?.let { softenForLight(Color(it)) } ?: fallback.primary,
                        secondary = s?.let { softenForLight(Color(it)) } ?: fallback.secondary,
                        tertiary = t?.let { softenForLight(Color(it)) } ?: fallback.tertiary,
                    )
                }

                cache[cacheKey] = extracted
                extracted
            } catch (_: Exception) {
                fallback
            }
        }
    }

    private fun softenForLight(color: Color): Color {
        return Color(
            red = (color.red * 0.55f + 0.45f).coerceIn(0f, 1f),
            green = (color.green * 0.55f + 0.45f).coerceIn(0f, 1f),
            blue = (color.blue * 0.55f + 0.45f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }
}

package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.LruCache
import androidx.palette.graphics.Palette
import com.example.domain.model.PaletteAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts restrained, dark-friendly ambient colors once per track change
 * on a small downsampled bitmap off the main thread, and caches results by artwork URI.
 */
class ArtworkColorCache(private val context: Context) {

    private val cache = LruCache<String, PaletteAccent>(64)

    fun getCached(artworkUri: String): PaletteAccent? {
        if (artworkUri.isBlank()) return null
        return cache.get(artworkUri)
    }

    fun clear() {
        cache.evictAll()
    }

    suspend fun extractPalette(artworkUri: String, fallbackArgb: Int): PaletteAccent {
        if (artworkUri.isBlank()) return defaultPalette(fallbackArgb)
        cache.get(artworkUri)?.let { return it }

        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(artworkUri.substringBefore('?'))
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 96, 96)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                } ?: return@runCatching null

                val palette = Palette.from(bitmap)
                    .maximumColorCount(8)
                    .generate()
                bitmap.recycle()

                val primary = palette.getVibrantColor(
                    palette.getLightVibrantColor(
                        palette.getDominantColor(fallbackArgb)
                    )
                )
                val secondary = palette.getMutedColor(
                    palette.getDarkVibrantColor(darkenColor(primary, 0.55f))
                )
                val tertiary = palette.getDarkMutedColor(darkenColor(secondary, 0.45f))

                PaletteAccent(
                    primaryArgb = ensureReadableAccent(primary),
                    secondaryArgb = darkenColor(secondary, 0.52f),
                    tertiaryArgb = darkenColor(tertiary, 0.34f),
                )
            }.getOrNull()
        } ?: defaultPalette(fallbackArgb)

        cache.put(artworkUri, extracted)
        return extracted
    }

    private fun defaultPalette(fallbackArgb: Int): PaletteAccent {
        return PaletteAccent(
            primaryArgb = fallbackArgb,
            secondaryArgb = darkenColor(fallbackArgb, 0.35f),
            tertiaryArgb = Color.parseColor("#111319"),
        )
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[2] = (hsv[2] * factor).coerceIn(0.08f, 0.72f)
        hsv[1] = (hsv[1] * 0.85f).coerceIn(0f, 0.65f)
        return Color.HSVToColor(hsv)
    }

    private fun ensureReadableAccent(color: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        if (hsv[2] < 0.72f) hsv[2] = 0.78f
        if (hsv[1] > 0.65f) hsv[1] = 0.58f
        return Color.HSVToColor(hsv)
    }
}

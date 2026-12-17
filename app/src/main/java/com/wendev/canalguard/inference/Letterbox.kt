package com.wendev.canalguard.inference

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Packed `0xAARRGGBB` image stored row-major. */
data class ArgbImage(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
)

/**
 * Square letterboxed output and the transform needed to map detector boxes in
 * letterboxed space back to the source image.
 */
data class LetterboxResult(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
    val scale: Float,
    val padX: Int,
    val padY: Int,
    val resizedWidth: Int,
    val resizedHeight: Int,
    val sourceWidth: Int,
    val sourceHeight: Int,
)

/**
 * Pure-Kotlin letterbox transform: aspect-preserving bilinear resize into an
 * opaque square canvas filled with grey (RGB 114 by default).
 */
object Letterbox {
    const val DEFAULT_INPUT_SIZE = 640
    const val DEFAULT_PADDING_RGB = 114

    /** Builds an opaque ARGB int for a neutral grey level in `0..255`. */
    fun paddingColorArgb(paddingRgb: Int = DEFAULT_PADDING_RGB): Int {
        require(paddingRgb in 0..255) { "paddingRgb must be in 0..255, was $paddingRgb" }
        return (0xFF shl 24) or (paddingRgb shl 16) or (paddingRgb shl 8) or paddingRgb
    }

    /**
     * Letterboxes [source] to [targetSize]×[targetSize] using centered padding
     * and center-aligned bilinear sampling. Source pixels are never mutated.
     */
    fun letterbox(
        source: ArgbImage,
        targetSize: Int = DEFAULT_INPUT_SIZE,
        paddingRgb: Int = DEFAULT_PADDING_RGB,
    ): LetterboxResult {
        require(source.width > 0) { "source width must be positive, was ${source.width}" }
        require(source.height > 0) { "source height must be positive, was ${source.height}" }
        require(source.pixels.size == source.width * source.height) {
            "source pixels size ${source.pixels.size} does not match ${source.width}x${source.height}"
        }
        require(targetSize > 0) { "targetSize must be positive, was $targetSize" }
        val paddingColor = paddingColorArgb(paddingRgb)

        val sourceWidth = source.width
        val sourceHeight = source.height
        val scale = min(
            targetSize.toFloat() / sourceWidth,
            targetSize.toFloat() / sourceHeight,
        )
        val resizedWidth = max(1, (sourceWidth * scale).roundToInt())
        val resizedHeight = max(1, (sourceHeight * scale).roundToInt())
        val padX = (targetSize - resizedWidth) / 2
        val padY = (targetSize - resizedHeight) / 2

        val output = IntArray(targetSize * targetSize)
        output.fill(paddingColor)

        val srcPixels = source.pixels
        val maxSrcX = sourceWidth - 1
        val maxSrcY = sourceHeight - 1

        for (dy in 0 until resizedHeight) {
            val srcY = ((dy + 0.5f) * sourceHeight / resizedHeight - 0.5f)
                .coerceIn(0f, maxSrcY.toFloat())
            val y0 = floor(srcY).toInt().coerceIn(0, maxSrcY)
            val y1 = min(y0 + 1, maxSrcY)
            val fy = srcY - y0
            val topRow = y0 * sourceWidth
            val bottomRow = y1 * sourceWidth
            val outRow = (padY + dy) * targetSize

            for (dx in 0 until resizedWidth) {
                val srcX = ((dx + 0.5f) * sourceWidth / resizedWidth - 0.5f)
                    .coerceIn(0f, maxSrcX.toFloat())
                val x0 = floor(srcX).toInt().coerceIn(0, maxSrcX)
                val x1 = min(x0 + 1, maxSrcX)
                val fx = srcX - x0

                val p00 = srcPixels[topRow + x0]
                val p01 = srcPixels[topRow + x1]
                val p10 = srcPixels[bottomRow + x0]
                val p11 = srcPixels[bottomRow + x1]

                val red = bilinearChannel(
                    (p00 shr 16) and 0xFF,
                    (p01 shr 16) and 0xFF,
                    (p10 shr 16) and 0xFF,
                    (p11 shr 16) and 0xFF,
                    fx,
                    fy,
                )
                val green = bilinearChannel(
                    (p00 shr 8) and 0xFF,
                    (p01 shr 8) and 0xFF,
                    (p10 shr 8) and 0xFF,
                    (p11 shr 8) and 0xFF,
                    fx,
                    fy,
                )
                val blue = bilinearChannel(
                    p00 and 0xFF,
                    p01 and 0xFF,
                    p10 and 0xFF,
                    p11 and 0xFF,
                    fx,
                    fy,
                )

                output[outRow + padX + dx] =
                    (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
            }
        }

        return LetterboxResult(
            width = targetSize,
            height = targetSize,
            pixels = output,
            scale = scale,
            padX = padX,
            padY = padY,
            resizedWidth = resizedWidth,
            resizedHeight = resizedHeight,
            sourceWidth = sourceWidth,
            sourceHeight = sourceHeight,
        )
    }

    private fun bilinearChannel(
        c00: Int,
        c01: Int,
        c10: Int,
        c11: Int,
        fx: Float,
        fy: Float,
    ): Int {
        val top = c00 + (c01 - c00) * fx
        val bottom = c10 + (c11 - c10) * fx
        val value = top + (bottom - top) * fy
        return value.roundToInt().coerceIn(0, 255)
    }
}

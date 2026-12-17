package com.wendev.canalguard.inference

import android.graphics.Bitmap

/** Channel layout of [ArgbImage.pixels] before RGB normalization. */
enum class PixelChannelOrder { Rgb, Bgr }

/**
 * Flat NHWC model input `[1, height, width, 3]` of RGB floats in `[0, 1]`,
 * plus letterbox transform metadata for mapping boxes back to source space.
 */
data class PreprocessedImage(
    val input: FloatArray,
    val width: Int,
    val height: Int,
    val scale: Float,
    val padX: Int,
    val padY: Int,
    val sourceWidth: Int,
    val sourceHeight: Int,
) {
    val inputShape: IntArray get() = intArrayOf(1, height, width, 3)
}

/**
 * Builds normalized detector input from captured stills. Core transforms are pure
 * Kotlin; the [Bitmap] overload is a thin Android adapter that only extracts pixels.
 */
object ImagePreprocessor {

    fun preprocess(
        source: ArgbImage,
        channelOrder: PixelChannelOrder = PixelChannelOrder.Rgb,
        targetSize: Int = Letterbox.DEFAULT_INPUT_SIZE,
        paddingRgb: Int = Letterbox.DEFAULT_PADDING_RGB,
    ): PreprocessedImage {
        val rgbSource = if (channelOrder == PixelChannelOrder.Bgr) {
            ArgbImage(source.width, source.height, ColorConverter.bgrToRgb(source.pixels))
        } else {
            source
        }
        val letterboxed = Letterbox.letterbox(rgbSource, targetSize, paddingRgb)
        return PreprocessedImage(
            input = normalizeToRgbFloat(letterboxed.pixels),
            width = letterboxed.width,
            height = letterboxed.height,
            scale = letterboxed.scale,
            padX = letterboxed.padX,
            padY = letterboxed.padY,
            sourceWidth = letterboxed.sourceWidth,
            sourceHeight = letterboxed.sourceHeight,
        )
    }

    /**
     * Android convenience overload: reads ARGB pixels without scaling (the
     * letterbox transform handles resize and padding).
     */
    fun preprocess(
        bitmap: Bitmap,
        channelOrder: PixelChannelOrder = PixelChannelOrder.Rgb,
        targetSize: Int = Letterbox.DEFAULT_INPUT_SIZE,
        paddingRgb: Int = Letterbox.DEFAULT_PADDING_RGB,
    ): PreprocessedImage {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        return preprocess(
            source = ArgbImage(width = width, height = height, pixels = pixels),
            channelOrder = channelOrder,
            targetSize = targetSize,
            paddingRgb = paddingRgb,
        )
    }

    /** Converts packed ARGB pixels to row-major RGB floats scaled by `1 / 255`. */
    fun normalizeToRgbFloat(pixels: IntArray): FloatArray {
        val output = FloatArray(pixels.size * 3)
        var outIndex = 0
        for (pixel in pixels) {
            output[outIndex] = ((pixel shr 16) and 0xFF) / 255f
            output[outIndex + 1] = ((pixel shr 8) and 0xFF) / 255f
            output[outIndex + 2] = (pixel and 0xFF) / 255f
            outIndex += 3
        }
        return output
    }
}

package com.wendev.canalguard.inference

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImagePreprocessorTest {

    @Test
    fun preprocess_solidRed640x640_normalizesToUnitRedNhWc() {
        val size = 640
        val source = ArgbImage(
            width = size,
            height = size,
            pixels = IntArray(size * size) { 0xFFFF0000.toInt() },
        )

        val result = ImagePreprocessor.preprocess(source)

        assertEquals(1_228_800, result.input.size)
        assertArrayEquals(intArrayOf(1, 640, 640, 3), result.inputShape)
        assertEquals(640, result.width)
        assertEquals(640, result.height)
        assertEquals(1f, result.scale, 0f)
        assertEquals(0, result.padX)
        assertEquals(0, result.padY)
        assertEquals(640, result.sourceWidth)
        assertEquals(640, result.sourceHeight)

        assertEquals(1f, result.input[0], 0f)
        assertEquals(0f, result.input[1], 0f)
        assertEquals(0f, result.input[2], 0f)

        val last = result.input.size - 3
        assertEquals(1f, result.input[last], 0f)
        assertEquals(0f, result.input[last + 1], 0f)
        assertEquals(0f, result.input[last + 2], 0f)

        assertTrue(result.input.all { it in 0f..1f })
    }

    @Test
    fun preprocess_landscape1280x720_fillsPaddingWithNormalizedGrey() {
        val source = ArgbImage(
            width = 1280,
            height = 720,
            pixels = IntArray(1280 * 720) { 0xFF00FF00.toInt() },
        )

        val result = ImagePreprocessor.preprocess(source)

        assertEquals(640, result.width)
        assertEquals(640, result.height)
        assertEquals(1_228_800, result.input.size)
        assertEquals(0.5f, result.scale, 1e-6f)
        assertEquals(0, result.padX)
        assertEquals(140, result.padY)
        assertEquals(1280, result.sourceWidth)
        assertEquals(720, result.sourceHeight)

        val grey = 114f / 255f
        // Top-left pixel lies in the grey padding band.
        assertEquals(grey, result.input[0], 1e-6f)
        assertEquals(grey, result.input[1], 1e-6f)
        assertEquals(grey, result.input[2], 1e-6f)

        // Center pixel lies inside the resized green content.
        val center = (320 * 640 + 320) * 3
        assertEquals(0f, result.input[center], 1e-6f)
        assertEquals(1f, result.input[center + 1], 1e-6f)
        assertEquals(0f, result.input[center + 2], 1e-6f)

        // First content row and end of content vs bottom padding.
        val firstContent = (140 * 640) * 3
        assertEquals(0f, result.input[firstContent], 1e-6f)
        assertEquals(1f, result.input[firstContent + 1], 1e-6f)

        val firstBottomPadding = (500 * 640) * 3
        assertEquals(grey, result.input[firstBottomPadding], 1e-6f)
        assertEquals(grey, result.input[firstBottomPadding + 1], 1e-6f)
        assertEquals(grey, result.input[firstBottomPadding + 2], 1e-6f)
    }

    @Test
    fun preprocess_bgrOrder_convertsSwappedChannelsToSameRgbAsRgbOrder() {
        val size = 64
        val rgbRed = ArgbImage(
            width = size,
            height = size,
            pixels = IntArray(size * size) { 0xFFFF0000.toInt() },
        )
        // In BGR layout the int holds the visual red channel in its blue bits.
        val bgrRedPixels = IntArray(size * size) { 0xFF0000FF.toInt() }
        val snapshot = bgrRedPixels.copyOf()
        val bgrRed = ArgbImage(width = size, height = size, pixels = bgrRedPixels)

        val rgbResult = ImagePreprocessor.preprocess(rgbRed, PixelChannelOrder.Rgb)
        val bgrResult = ImagePreprocessor.preprocess(bgrRed, PixelChannelOrder.Bgr)

        assertArrayEquals(rgbResult.input, bgrResult.input, 0f)
        assertEquals(1f, bgrResult.input[0], 0f)
        assertEquals(0f, bgrResult.input[1], 0f)
        assertEquals(0f, bgrResult.input[2], 0f)
        assertArrayEquals(snapshot, bgrRedPixels)
    }

    @Test
    fun normalizeToRgbFloat_knownPixelMapsChannelsInRgbOrder() {
        val result = ImagePreprocessor.normalizeToRgbFloat(
            intArrayOf(0xFF336699.toInt()),
        )

        assertArrayEquals(
            floatArrayOf(0x33 / 255f, 0x66 / 255f, 0x99 / 255f),
            result,
            0f,
        )
    }

    @Test
    fun normalizeToRgbFloat_mixedWhiteBlackAndEmpty() {
        val result = ImagePreprocessor.normalizeToRgbFloat(
            intArrayOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt()),
        )

        assertArrayEquals(
            floatArrayOf(1f, 1f, 1f, 0f, 0f, 0f),
            result,
            0f,
        )
        assertEquals(0, ImagePreprocessor.normalizeToRgbFloat(IntArray(0)).size)
    }

    @Test
    fun preprocess_customTargetSizeAndPadding_forwardsTransformMetadata() {
        val source = ArgbImage(
            width = 128,
            height = 64,
            pixels = IntArray(128 * 64) {
                0xFF112233.toInt() // R=0x11, G=0x22, B=0x33
            },
        )

        val result = ImagePreprocessor.preprocess(
            source = source,
            targetSize = 32,
            paddingRgb = 0,
        )

        assertEquals(32, result.width)
        assertEquals(32, result.height)
        assertEquals(32 * 32 * 3, result.input.size)
        assertArrayEquals(intArrayOf(1, 32, 32, 3), result.inputShape)
        assertEquals(0.25f, result.scale, 1e-6f)
        assertEquals(0, result.padX)
        assertEquals(8, result.padY)
        assertEquals(128, result.sourceWidth)
        assertEquals(64, result.sourceHeight)

        assertArrayEquals(
            floatArrayOf(0f, 0f, 0f),
            floatArrayOf(result.input[0], result.input[1], result.input[2]),
            0f,
        )
        val center = (16 * 32 + 16) * 3
        assertEquals(0x11 / 255f, result.input[center], 1e-6f)
        assertEquals(0x22 / 255f, result.input[center + 1], 1e-6f)
        assertEquals(0x33 / 255f, result.input[center + 2], 1e-6f)
    }
}

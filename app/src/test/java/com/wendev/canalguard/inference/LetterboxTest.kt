package com.wendev.canalguard.inference

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class LetterboxTest {

    private val greyPadding = 0xFF727272.toInt()

    @Test
    fun landscape1280x720_letterboxesTo640WithVerticalPadding() {
        val sourceColor = 0xFF336699.toInt()
        val result = Letterbox.letterbox(solidImage(1280, 720, sourceColor))

        assertEquals(640, result.width)
        assertEquals(640, result.height)
        assertEquals(640 * 640, result.pixels.size)
        assertEquals(0.5f, result.scale, 1e-6f)
        assertEquals(640, result.resizedWidth)
        assertEquals(360, result.resizedHeight)
        assertEquals(0, result.padX)
        assertEquals(140, result.padY)
        assertEquals(1280, result.sourceWidth)
        assertEquals(720, result.sourceHeight)

        for (y in 0 until 140) {
            for (x in 0 until 640) {
                assertEquals("Top padding at ($x,$y)", greyPadding, result.pixel(x, y))
            }
        }
        for (y in 140 until 500) {
            for (x in 0 until 640) {
                assertEquals("Content at ($x,$y)", sourceColor, result.pixel(x, y))
            }
        }
        for (y in 500 until 640) {
            for (x in 0 until 640) {
                assertEquals("Bottom padding at ($x,$y)", greyPadding, result.pixel(x, y))
            }
        }
    }

    @Test
    fun portrait720x1280_letterboxesTo640WithHorizontalPadding() {
        val sourceColor = 0xFFCC8800.toInt()
        val result = Letterbox.letterbox(solidImage(720, 1280, sourceColor))

        assertEquals(0.5f, result.scale, 1e-6f)
        assertEquals(360, result.resizedWidth)
        assertEquals(640, result.resizedHeight)
        assertEquals(140, result.padX)
        assertEquals(0, result.padY)
        assertEquals(720, result.sourceWidth)
        assertEquals(1280, result.sourceHeight)

        for (y in 0 until 640) {
            for (x in 0 until 140) {
                assertEquals("Left padding at ($x,$y)", greyPadding, result.pixel(x, y))
            }
            for (x in 140 until 500) {
                assertEquals("Content at ($x,$y)", sourceColor, result.pixel(x, y))
            }
            for (x in 500 until 640) {
                assertEquals("Right padding at ($x,$y)", greyPadding, result.pixel(x, y))
            }
        }
    }

    @Test
    fun square640x640_matchesSourceExactlyWithoutPadding() {
        val width = 640
        val height = 640
        val pixels = IntArray(width * height) { index ->
            0xFF000000.toInt() or ((index * 31) and 0xFFFFFF)
        }
        val source = ArgbImage(width, height, pixels)
        val snapshot = pixels.copyOf()

        val result = Letterbox.letterbox(source)

        assertEquals(1f, result.scale, 0f)
        assertEquals(640, result.resizedWidth)
        assertEquals(640, result.resizedHeight)
        assertEquals(0, result.padX)
        assertEquals(0, result.padY)
        assertEquals(640, result.sourceWidth)
        assertEquals(640, result.sourceHeight)
        assertArrayEquals(snapshot, result.pixels)
        assertArrayEquals(snapshot, source.pixels)
    }

    @Test
    fun customPaddingColor_isAppliedToPaddingBands() {
        val result = Letterbox.letterbox(
            source = solidImage(1280, 720, 0xFF102030.toInt()),
            paddingRgb = 0,
        )

        assertEquals(0xFF000000.toInt(), result.pixel(0, 0))
        assertEquals(0xFF000000.toInt(), result.pixel(639, 639))
        assertEquals(0xFF102030.toInt(), result.pixel(320, 320))
    }

    @Test
    fun paddingColorArgb_formatsOpaqueGreyLevels() {
        assertEquals(greyPadding, Letterbox.paddingColorArgb())
        assertEquals(greyPadding, Letterbox.paddingColorArgb(114))
        assertEquals(0xFF000000.toInt(), Letterbox.paddingColorArgb(0))
        assertEquals(0xFFFFFFFF.toInt(), Letterbox.paddingColorArgb(255))
    }

    @Test
    fun paddingColorArgb_rejectsOutOfRangeValues() {
        assertIllegalArgument { Letterbox.paddingColorArgb(-1) }
        assertIllegalArgument { Letterbox.paddingColorArgb(256) }
    }

    @Test
    fun nonMultipleDimensions_roundResizeAndKeepGreyBands() {
        val sourceColor = 0xFFAA5511.toInt()
        val result = Letterbox.letterbox(solidImage(1000, 667, sourceColor))

        assertEquals(0.64f, result.scale, 1e-6f)
        assertEquals(640, result.resizedWidth)
        assertEquals(427, result.resizedHeight)
        assertEquals(0, result.padX)
        assertEquals(106, result.padY)
        assertEquals(1000, result.sourceWidth)
        assertEquals(667, result.sourceHeight)
        assertEquals(640 * 640, result.pixels.size)

        assertEquals(greyPadding, result.pixel(320, 0))
        assertEquals(greyPadding, result.pixel(320, 105))
        assertEquals(sourceColor, result.pixel(320, 106))
        assertEquals(sourceColor, result.pixel(320, 532))
        assertEquals(greyPadding, result.pixel(320, 533))
        assertEquals(greyPadding, result.pixel(320, 639))
    }

    @Test
    fun oddPaddingDifference_centersContentWithExtraPixelOnBottom() {
        val sourceColor = 0xFF224466.toInt()
        val result = Letterbox.letterbox(solidImage(100, 50, sourceColor), targetSize = 10)

        assertEquals(0.1f, result.scale, 1e-6f)
        assertEquals(10, result.resizedWidth)
        assertEquals(5, result.resizedHeight)
        assertEquals(0, result.padX)
        assertEquals(2, result.padY)

        for (y in 0 until 10) {
            val expected = if (y in 2..6) sourceColor else greyPadding
            for (x in 0 until 10) {
                assertEquals("Pixel at ($x,$y)", expected, result.pixel(x, y))
            }
        }
    }

    @Test
    fun bilinearInterpolation_blendsNeighboringPixelsDeterministically() {
        val source = ArgbImage(
            width = 2,
            height = 2,
            pixels = intArrayOf(
                0xFFFF0000.toInt(), // top-left red
                0xFF00FF00.toInt(), // top-right green
                0xFF0000FF.toInt(), // bottom-left blue
                0xFFFFFFFF.toInt(), // bottom-right white
            ),
        )
        val result = Letterbox.letterbox(source, targetSize = 3)

        assertEquals(1.5f, result.scale, 0f)
        assertEquals(3, result.resizedWidth)
        assertEquals(3, result.resizedHeight)
        assertEquals(0, result.padX)
        assertEquals(0, result.padY)

        assertEquals(0xFFFF0000.toInt(), result.pixel(0, 0))
        assertEquals(0xFF00FF00.toInt(), result.pixel(2, 0))
        assertEquals(0xFF0000FF.toInt(), result.pixel(0, 2))
        assertEquals(0xFFFFFFFF.toInt(), result.pixel(2, 2))
        assertEquals(0xFF808080.toInt(), result.pixel(1, 1))
    }

    @Test
    fun letterbox_rejectsInvalidInputs() {
        assertIllegalArgument { Letterbox.letterbox(ArgbImage(0, 0, IntArray(0))) }
        assertIllegalArgument { Letterbox.letterbox(ArgbImage(-1, 10, IntArray(0))) }
        assertIllegalArgument { Letterbox.letterbox(ArgbImage(10, 0, IntArray(0))) }
        assertIllegalArgument { Letterbox.letterbox(ArgbImage(2, 2, IntArray(3))) }
        assertIllegalArgument { Letterbox.letterbox(ArgbImage(2, 2, IntArray(5))) }
        assertIllegalArgument {
            Letterbox.letterbox(solidImage(2, 2, 0xFFFFFFFF.toInt()), targetSize = 0)
        }
        assertIllegalArgument {
            Letterbox.letterbox(solidImage(2, 2, 0xFFFFFFFF.toInt()), targetSize = -640)
        }
        assertIllegalArgument {
            Letterbox.letterbox(solidImage(2, 2, 0xFFFFFFFF.toInt()), paddingRgb = -1)
        }
        assertIllegalArgument {
            Letterbox.letterbox(solidImage(2, 2, 0xFFFFFFFF.toInt()), paddingRgb = 256)
        }
    }

    private fun solidImage(width: Int, height: Int, color: Int): ArgbImage =
        ArgbImage(width, height, IntArray(width * height) { color })

    private fun LetterboxResult.pixel(x: Int, y: Int): Int = pixels[y * width + x]

    private inline fun assertIllegalArgument(block: () -> Unit) {
        try {
            block()
            fail("Expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            // Expected.
        }
    }
}

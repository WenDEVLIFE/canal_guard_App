package com.wendev.canalguard.inference

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class ColorConverterTest {

    @Test
    fun bgrToRgb_swapsTripleBytesWithoutMutatingInput() {
        val input = byteArrayOf(10, 20, 30)
        val result = ColorConverter.bgrToRgb(input)

        assertArrayEquals(byteArrayOf(30, 20, 10), result)
        assertArrayEquals(byteArrayOf(10, 20, 30), input)
    }

    @Test
    fun rgbToBgr_swapsTripleBytesWithoutMutatingInput() {
        val input = byteArrayOf(30, 20, 10)
        val result = ColorConverter.rgbToBgr(input)

        assertArrayEquals(byteArrayOf(10, 20, 30), result)
        assertArrayEquals(byteArrayOf(30, 20, 10), input)
    }

    @Test
    fun byteSwaps_handleMultipleTriples() {
        val input = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9)
        val expected = byteArrayOf(3, 2, 1, 6, 5, 4, 9, 8, 7)

        assertArrayEquals(expected, ColorConverter.bgrToRgb(input))
        assertArrayEquals(expected, ColorConverter.rgbToBgr(input))
        assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9), input)
    }

    @Test
    fun byteSwaps_acceptEmptyArray() {
        assertEquals(0, ColorConverter.bgrToRgb(ByteArray(0)).size)
        assertEquals(0, ColorConverter.rgbToBgr(ByteArray(0)).size)
    }

    @Test
    fun byteSwaps_rejectNonMultipleOfThree() {
        assertIllegalArgument { ColorConverter.bgrToRgb(byteArrayOf(1)) }
        assertIllegalArgument { ColorConverter.rgbToBgr(byteArrayOf(1, 2)) }
        assertIllegalArgument { ColorConverter.bgrToRgb(byteArrayOf(1, 2, 3, 4)) }
        assertIllegalArgument { ColorConverter.rgbToBgr(byteArrayOf(1, 2, 3, 4, 5)) }
    }

    @Test
    fun intSwaps_swapRedAndBluePreservingAlpha() {
        val red = 0xFFFF0000.toInt()
        val blue = 0xFF0000FF.toInt()

        assertArrayEquals(intArrayOf(blue), ColorConverter.bgrToRgb(intArrayOf(red)))
        assertArrayEquals(intArrayOf(red), ColorConverter.bgrToRgb(intArrayOf(blue)))
        assertArrayEquals(intArrayOf(blue), ColorConverter.rgbToBgr(intArrayOf(red)))
        assertArrayEquals(intArrayOf(red), ColorConverter.rgbToBgr(intArrayOf(blue)))
    }

    @Test
    fun intSwaps_preserveAlphaAndGreenAcrossPixels() {
        val input = intArrayOf(
            0xFF336699.toInt(),
            0x80112233.toInt(),
            0x00FEDCBA.toInt(),
        )
        val expected = intArrayOf(
            0xFF996633.toInt(),
            0x80332211.toInt(),
            0x00BADCFE.toInt(),
        )

        assertArrayEquals(expected, ColorConverter.bgrToRgb(input))
        assertArrayEquals(expected, ColorConverter.rgbToBgr(input))
        assertArrayEquals(
            intArrayOf(
                0xFF336699.toInt(),
                0x80112233.toInt(),
                0x00FEDCBA.toInt(),
            ),
            input,
        )
    }

    @Test
    fun intSwaps_areSymmetricAndHandleEmptyArray() {
        val pixels = intArrayOf(0xFF102030.toInt(), 0x40010203.toInt())
        val swapped = ColorConverter.bgrToRgb(pixels)
        assertArrayEquals(pixels, ColorConverter.rgbToBgr(swapped))
        assertEquals(0, ColorConverter.bgrToRgb(IntArray(0)).size)
    }

    private inline fun assertIllegalArgument(block: () -> Unit) {
        try {
            block()
            fail("Expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            // Expected.
        }
    }
}

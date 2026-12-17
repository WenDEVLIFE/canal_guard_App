package com.wendev.canalguard.inference

/**
 * Pure channel-order swaps between BGR and RGB.
 *
 * Byte-array helpers work on tightly packed RGB/BGR triples (`size % 3 == 0`).
 * Int-array helpers work on Android `ARGB_8888` pixels (`0xAARRGGBB`) and preserve
 * alpha while swapping red (bits 16-23) and blue (bits 0-7). All functions return
 * a new array and leave their input untouched.
 *
 * [ArgbImage.pixels] are `ARGB_8888` ints; `PixelChannelOrder.Bgr` means the int's
 * red and blue channels are currently swapped (BGR layout), so [bgrToRgb] converts
 * them back to RGB order before normalization.
 */
object ColorConverter {

    fun bgrToRgb(bgr: ByteArray): ByteArray = swapByteTriples(bgr)

    fun rgbToBgr(rgb: ByteArray): ByteArray = swapByteTriples(rgb)

    fun bgrToRgb(pixels: IntArray): IntArray = swapIntChannels(pixels)

    fun rgbToBgr(pixels: IntArray): IntArray = swapIntChannels(pixels)

    private fun swapByteTriples(source: ByteArray): ByteArray {
        require(source.size % 3 == 0) {
            "Channel data must contain complete RGB/BGR triples, was ${source.size} bytes"
        }
        val result = ByteArray(source.size)
        var index = 0
        while (index < source.size) {
            result[index] = source[index + 2]
            result[index + 1] = source[index + 1]
            result[index + 2] = source[index]
            index += 3
        }
        return result
    }

    private fun swapIntChannels(pixels: IntArray): IntArray {
        val result = IntArray(pixels.size)
        for (index in pixels.indices) {
            val pixel = pixels[index]
            val alpha = (pixel ushr 24) and 0xFF
            val red = (pixel shr 16) and 0xFF
            val green = (pixel shr 8) and 0xFF
            val blue = pixel and 0xFF
            result[index] = (alpha shl 24) or (blue shl 16) or (green shl 8) or red
        }
        return result
    }
}

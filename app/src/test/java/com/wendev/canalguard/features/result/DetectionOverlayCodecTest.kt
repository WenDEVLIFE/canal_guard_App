package com.wendev.canalguard.features.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionOverlayCodecTest {

    @Test
    fun encodeEmpty_returnsNull() {
        assertNull(encodeDetectionOverlays(emptyList()))
    }

    @Test
    fun roundTrip_preservesOrderAndValues() {
        val boxes = listOf(
            DetectionOverlay(left = 0.1f, top = 0.2f, right = 0.3f, bottom = 0.4f),
            DetectionOverlay(left = 0.55f, top = 0.15f, right = 0.95f, bottom = 0.85f),
            DetectionOverlay(left = 0f, top = 0f, right = 1f, bottom = 1f),
        )

        val encoded = encodeDetectionOverlays(boxes)
        assertEquals("0.1,0.2,0.3,0.4;0.55,0.15,0.95,0.85;0.0,0.0,1.0,1.0", encoded)

        val decoded = decodeDetectionOverlays(encoded)
        assertEquals(boxes.size, decoded.size)
        boxes.zip(decoded).forEach { (expected, actual) ->
            assertEquals(expected.left, actual.left, 1e-6f)
            assertEquals(expected.top, actual.top, 1e-6f)
            assertEquals(expected.right, actual.right, 1e-6f)
            assertEquals(expected.bottom, actual.bottom, 1e-6f)
        }
    }

    @Test
    fun decodeNullOrBlank_returnsEmpty() {
        assertTrue(decodeDetectionOverlays(null).isEmpty())
        assertTrue(decodeDetectionOverlays("").isEmpty())
        assertTrue(decodeDetectionOverlays("   ").isEmpty())
    }

    @Test
    fun decode_dropsMalformedEntriesAndKeepsValidOnesInOrder() {
        val raw = listOf(
            "0.1,0.2,0.3", // too few parts
            "0.1,0.2,0.3,0.4,0.5", // too many parts
            "a,0.2,0.3,0.4", // non-numeric
            "NaN,0.2,0.3,0.4", // non-finite
            "0.1,0.2,Infinity,0.4", // non-finite
            "-0.1,0.2,0.3,0.4", // out of range
            "0.1,0.2,1.1,0.4", // out of range
            "0.2,0.2,0.2,0.4", // collapsed width
            "0.1,0.3,0.4,0.3", // collapsed height
            "0.4,0.2,0.3,0.5", // reversed horizontally
            "0.1,0.5,0.3,0.4", // reversed vertically
            "", // blank entry
            "0.1,0.2,0.3,0.4", // valid #1
            "0.6,0.1,0.9,0.8", // valid #2
        ).joinToString(";")

        val decoded = decodeDetectionOverlays(raw)

        assertEquals(
            listOf(
                DetectionOverlay(left = 0.1f, top = 0.2f, right = 0.3f, bottom = 0.4f),
                DetectionOverlay(left = 0.6f, top = 0.1f, right = 0.9f, bottom = 0.8f),
            ),
            decoded,
        )
    }
}

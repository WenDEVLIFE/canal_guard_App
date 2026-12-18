package com.wendev.canalguard.features.assignments

import org.junit.Assert.assertEquals
import org.junit.Test

class LocationMapsTest {
    @Test
    fun geoUri_withLabel_encodesSpacesAndWrapsLabel() {
        assertEquals(
            "geo:7.0409879,125.5738755?q=7.0409879,125.5738755(Matina%20Aplaya)",
            buildGeoMapUri(7.0409879, 125.5738755, "Matina Aplaya"),
        )
    }

    @Test
    fun geoUri_withoutLabel_isPlain() {
        assertEquals(
            "geo:7.0409879,125.5738755?q=7.0409879,125.5738755",
            buildGeoMapUri(7.0409879, 125.5738755),
        )
    }

    @Test
    fun geoUri_withNullLabel_isPlain() {
        assertEquals(
            "geo:7.0409879,125.5738755?q=7.0409879,125.5738755",
            buildGeoMapUri(7.0409879, 125.5738755, null),
        )
    }

    @Test
    fun geoUri_withBlankLabel_isPlain() {
        assertEquals(
            "geo:7.0409879,125.5738755?q=7.0409879,125.5738755",
            buildGeoMapUri(7.0409879, 125.5738755, "   "),
        )
    }

    @Test
    fun geoUri_trimsLabelWhitespace() {
        assertEquals(
            "geo:7.0409879,125.5738755?q=7.0409879,125.5738755(Matina%20Aplaya)",
            buildGeoMapUri(7.0409879, 125.5738755, "  Matina Aplaya  "),
        )
    }

    @Test
    fun geoUri_encodesReservedCharactersInLabel() {
        assertEquals(
            "geo:7.0409879,125.5738755?q=7.0409879,125.5738755(Brgy.%20Matina%20%26%20Aplaya)",
            buildGeoMapUri(7.0409879, 125.5738755, "Brgy. Matina & Aplaya"),
        )
    }

    @Test
    fun webUri_matchesGoogleMapsSearchUrl() {
        assertEquals(
            "https://www.google.com/maps/search/?api=1&query=7.0409879,125.5738755",
            buildWebMapUri(7.0409879, 125.5738755),
        )
    }
}

package com.wendev.canalguard.features.assignments

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

/** Builds a `geo:` URI with an optional URL-encoded place label in parentheses. */
internal fun buildGeoMapUri(latitude: Double, longitude: Double, label: String? = null): String {
    val base = "geo:$latitude,$longitude?q=$latitude,$longitude"
    val trimmedLabel = label?.trim().orEmpty()
    if (trimmedLabel.isEmpty()) return base
    val encodedLabel = URLEncoder.encode(trimmedLabel, Charsets.UTF_8.name()).replace("+", "%20")
    return "$base($encodedLabel)"
}

/** Builds a Google Maps web fallback URI that opens in a browser or the Maps app. */
internal fun buildWebMapUri(latitude: Double, longitude: Double): String =
    "https://www.google.com/maps/search/?api=1&query=$latitude,$longitude"

/**
 * Opens the coordinates in a maps app through a generic `geo:` chooser, falling back to
 * the Google Maps web URI when no maps app resolves or the chooser cannot be started.
 */
internal fun openLocationInMaps(context: Context, latitude: Double, longitude: Double, label: String) {
    val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildGeoMapUri(latitude, longitude, label)))
    val openedGeo = runCatching {
        if (geoIntent.resolveActivity(context.packageManager) != null) {
            val chooser = Intent.createChooser(geoIntent, "Open location in maps")
            if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } else {
            false
        }
    }.getOrDefault(false)
    if (openedGeo) return

    runCatching {
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildWebMapUri(latitude, longitude)))
        if (context !is Activity) webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(webIntent)
    }
}

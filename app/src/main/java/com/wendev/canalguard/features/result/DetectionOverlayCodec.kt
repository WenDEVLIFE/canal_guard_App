package com.wendev.canalguard.features.result

private const val ENTRY_SEPARATOR = ';'
private const val FIELD_SEPARATOR = ','

/**
 * Encodes normalized detection boxes into compact local-only text for Room.
 * Returns null when there are no boxes so the column stays NULL.
 */
internal fun encodeDetectionOverlays(overlays: List<DetectionOverlay>): String? {
    if (overlays.isEmpty()) return null
    return overlays.joinToString(ENTRY_SEPARATOR.toString()) { box ->
        listOf(box.left.toString(), box.top.toString(), box.right.toString(), box.bottom.toString())
            .joinToString(FIELD_SEPARATOR.toString())
    }
}

/**
 * Decodes [encodeDetectionOverlays] output. Null/blank input yields an empty list;
 * malformed entries are dropped silently while valid entries keep their order.
 */
internal fun decodeDetectionOverlays(raw: String?): List<DetectionOverlay> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(ENTRY_SEPARATOR).mapNotNull { entry ->
        val parts = entry.split(FIELD_SEPARATOR)
        if (parts.size != 4) return@mapNotNull null
        val values = parts.map { part -> part.trim().toFloatOrNull() }
        if (values.any { it == null || !it.isFinite() || it !in 0f..1f }) return@mapNotNull null
        val left = values[0]!!
        val top = values[1]!!
        val right = values[2]!!
        val bottom = values[3]!!
        if (right <= left || bottom <= top) return@mapNotNull null
        DetectionOverlay(left = left, top = top, right = right, bottom = bottom)
    }
}

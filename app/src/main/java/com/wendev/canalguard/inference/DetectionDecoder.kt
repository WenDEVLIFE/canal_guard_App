package com.wendev.canalguard.inference

/**
 * Decodes channel-major detector output `[1, C, 8400]` into source-photo [Detection]s.
 *
 * Layout (flat index `channel * ANCHORS + anchor`):
 * - channels `0..3`: box `(cx, cy, w, h)` in letterboxed 640×640 pixel space;
 * - channels `4..C-1`: per-class confidence scores already in `[0, 1]` (post-sigmoid).
 *
 * Decoding is pure Kotlin, leaves [output] untouched, and keeps detections in anchor order.
 */
object DetectionDecoder {
    const val DEFAULT_CONFIDENCE_THRESHOLD = 0.25f

    /**
     * Decodes [output] for [model] and maps kept boxes back to source photo space.
     *
     * An anchor is kept only when its box values and best class score are finite, its
     * width and height are positive, and its best score is strictly greater than
     * [confidenceThreshold]. Boxes are clamped to the source bounds; fully outside or
     * collapsed boxes are dropped.
     */
    fun decode(
        output: FloatArray,
        model: InferenceModel,
        scale: Float,
        padX: Float,
        padY: Float,
        sourceWidth: Int,
        sourceHeight: Int,
        confidenceThreshold: Float = DEFAULT_CONFIDENCE_THRESHOLD,
    ): List<Detection> {
        val outputChannels = DetectorTensorContract.outputChannels(model)
        val expectedSize = DetectorTensorContract.outputElementCount(model)
        require(output.size == expectedSize) {
            "output size ${output.size} does not match expected $expectedSize for ${model.name}"
        }
        require(confidenceThreshold in 0f..1f) {
            "confidenceThreshold must be in 0..1, was $confidenceThreshold"
        }
        require(scale > 0f && scale.isFinite()) {
            "scale must be finite and positive, was $scale"
        }
        require(padX.isFinite()) { "padX must be finite, was $padX" }
        require(padY.isFinite()) { "padY must be finite, was $padY" }
        require(sourceWidth > 0) { "sourceWidth must be positive, was $sourceWidth" }
        require(sourceHeight > 0) { "sourceHeight must be positive, was $sourceHeight" }

        val anchors = DetectorTensorContract.ANCHORS
        val classCount = outputChannels - 4
        val maxSourceX = sourceWidth.toFloat()
        val maxSourceY = sourceHeight.toFloat()
        val detections = mutableListOf<Detection>()

        for (anchor in 0 until anchors) {
            val rawCx = output[anchor]
            val rawCy = output[anchors + anchor]
            val rawW = output[2 * anchors + anchor]
            val rawH = output[3 * anchors + anchor]

            var bestClass = 0
            var bestScore = output[4 * anchors + anchor]
            for (classOffset in 1 until classCount) {
                val score = output[(4 + classOffset) * anchors + anchor]
                if (score > bestScore) {
                    bestScore = score
                    bestClass = classOffset
                }
            }

            if (!rawCx.isFinite() || !rawCy.isFinite() || !rawW.isFinite() || !rawH.isFinite()) {
                continue
            }
            if (rawW <= 0f || rawH <= 0f) continue
            if (!bestScore.isFinite() || bestScore <= confidenceThreshold) continue

            val cx = (rawCx - padX) / scale
            val cy = (rawCy - padY) / scale
            val width = rawW / scale
            val height = rawH / scale

            val left = (cx - width / 2f).coerceIn(0f, maxSourceX)
            val top = (cy - height / 2f).coerceIn(0f, maxSourceY)
            val right = (cx + width / 2f).coerceIn(0f, maxSourceX)
            val bottom = (cy + height / 2f).coerceIn(0f, maxSourceY)
            if (right <= left || bottom <= top) continue

            detections += Detection(
                cx = (left + right) / 2f,
                cy = (top + bottom) / 2f,
                width = right - left,
                height = bottom - top,
                confidence = bestScore,
                classId = bestClass,
            )
        }

        return detections
    }

    /** Decodes [output] using the transform metadata carried by [preprocessed]. */
    fun decode(
        output: FloatArray,
        model: InferenceModel,
        preprocessed: PreprocessedImage,
        confidenceThreshold: Float = DEFAULT_CONFIDENCE_THRESHOLD,
    ): List<Detection> = decode(
        output = output,
        model = model,
        scale = preprocessed.scale,
        padX = preprocessed.padX.toFloat(),
        padY = preprocessed.padY.toFloat(),
        sourceWidth = preprocessed.sourceWidth,
        sourceHeight = preprocessed.sourceHeight,
        confidenceThreshold = confidenceThreshold,
    )
}

package com.wendev.canalguard.assessment

import kotlin.math.round

/**
 * Pixel-accurate damage coverage aggregation ported verbatim from Python
 * `src/assessment/coverage.py`.
 *
 * Accepted boxes are clipped to the frame, rounded to integer pixel edges, and stamped
 * into a single `IntArray(width * height)` label buffer (`label = classId + 1`, `0` means
 * background) in ascending `classId` order. In overlapping regions the higher `classId`
 * wins, so the per-class pixel counts form a partition of the covered pixels.
 */
object CoverageCalculator {
    fun calculateDamageCoverage(
        detections: List<CoverageDetection>,
        imageWidth: Int,
        imageHeight: Int,
    ): CoverageResult {
        if (imageWidth <= 0) {
            throw IllegalArgumentException("image_width must be a positive integer.")
        }
        if (imageHeight <= 0) {
            throw IllegalArgumentException("image_height must be a positive integer.")
        }

        val prepared = ArrayList<PreparedDetection>()
        for (detection in detections) {
            val box = detection.boundingBox
            val x1 = box.x1
            val y1 = box.y1
            val x2 = box.x2
            val y2 = box.y2
            val confidence = detection.confidence

            if (!x1.isFinite() || !y1.isFinite() || !x2.isFinite() || !y2.isFinite() ||
                !confidence.isFinite()
            ) {
                continue
            }

            val clipped = clipBoxToFrame(x1, y1, x2, y2, imageWidth, imageHeight) ?: continue
            prepared.add(
                PreparedDetection(
                    classId = detection.classId,
                    className = detection.className,
                    confidence = confidence,
                    pixelBox = clipped,
                )
            )
        }

        val imageArea = imageWidth.toDouble() * imageHeight.toDouble()
        val labels = IntArray(imageWidth * imageHeight)

        val classStats = LinkedHashMap<Int, ClassStats>()

        for (detection in prepared.sortedBy { it.classId }) {
            val label = detection.classId + 1
            val box = detection.pixelBox
            for (y in box.y1 until box.y2) {
                val rowOffset = y * imageWidth
                for (x in box.x1 until box.x2) {
                    labels[rowOffset + x] = label
                }
            }

            val stats = classStats.getOrPut(detection.classId) {
                ClassStats(
                    className = detection.className,
                    boxCount = 0,
                    confidences = ArrayList(),
                )
            }
            stats.boxCount += 1
            stats.confidences.add(detection.confidence)
        }

        val maxLabel = (classStats.keys.maxOrNull() ?: -1) + 1
        val counts = IntArray(maxLabel + 1)
        for (label in labels) {
            if (label in counts.indices) {
                counts[label] += 1
            }
        }

        val perClass = LinkedHashMap<Int, ClassCoverage>()
        for (classId in classStats.keys.sorted()) {
            val stats = classStats.getValue(classId)
            val coveragePixels = counts.getOrElse(classId + 1) { 0 }
            val coverageRatio = coveragePixels / imageArea
            perClass[classId] = ClassCoverage(
                classId = classId,
                className = stats.className,
                coveragePixels = coveragePixels,
                coverageRatio = coverageRatio,
                coveragePercentage = coverageRatio * 100.0,
                boxCount = stats.boxCount,
                maxConfidence = stats.confidences.max(),
                meanConfidence = stats.confidences.sum() / stats.boxCount,
            )
        }

        val totalCoveragePixels = perClass.values.sumOf { it.coveragePixels }
        val totalCoverageRatio = totalCoveragePixels / imageArea

        return CoverageResult(
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            totalCoveragePixels = totalCoveragePixels,
            totalCoverageRatio = totalCoverageRatio,
            totalCoveragePercentage = totalCoverageRatio * 100.0,
            perClass = perClass,
        )
    }

    private fun clipBoxToFrame(
        rawX1: Double,
        rawY1: Double,
        rawX2: Double,
        rawY2: Double,
        imageWidth: Int,
        imageHeight: Int,
    ): PixelBox? {
        val x1 = rawX1.coerceIn(0.0, imageWidth.toDouble())
        val y1 = rawY1.coerceIn(0.0, imageHeight.toDouble())
        val x2 = rawX2.coerceIn(0.0, imageWidth.toDouble())
        val y2 = rawY2.coerceIn(0.0, imageHeight.toDouble())

        val pixelX1 = roundAndClamp(x1, imageWidth)
        val pixelY1 = roundAndClamp(y1, imageHeight)
        val pixelX2 = roundAndClamp(x2, imageWidth)
        val pixelY2 = roundAndClamp(y2, imageHeight)

        if (pixelX2 <= pixelX1 || pixelY2 <= pixelY1) {
            return null
        }

        return PixelBox(pixelX1, pixelY1, pixelX2, pixelY2)
    }

    private fun roundAndClamp(value: Double, max: Int): Int =
        round(value).toInt().coerceIn(0, max)

    private data class PixelBox(
        val x1: Int,
        val y1: Int,
        val x2: Int,
        val y2: Int,
    )

    private data class PreparedDetection(
        val classId: Int,
        val className: String,
        val confidence: Double,
        val pixelBox: PixelBox,
    )

    private class ClassStats(
        val className: String,
        var boxCount: Int,
        val confidences: MutableList<Double>,
    )
}

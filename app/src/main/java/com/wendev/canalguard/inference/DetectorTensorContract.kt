package com.wendev.canalguard.inference

/**
 * Tensor shape contract for the bundled LiteRT detector models.
 *
 * Verified from the four assets under `app/src/main/assets/`:
 * - Input (all models): `(1, 640, 640, 3)` float32, NHWC, RGB, normalized `[0, 1]`.
 * - Damage output (`damage_*`): `(1, 6, 8400)` float32.
 * - Waste output (`waste_*`): `(1, 5, 8400)` float32.
 */
object DetectorTensorContract {
    const val INPUT_SIZE = 640
    const val INPUT_CHANNELS = 3
    const val ANCHORS = 8400

    val inputShape: IntArray = intArrayOf(1, INPUT_SIZE, INPUT_SIZE, INPUT_CHANNELS)
    const val INPUT_ELEMENT_COUNT: Int = 1 * INPUT_SIZE * INPUT_SIZE * INPUT_CHANNELS

    /** Number of output channels per anchor: 6 for Damage, 5 for Waste. */
    fun outputChannels(model: InferenceModel): Int = when (model) {
        InferenceModel.Damage -> 6
        InferenceModel.Waste -> 5
    }

    /** Detector output shape `[1, channels, anchors]`; channels depend on [model]. */
    fun outputShape(model: InferenceModel): IntArray =
        intArrayOf(1, outputChannels(model), ANCHORS)

    /** Flat number of float elements in the detector output tensor for [model]. */
    fun outputElementCount(model: InferenceModel): Int =
        outputChannels(model) * ANCHORS
}

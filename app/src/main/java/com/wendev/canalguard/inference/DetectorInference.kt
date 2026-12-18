package com.wendev.canalguard.inference

/** Resident detector handle that executes one float32 inference call. */
interface DetectorModelInterpreter : ModelInterpreter {
    fun runInference(input: FloatArray, output: FloatArray)
}

/**
 * Runs one single-threaded detector inference per photo through [ModelLifecycle],
 * decodes channel-major boxes into source-photo space, and applies per-class NMS.
 *
 * [ModelLifecycle] keeps at most one interpreter resident and serializes scans, so the
 * resident detector is reused across photos of the same model and a model switch waits
 * for any in-flight scan before closing the old interpreter.
 */
class DetectorInference(
    private val lifecycle: ModelLifecycle,
    private val confidenceThreshold: Float = DetectionDecoder.DEFAULT_CONFIDENCE_THRESHOLD,
    private val iouThreshold: Float = Nms.DEFAULT_IOU_THRESHOLD,
) {
    init {
        require(confidenceThreshold in 0f..1f) {
            "confidenceThreshold must be in 0..1, was $confidenceThreshold"
        }
        require(iouThreshold in 0f..1f) {
            "iouThreshold must be in 0..1, was $iouThreshold"
        }
    }

    /**
     * Selects [model] (reusing it when already resident) and executes exactly one
     * single-threaded interpreter run for [preprocessed] inside one lifecycle scan;
     * decodes boxes into source-photo space and applies per-class NMS.
     */
    suspend fun detect(
        model: InferenceModel,
        preprocessed: PreprocessedImage,
    ): List<Detection> {
        require(preprocessed.input.size == DetectorTensorContract.INPUT_ELEMENT_COUNT) {
            "preprocessed input size ${preprocessed.input.size} does not match expected " +
                DetectorTensorContract.INPUT_ELEMENT_COUNT
        }
        require(preprocessed.width == DetectorTensorContract.INPUT_SIZE) {
            "preprocessed width ${preprocessed.width} does not match expected " +
                DetectorTensorContract.INPUT_SIZE
        }
        require(preprocessed.height == DetectorTensorContract.INPUT_SIZE) {
            "preprocessed height ${preprocessed.height} does not match expected " +
                DetectorTensorContract.INPUT_SIZE
        }

        lifecycle.selectModel(model).getOrThrow()

        return lifecycle.scan { interpreter ->
            val detector = interpreter as? DetectorModelInterpreter
                ?: throw ModelLifecycleException(
                    "Resident interpreter does not support detection inference.",
                )
            val output = FloatArray(DetectorTensorContract.outputElementCount(model))
            detector.runInference(preprocessed.input, output)
            val decoded = DetectionDecoder.decode(
                output = output,
                model = model,
                scale = preprocessed.scale,
                padX = preprocessed.padX.toFloat(),
                padY = preprocessed.padY.toFloat(),
                sourceWidth = preprocessed.sourceWidth,
                sourceHeight = preprocessed.sourceHeight,
                confidenceThreshold = confidenceThreshold,
            )
            Nms.apply(decoded, iouThreshold)
        }
    }
}

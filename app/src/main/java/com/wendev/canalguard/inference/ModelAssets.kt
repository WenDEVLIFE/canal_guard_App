package com.wendev.canalguard.inference

/** Selectable model weight precision. Dynamic int8 is the shipping default; float32 is a dev variant. */
enum class ModelPrecision { DynamicInt8, Float32 }

/** Maps each detector model and precision to its bundled asset filename. */
object ModelAssets {
    const val DAMAGE_DYNAMIC_INT8 = "damage_dynamic_int8.tflite"
    const val DAMAGE_FLOAT32 = "damage_float32.tflite"
    const val WASTE_DYNAMIC_INT8 = "waste_dynamic_int8.tflite"
    const val WASTE_FLOAT32 = "waste_float32.tflite"

    fun assetPath(
        model: InferenceModel,
        precision: ModelPrecision = ModelPrecision.DynamicInt8,
    ): String = when (model) {
        InferenceModel.Damage -> when (precision) {
            ModelPrecision.DynamicInt8 -> DAMAGE_DYNAMIC_INT8
            ModelPrecision.Float32 -> DAMAGE_FLOAT32
        }
        InferenceModel.Waste -> when (precision) {
            ModelPrecision.DynamicInt8 -> WASTE_DYNAMIC_INT8
            ModelPrecision.Float32 -> WASTE_FLOAT32
        }
    }

    val allAssetPaths: List<String> = listOf(
        DAMAGE_DYNAMIC_INT8,
        DAMAGE_FLOAT32,
        WASTE_DYNAMIC_INT8,
        WASTE_FLOAT32,
    )
}

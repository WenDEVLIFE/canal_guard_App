package com.wendev.canalguard.inference

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelAssetsTest {

    @Test
    fun assetPath_defaultsToDynamicInt8() {
        assertEquals("damage_dynamic_int8.tflite", ModelAssets.assetPath(InferenceModel.Damage))
        assertEquals("waste_dynamic_int8.tflite", ModelAssets.assetPath(InferenceModel.Waste))
    }

    @Test
    fun assetPath_dynamicInt8Explicit() {
        assertEquals(
            "damage_dynamic_int8.tflite",
            ModelAssets.assetPath(InferenceModel.Damage, ModelPrecision.DynamicInt8),
        )
        assertEquals(
            "waste_dynamic_int8.tflite",
            ModelAssets.assetPath(InferenceModel.Waste, ModelPrecision.DynamicInt8),
        )
    }

    @Test
    fun assetPath_float32() {
        assertEquals(
            "damage_float32.tflite",
            ModelAssets.assetPath(InferenceModel.Damage, ModelPrecision.Float32),
        )
        assertEquals(
            "waste_float32.tflite",
            ModelAssets.assetPath(InferenceModel.Waste, ModelPrecision.Float32),
        )
    }

    @Test
    fun allAssetPaths_listsExactlyTheFourBundledModels() {
        assertEquals(
            listOf(
                "damage_dynamic_int8.tflite",
                "damage_float32.tflite",
                "waste_dynamic_int8.tflite",
                "waste_float32.tflite",
            ),
            ModelAssets.allAssetPaths,
        )
        assertEquals(4, ModelAssets.allAssetPaths.toSet().size)
    }

    @Test
    fun allAssetPaths_excludesFullIntegerQuant() {
        assertFalse(ModelAssets.allAssetPaths.any { "full_integer_quant" in it })
        assertTrue(ModelAssets.allAssetPaths.none { it.contains("full") })
    }
}

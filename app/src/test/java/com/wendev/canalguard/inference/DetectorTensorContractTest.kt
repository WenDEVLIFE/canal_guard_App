package com.wendev.canalguard.inference

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DetectorTensorContractTest {

    @Test
    fun inputShape_matchesVerifiedModelInput() {
        assertArrayEquals(
            intArrayOf(1, 640, 640, 3),
            DetectorTensorContract.inputShape,
        )
        assertEquals(640, DetectorTensorContract.INPUT_SIZE)
        assertEquals(3, DetectorTensorContract.INPUT_CHANNELS)
    }

    @Test
    fun inputElementCount_matchesShapeProduct() {
        assertEquals(1_228_800, DetectorTensorContract.INPUT_ELEMENT_COUNT)
        assertEquals(
            DetectorTensorContract.inputShape.fold(1) { product, dimension -> product * dimension },
            DetectorTensorContract.INPUT_ELEMENT_COUNT,
        )
    }

    @Test
    fun damageModel_contractMatchesVerifiedOutputShape() {
        assertEquals(6, DetectorTensorContract.outputChannels(InferenceModel.Damage))
        assertArrayEquals(
            intArrayOf(1, 6, 8400),
            DetectorTensorContract.outputShape(InferenceModel.Damage),
        )
    }

    @Test
    fun wasteModel_contractMatchesVerifiedOutputShape() {
        assertEquals(5, DetectorTensorContract.outputChannels(InferenceModel.Waste))
        assertArrayEquals(
            intArrayOf(1, 5, 8400),
            DetectorTensorContract.outputShape(InferenceModel.Waste),
        )
    }

    @Test
    fun outputElementCount_matchesShapeProduct() {
        assertEquals(
            6 * 8400,
            DetectorTensorContract.outputElementCount(InferenceModel.Damage),
        )
        assertEquals(
            5 * 8400,
            DetectorTensorContract.outputElementCount(InferenceModel.Waste),
        )
        assertEquals(
            DetectorTensorContract.outputShape(InferenceModel.Damage)
                .fold(1) { product, dimension -> product * dimension },
            DetectorTensorContract.outputElementCount(InferenceModel.Damage),
        )
        assertEquals(
            DetectorTensorContract.outputShape(InferenceModel.Waste)
                .fold(1) { product, dimension -> product * dimension },
            DetectorTensorContract.outputElementCount(InferenceModel.Waste),
        )
    }

    @Test
    fun anchorsConstant_matchesVerifiedOutputShape() {
        assertEquals(8400, DetectorTensorContract.ANCHORS)
        assertEquals(
            DetectorTensorContract.ANCHORS,
            DetectorTensorContract.outputShape(InferenceModel.Damage)[2],
        )
        assertEquals(
            DetectorTensorContract.ANCHORS,
            DetectorTensorContract.outputShape(InferenceModel.Waste)[2],
        )
        assertNotEquals(
            DetectorTensorContract.outputShape(InferenceModel.Damage)[1],
            DetectorTensorContract.outputShape(InferenceModel.Waste)[1],
        )
    }
}

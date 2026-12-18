package com.wendev.canalguard.inference

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectorInferenceTest {

    private val anchors = DetectorTensorContract.ANCHORS

    private class FakeDetectorInterpreter(
        val model: InferenceModel,
        private val onClose: (FakeDetectorInterpreter) -> Unit,
    ) : DetectorModelInterpreter {
        var closed = false
            private set
        var runCalls = 0
            private set
        var lastInput: FloatArray? = null
            private set
        var lastOutputSize: Int = 0
            private set
        var outputProvider: ((InferenceModel, Int) -> FloatArray)? = null

        override fun runInference(input: FloatArray, output: FloatArray) {
            runCalls++
            lastInput = input
            lastOutputSize = output.size
            val produced = outputProvider?.invoke(model, runCalls - 1)
                ?: error("No output configured for ${model.name}")
            require(produced.size == output.size) {
                "Fake output size ${produced.size} != ${
                    output.size
                }"
            }
            produced.copyInto(output)
        }

        override fun close() {
            if (closed) return
            closed = true
            onClose(this)
        }
    }

    private class FakeLoader : ModelInterpreterLoader {
        val events = mutableListOf<String>()
        val interpreters = mutableListOf<FakeDetectorInterpreter>()
        var activeCount = 0
            private set
        var maxActiveCount = 0
            private set
        var loadCount = 0
            private set
        var failNextLoad: Throwable? = null
        var outputProvider: ((InferenceModel, Int) -> FloatArray)? = null

        override suspend fun load(model: InferenceModel): ModelInterpreter {
            events += "load(${model.name})"
            loadCount++
            failNextLoad?.let { error ->
                failNextLoad = null
                throw error
            }
            val interpreter = FakeDetectorInterpreter(model) { closed ->
                events += "close(${closed.model.name})"
                activeCount--
            }
            interpreter.outputProvider = outputProvider
            interpreters += interpreter
            activeCount++
            maxActiveCount = maxOf(maxActiveCount, activeCount)
            return interpreter
        }

        val lastInterpreter: FakeDetectorInterpreter
            get() = interpreters.last()
    }

    private fun preprocessed(
        input: FloatArray = FloatArray(DetectorTensorContract.INPUT_ELEMENT_COUNT) { 0.5f },
        width: Int = 640,
        height: Int = 640,
        scale: Float = 0.5f,
        padX: Int = 0,
        padY: Int = 140,
        sourceWidth: Int = 1280,
        sourceHeight: Int = 720,
    ) = PreprocessedImage(
        input = input,
        width = width,
        height = height,
        scale = scale,
        padX = padX,
        padY = padY,
        sourceWidth = sourceWidth,
        sourceHeight = sourceHeight,
    )

    private fun outputFor(model: InferenceModel): FloatArray =
        FloatArray(DetectorTensorContract.outputElementCount(model))

    private fun FloatArray.setBox(
        anchor: Int,
        cx: Float,
        cy: Float,
        width: Float,
        height: Float,
    ) {
        this[anchor] = cx
        this[anchors + anchor] = cy
        this[2 * anchors + anchor] = width
        this[3 * anchors + anchor] = height
    }

    private fun FloatArray.setScores(anchor: Int, vararg scores: Float) {
        scores.forEachIndexed { index, score ->
            this[(4 + index) * anchors + anchor] = score
        }
    }

    /** One kept anchor (cx=320,cy=320,w=100,h=80) and one below-threshold anchor. */
    private fun damageOutput(): FloatArray = outputFor(InferenceModel.Damage).apply {
        setBox(0, cx = 320f, cy = 320f, width = 100f, height = 80f)
        setScores(0, 0.9f, 0.1f)
        setBox(1, cx = 100f, cy = 140f, width = 40f, height = 40f)
        setScores(1, 0.1f, 0.05f)
    }

    private fun wasteOutput(): FloatArray = outputFor(InferenceModel.Waste).apply {
        setBox(5, cx = 200f, cy = 300f, width = 80f, height = 60f)
        setScores(5, 0.8f)
    }

    @Test
    fun detect_runsSingleInference_mapsBoxesAndAppliesNms() = runBlocking {
        val loader = FakeLoader()
        loader.outputProvider = { _, _ -> damageOutput() }
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val detectorInference = DetectorInference(lifecycle)
        val image = preprocessed()

        val detections = detectorInference.detect(InferenceModel.Damage, image)

        assertEquals(1, detections.size)
        val detection = detections.single()
        assertEquals(640f, detection.cx, 1e-3f)
        assertEquals(360f, detection.cy, 1e-3f)
        assertEquals(200f, detection.width, 1e-3f)
        assertEquals(160f, detection.height, 1e-3f)
        assertEquals(0.9f, detection.confidence, 1e-4f)
        assertEquals(0, detection.classId)

        assertEquals(InferenceModel.Damage, lifecycle.activeModel.value)
        assertEquals(ModelLifecycleState.Ready, lifecycle.state.value)
        assertEquals(1, loader.loadCount)
        val interpreter = loader.lastInterpreter
        assertEquals(1, interpreter.runCalls)
        assertSame(image.input, interpreter.lastInput)
        assertEquals(
            DetectorTensorContract.outputElementCount(InferenceModel.Damage),
            interpreter.lastOutputSize,
        )
        assertEquals(50_400, interpreter.lastOutputSize)
    }

    @Test
    fun detect_sameModelTwice_reusesResidentInterpreter() = runBlocking {
        val loader = FakeLoader()
        loader.outputProvider = { _, _ -> damageOutput() }
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val detectorInference = DetectorInference(lifecycle)
        val image = preprocessed()

        val first = detectorInference.detect(InferenceModel.Damage, image)
        val second = detectorInference.detect(InferenceModel.Damage, image)

        assertEquals(1, first.size)
        assertEquals(1, second.size)
        assertEquals(1, loader.loadCount)
        assertEquals(1, loader.interpreters.size)
        assertEquals(listOf("load(Damage)"), loader.events)
        assertEquals(2, loader.lastInterpreter.runCalls)
        assertEquals(1, loader.activeCount)
        assertFalse(loader.lastInterpreter.closed)
    }

    @Test
    fun detect_switchingModel_closesOldBeforeLoadingNew_withSingleResident() = runBlocking {
        val loader = FakeLoader()
        loader.outputProvider = { model, _ ->
            when (model) {
                InferenceModel.Damage -> damageOutput()
                InferenceModel.Waste -> wasteOutput()
            }
        }
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val detectorInference = DetectorInference(lifecycle)
        val image = preprocessed()

        val damageDetections = detectorInference.detect(InferenceModel.Damage, image)
        val damageInterpreter = loader.lastInterpreter
        val wasteDetections = detectorInference.detect(InferenceModel.Waste, image)
        val wasteInterpreter = loader.lastInterpreter

        assertEquals(1, damageDetections.size)
        assertEquals(1, wasteDetections.size)
        assertEquals(0, wasteDetections.single().classId)
        assertEquals(0.8f, wasteDetections.single().confidence, 1e-4f)

        assertTrue(damageInterpreter.closed)
        assertFalse(wasteInterpreter.closed)
        assertEquals(2, loader.loadCount)
        assertEquals(1, loader.activeCount)
        assertEquals(1, loader.maxActiveCount)
        assertEquals(
            listOf("load(Damage)", "close(Damage)", "load(Waste)"),
            loader.events,
        )
        assertEquals(
            DetectorTensorContract.outputElementCount(InferenceModel.Waste),
            wasteInterpreter.lastOutputSize,
        )
        assertEquals(42_000, wasteInterpreter.lastOutputSize)
        assertEquals(1, wasteInterpreter.runCalls)
        assertEquals(InferenceModel.Waste, lifecycle.activeModel.value)
        assertEquals(ModelLifecycleState.Ready, lifecycle.state.value)
    }

    @Test
    fun detect_loadFailure_propagatesModelLifecycleException_andSkipsInference() = runBlocking {
        val loader = FakeLoader()
        loader.failNextLoad = IllegalStateException("missing model asset")
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val detectorInference = DetectorInference(lifecycle)

        val thrown = try {
            detectorInference.detect(InferenceModel.Damage, preprocessed())
            null
        } catch (error: Throwable) {
            error
        }

        assertTrue(thrown is ModelLifecycleException)
        assertEquals(ModelLifecycleState.Error, lifecycle.state.value)
        assertTrue(loader.interpreters.isEmpty())
        assertEquals("load(Damage)", loader.events.single())
    }

    @Test
    fun detect_noDetectionsAboveThreshold_returnsEmptyAfterSingleRun() = runBlocking {
        val loader = FakeLoader()
        loader.outputProvider = { model, _ ->
            outputFor(model).apply {
                setBox(0, cx = 320f, cy = 320f, width = 100f, height = 80f)
                setScores(0, 0.2f, 0.1f)
            }
        }
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val detectorInference = DetectorInference(lifecycle)

        val detections = detectorInference.detect(InferenceModel.Damage, preprocessed())

        assertTrue(detections.isEmpty())
        assertEquals(1, loader.lastInterpreter.runCalls)
    }

    @Test
    fun detect_customThresholds_areApplied() = runBlocking {
        val loader = FakeLoader()
        loader.outputProvider = { _, _ -> damageOutput() }
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val strict = DetectorInference(
            lifecycle = lifecycle,
            confidenceThreshold = 0.95f,
            iouThreshold = 0.7f,
        )

        assertTrue(strict.detect(InferenceModel.Damage, preprocessed()).isEmpty())
        assertEquals(1, loader.lastInterpreter.runCalls)
    }

    @Test
    fun detect_rejectsInvalidPreprocessedImage_beforeSelectingModel() = runBlocking {
        val validInput = FloatArray(DetectorTensorContract.INPUT_ELEMENT_COUNT)
        val invalidImages = listOf(
            preprocessed(input = FloatArray(10)),
            preprocessed(input = validInput, width = 320),
            preprocessed(input = validInput, height = 320),
        )

        invalidImages.forEach { image ->
            val loader = FakeLoader()
            val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
            val detectorInference = DetectorInference(lifecycle)
            val thrown = try {
                detectorInference.detect(InferenceModel.Damage, image)
                null
            } catch (error: Throwable) {
                error
            }
            assertTrue(
                "Expected IllegalArgumentException but was $thrown",
                thrown is IllegalArgumentException,
            )
            assertEquals(0, loader.loadCount)
            assertEquals(ModelLifecycleState.Idle, lifecycle.state.value)
        }
    }

    @Test
    fun constructor_rejectsInvalidThresholds() {
        val lifecycle = ModelLifecycle(FakeLoader(), Dispatchers.Unconfined)
        val invalidConfigurations = listOf(
            { DetectorInference(lifecycle, confidenceThreshold = -0.1f) },
            { DetectorInference(lifecycle, confidenceThreshold = 1.1f) },
            { DetectorInference(lifecycle, confidenceThreshold = Float.NaN) },
            { DetectorInference(lifecycle, iouThreshold = -0.1f) },
            { DetectorInference(lifecycle, iouThreshold = 1.1f) },
            { DetectorInference(lifecycle, iouThreshold = Float.NaN) },
        )
        invalidConfigurations.forEach { create ->
            val thrown = try {
                create()
                null
            } catch (error: Throwable) {
                error
            }
            assertTrue(
                "Expected IllegalArgumentException but was $thrown",
                thrown is IllegalArgumentException,
            )
        }
    }

    @Test
    fun detect_nonDetectorInterpreter_throwsModelLifecycleException() = runBlocking {
        val plain = object : ModelInterpreter {
            override fun close() = Unit
        }
        val lifecycle = ModelLifecycle({ plain }, Dispatchers.Unconfined)
        assertTrue(lifecycle.selectModel(InferenceModel.Damage).isSuccess)
        val detectorInference = DetectorInference(lifecycle)

        val thrown = try {
            detectorInference.detect(InferenceModel.Damage, preprocessed())
            null
        } catch (error: Throwable) {
            error
        }

        assertTrue(thrown is ModelLifecycleException)
        assertEquals(
            "Resident interpreter does not support detection inference.",
            thrown!!.message,
        )
    }
}

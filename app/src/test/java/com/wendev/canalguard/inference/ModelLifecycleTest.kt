package com.wendev.canalguard.inference

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelLifecycleTest {

    private class FakeInterpreter(
        val model: InferenceModel,
        private val onClose: (FakeInterpreter) -> Unit,
    ) : ModelInterpreter {
        var closed = false
            private set

        override fun close() {
            if (closed) return
            closed = true
            onClose(this)
        }
    }

    private class FakeLoader : ModelInterpreterLoader {
        val events = mutableListOf<String>()
        val interpreters = mutableListOf<FakeInterpreter>()
        var activeCount = 0
            private set
        var maxActiveCount = 0
            private set
        var loadCount = 0
            private set
        var failNextLoad: Throwable? = null
        var loadGate: CompletableDeferred<Unit>? = null

        override suspend fun load(model: InferenceModel): ModelInterpreter {
            events += "load(${model.name})"
            loadCount++
            loadGate?.await()
            failNextLoad?.let { error ->
                failNextLoad = null
                throw error
            }
            val interpreter = FakeInterpreter(model) { closed ->
                events += "close(${closed.model.name})"
                activeCount--
            }
            interpreters += interpreter
            activeCount++
            maxActiveCount = maxOf(maxActiveCount, activeCount)
            return interpreter
        }

        val lastInterpreter: FakeInterpreter
            get() = interpreters.last()
    }

    @Test
    fun selectModel_transitionsToReady_andReusesResidentModel() = runBlocking {
        val loader = FakeLoader()
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val transitions = mutableListOf<ModelLifecycleState>()
        val collector = launch(Dispatchers.Unconfined) {
            lifecycle.state.collect { transitions += it }
        }

        assertEquals(ModelLifecycleState.Idle, lifecycle.state.value)
        assertNull(lifecycle.activeModel.value)
        assertNull(lifecycle.lastError.value)

        assertTrue(lifecycle.selectModel(InferenceModel.DamageWaste).isSuccess)
        assertEquals(ModelLifecycleState.Ready, lifecycle.state.value)
        assertEquals(InferenceModel.DamageWaste, lifecycle.activeModel.value)
        assertNull(lifecycle.lastError.value)
        assertEquals(1, loader.loadCount)
        assertEquals(
            listOf(
                ModelLifecycleState.Idle,
                ModelLifecycleState.Loading,
                ModelLifecycleState.Ready,
            ),
            transitions,
        )

        val handle = loader.lastInterpreter
        assertTrue(lifecycle.selectModel(InferenceModel.DamageWaste).isSuccess)
        assertEquals(1, loader.loadCount)
        assertFalse(handle.closed)
        assertEquals(listOf("load(DamageWaste)"), loader.events)
        collector.cancel()
    }

    @Test
    fun selectModel_switchingModel_closesOldBeforeLoadingNew_withSingleResident() = runBlocking {
        val loader = FakeLoader()
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val transitions = mutableListOf<ModelLifecycleState>()
        val collector = launch(Dispatchers.Unconfined) {
            lifecycle.state.collect { transitions += it }
        }

        assertTrue(lifecycle.selectModel(InferenceModel.DamageWaste).isSuccess)
        val damage = loader.lastInterpreter

        assertTrue(lifecycle.selectModel(InferenceModel.MetalOther).isSuccess)
        val metal = loader.lastInterpreter

        assertTrue(damage.closed)
        assertFalse(metal.closed)
        assertEquals(1, loader.activeCount)
        assertEquals(1, loader.maxActiveCount)
        assertEquals(
            listOf(
                "load(DamageWaste)",
                "close(DamageWaste)",
                "load(MetalOther)",
            ),
            loader.events,
        )
        assertEquals(ModelLifecycleState.Ready, lifecycle.state.value)
        assertEquals(InferenceModel.MetalOther, lifecycle.activeModel.value)
        assertEquals(
            listOf(
                ModelLifecycleState.Idle,
                ModelLifecycleState.Loading,
                ModelLifecycleState.Ready,
                ModelLifecycleState.Stopping,
                ModelLifecycleState.Idle,
                ModelLifecycleState.Loading,
                ModelLifecycleState.Ready,
            ),
            transitions,
        )
        collector.cancel()
    }

    @Test
    fun inFlightScan_holdsScanning_andConcurrentSwitchWaitsForScan() = runBlocking {
        val loader = FakeLoader()
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        assertTrue(lifecycle.selectModel(InferenceModel.DamageWaste).isSuccess)
        val damage = loader.lastInterpreter

        val scanGate = CompletableDeferred<Unit>()
        val scanStarted = CompletableDeferred<Unit>()
        var scanResult: String? = null
        val scanJob = launch(Dispatchers.Unconfined) {
            scanResult = lifecycle.scan { interpreter ->
                assertSame(damage, interpreter)
                scanStarted.complete(Unit)
                scanGate.await()
                "boxes"
            }
        }
        assertTrue(scanStarted.isCompleted)
        assertEquals(ModelLifecycleState.Scanning, lifecycle.state.value)

        var switchResult: Result<Unit>? = null
        val switchJob = launch(Dispatchers.Unconfined) {
            switchResult = lifecycle.selectModel(InferenceModel.MetalOther)
        }
        yield()

        assertNull(switchResult)
        assertEquals(ModelLifecycleState.Scanning, lifecycle.state.value)
        assertEquals(listOf("load(DamageWaste)"), loader.events)

        scanGate.complete(Unit)
        scanJob.join()
        switchJob.join()

        assertEquals("boxes", scanResult)
        assertTrue(switchResult!!.isSuccess)
        assertEquals(ModelLifecycleState.Ready, lifecycle.state.value)
        assertEquals(InferenceModel.MetalOther, lifecycle.activeModel.value)
        assertTrue(damage.closed)
        assertEquals(1, loader.maxActiveCount)
        assertEquals(
            listOf(
                "load(DamageWaste)",
                "close(DamageWaste)",
                "load(MetalOther)",
            ),
            loader.events,
        )
    }

    @Test
    fun loadingFailure_setsError_andSelectModelRetriesToReady() = runBlocking {
        val loader = FakeLoader()
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        loader.failNextLoad = IllegalStateException("missing model asset")

        val result = lifecycle.selectModel(InferenceModel.DamageWaste)

        assertTrue(result.isFailure)
        val failure = result.exceptionOrNull()
        assertTrue(failure is ModelLifecycleException)
        assertEquals("Failed to load DamageWaste.", failure!!.message)
        assertTrue(failure.cause is IllegalStateException)
        assertEquals(ModelLifecycleState.Error, lifecycle.state.value)
        assertEquals("missing model asset", lifecycle.lastError.value)
        assertNull(lifecycle.activeModel.value)
        assertEquals(0, loader.activeCount)

        assertTrue(lifecycle.selectModel(InferenceModel.DamageWaste).isSuccess)
        assertEquals(ModelLifecycleState.Ready, lifecycle.state.value)
        assertEquals(InferenceModel.DamageWaste, lifecycle.activeModel.value)
        assertNull(lifecycle.lastError.value)
        assertEquals(2, loader.loadCount)
    }

    @Test
    fun loadingFailureWithoutMessage_usesFallbackError() = runBlocking {
        val loader = FakeLoader()
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        loader.failNextLoad = IllegalStateException()

        val result = lifecycle.selectModel(InferenceModel.MetalOther)

        assertTrue(result.isFailure)
        assertEquals(ModelLifecycleState.Error, lifecycle.state.value)
        assertEquals("Model failed to load.", lifecycle.lastError.value)
    }

    @Test
    fun scanFailure_releasesInterpreterSetsError_andRethrows() = runBlocking {
        val loader = FakeLoader()
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        assertTrue(lifecycle.selectModel(InferenceModel.DamageWaste).isSuccess)
        val handle = loader.lastInterpreter
        val scanError = IllegalStateException("decode failed")

        val thrown = try {
            lifecycle.scan<String> { throw scanError }
            null
        } catch (error: Throwable) {
            error
        }

        assertSame(scanError, thrown)
        assertTrue(handle.closed)
        assertEquals(0, loader.activeCount)
        assertEquals(ModelLifecycleState.Error, lifecycle.state.value)
        assertEquals("decode failed", lifecycle.lastError.value)
        assertNull(lifecycle.activeModel.value)

        val notReady = try {
            lifecycle.scan { "unused" }
            null
        } catch (error: Throwable) {
            error
        }
        assertTrue(notReady is ModelLifecycleException)
        assertNotNull(notReady!!.message)
        assertTrue(notReady.message!!.contains("No model is ready."))

        assertTrue(lifecycle.selectModel(InferenceModel.DamageWaste).isSuccess)
        assertEquals(ModelLifecycleState.Ready, lifecycle.state.value)
        assertEquals(InferenceModel.DamageWaste, lifecycle.activeModel.value)
        assertNull(lifecycle.lastError.value)
        assertEquals(2, loader.loadCount)
        assertEquals("ok", lifecycle.scan { "ok" })
    }

    @Test
    fun scanWhenIdle_throwsModelLifecycleException() = runBlocking {
        val loader = FakeLoader()
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)

        val error = try {
            lifecycle.scan { "unused" }
            null
        } catch (caught: Throwable) {
            caught
        }

        assertTrue(error is ModelLifecycleException)
        assertEquals("No model is ready.", error!!.message)
    }

    @Test
    fun stop_closesInterpreterAndReturnsToIdle_andIsNoOpWhenIdle() = runBlocking {
        val loader = FakeLoader()
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val transitions = mutableListOf<ModelLifecycleState>()
        val collector = launch(Dispatchers.Unconfined) {
            lifecycle.state.collect { transitions += it }
        }
        assertTrue(lifecycle.selectModel(InferenceModel.DamageWaste).isSuccess)
        val handle = loader.lastInterpreter

        repeat(3) {
            val used = lifecycle.scan { it }
            assertSame(handle, used)
            assertFalse(handle.closed)
            assertEquals(ModelLifecycleState.Ready, lifecycle.state.value)
        }
        assertEquals(1, loader.loadCount)

        lifecycle.stop()

        assertEquals(ModelLifecycleState.Idle, lifecycle.state.value)
        assertTrue(handle.closed)
        assertNull(lifecycle.activeModel.value)
        assertNull(lifecycle.lastError.value)
        assertEquals(0, loader.activeCount)
        assertEquals(
            listOf(ModelLifecycleState.Stopping, ModelLifecycleState.Idle),
            transitions.takeLast(2),
        )

        val eventsBefore = loader.events.toList()
        val transitionsBefore = transitions.toList()
        lifecycle.stop()
        assertEquals(ModelLifecycleState.Idle, lifecycle.state.value)
        assertEquals(eventsBefore, loader.events)
        assertEquals(transitionsBefore, transitions)
        collector.cancel()
    }

    @Test
    fun scanCancellation_restoresReadyAndKeepsInterpreterResident() = runBlocking {
        val loader = FakeLoader()
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        assertTrue(lifecycle.selectModel(InferenceModel.DamageWaste).isSuccess)
        val handle = loader.lastInterpreter
        val gate = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()

        val scanJob = launch(Dispatchers.Unconfined) {
            lifecycle.scan {
                started.complete(Unit)
                gate.await()
            }
        }
        assertTrue(started.isCompleted)
        assertEquals(ModelLifecycleState.Scanning, lifecycle.state.value)

        scanJob.cancel()
        scanJob.join()

        assertEquals(ModelLifecycleState.Ready, lifecycle.state.value)
        assertEquals(InferenceModel.DamageWaste, lifecycle.activeModel.value)
        assertFalse(handle.closed)
        assertEquals(1, loader.activeCount)
        assertEquals(1, loader.loadCount)
        assertEquals("still ready", lifecycle.scan { "still ready" })
    }
}

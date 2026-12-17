package com.wendev.canalguard.inference

import java.io.Closeable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Detector models selectable by the worker. */
enum class InferenceModel { DamageWaste, MetalOther }

/** Lifecycle states: idle -> loading -> ready -> scanning -> stopping -> idle, plus error. */
enum class ModelLifecycleState { Idle, Loading, Ready, Scanning, Stopping, Error }

/** Resident model handle; closing releases native resources. */
interface ModelInterpreter : Closeable

/** Loads a model interpreter off the main thread. */
fun interface ModelInterpreterLoader {
    suspend fun load(model: InferenceModel): ModelInterpreter
}

/** Failure surfaced by model selection or scan requests. */
class ModelLifecycleException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Serializes model selection, scans, and release so at most one interpreter is resident.
 *
 * Invariants:
 * - A [Mutex] guards every transition; `load` and `close` run on [ioDispatcher].
 * - Before a model switch, any resident interpreter is closed and the state passes
 *   through [ModelLifecycleState.Stopping] to [ModelLifecycleState.Idle].
 * - Scans run while holding the mutex, so switching waits for an in-flight scan.
 * - A resident interpreter is reused across scans while the state is
 *   [ModelLifecycleState.Ready].
 * - Loading or scanning failures release the handle (best-effort) and enter
 *   [ModelLifecycleState.Error]; [selectModel] retries from `Error`, and [stop]
 *   resets to `Idle`.
 */
class ModelLifecycle(
    private val loader: ModelInterpreterLoader,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val mutex = Mutex()
    private var interpreter: ModelInterpreter? = null

    private val _state = MutableStateFlow(ModelLifecycleState.Idle)
    val state: StateFlow<ModelLifecycleState> = _state.asStateFlow()

    private val _activeModel = MutableStateFlow<InferenceModel?>(null)
    val activeModel: StateFlow<InferenceModel?> = _activeModel.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    /**
     * Selects [model], loading it if needed. A resident model in `Ready` is reused.
     * Returns failure with [ModelLifecycleException] when loading fails; a later call
     * retries from `Error`.
     */
    suspend fun selectModel(model: InferenceModel): Result<Unit> = mutex.withLock {
        if (interpreter != null &&
            activeModel.value == model &&
            _state.value == ModelLifecycleState.Ready
        ) {
            return@withLock Result.success(Unit)
        }

        if (interpreter != null || activeModel.value != null) {
            _state.value = ModelLifecycleState.Stopping
            releaseResidentLocked()
            _state.value = ModelLifecycleState.Idle
        }

        _state.value = ModelLifecycleState.Loading
        _lastError.value = null

        var loaded: ModelInterpreter? = null
        try {
            withContext(ioDispatcher) {
                loaded = loader.load(model)
            }
        } catch (cancellation: CancellationException) {
            closeQuietly(loaded)
            loaded = null
            interpreter = null
            _activeModel.value = null
            _state.value = ModelLifecycleState.Idle
            throw cancellation
        } catch (error: Throwable) {
            closeQuietly(loaded)
            loaded = null
            interpreter = null
            _activeModel.value = null
            _lastError.value = error.message?.takeIf { it.isNotBlank() } ?: "Model failed to load."
            _state.value = ModelLifecycleState.Error
            return@withLock Result.failure(
                ModelLifecycleException("Failed to load ${model.name}.", error),
            )
        }

        interpreter = loaded
        _activeModel.value = model
        _state.value = ModelLifecycleState.Ready
        Result.success(Unit)
    }

    /**
     * Runs [block] with the resident interpreter while the mutex is held.
     * Throws [ModelLifecycleException] unless the lifecycle is `Ready`.
     */
    suspend fun <T> scan(block: suspend (ModelInterpreter) -> T): T = mutex.withLock {
        val current = interpreter
        if (current == null || _state.value != ModelLifecycleState.Ready) {
            val errorContext = _lastError.value
            throw ModelLifecycleException(
                if (errorContext != null) "No model is ready. $errorContext" else "No model is ready.",
            )
        }

        _state.value = ModelLifecycleState.Scanning
        try {
            val result = block(current)
            _state.value = ModelLifecycleState.Ready
            result
        } catch (cancellation: CancellationException) {
            if (interpreter === current) {
                _state.value = ModelLifecycleState.Ready
            }
            throw cancellation
        } catch (error: Throwable) {
            closeQuietly(current)
            if (interpreter === current) {
                interpreter = null
            }
            _activeModel.value = null
            _lastError.value = error.message?.takeIf { it.isNotBlank() } ?: "Scan failed."
            _state.value = ModelLifecycleState.Error
            throw error
        }
    }

    /** Stops scanning and releases the resident interpreter, returning to `Idle`. */
    suspend fun stop() = mutex.withLock {
        if (interpreter == null && _state.value == ModelLifecycleState.Idle) {
            return@withLock
        }
        _state.value = ModelLifecycleState.Stopping
        releaseResidentLocked()
        _state.value = ModelLifecycleState.Idle
        _lastError.value = null
    }

    private suspend fun releaseResidentLocked() {
        val handle = interpreter
        interpreter = null
        _activeModel.value = null
        closeQuietly(handle)
    }

    private suspend fun closeQuietly(handle: ModelInterpreter?) {
        if (handle == null) return
        try {
            withContext(ioDispatcher + NonCancellable) {
                try {
                    handle.close()
                } catch (ignored: Throwable) {
                    // Best-effort release; lifecycle still moves on.
                }
            }
        } catch (ignored: Throwable) {
            // Best-effort release; lifecycle still moves on.
        }
    }
}

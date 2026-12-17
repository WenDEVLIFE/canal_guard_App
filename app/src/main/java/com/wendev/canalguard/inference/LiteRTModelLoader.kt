package com.wendev.canalguard.inference

import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter

/**
 * Loads bundled `.tflite` assets into a single-threaded LiteRT [Interpreter].
 * The loader keeps no cache; [ModelLifecycle] owns the single resident interpreter.
 */
class LiteRTModelLoader(
    context: Context,
    private val precision: ModelPrecision = ModelPrecision.DynamicInt8,
) : ModelInterpreterLoader {
    private val appContext = context.applicationContext

    override suspend fun load(model: InferenceModel): ModelInterpreter {
        val assetPath = ModelAssets.assetPath(model, precision)
        var interpreter: Interpreter? = null
        try {
            return withContext(Dispatchers.IO) {
                val bytes = appContext.assets.open(assetPath).use { it.readBytes() }
                val buffer = ByteBuffer.allocateDirect(bytes.size)
                    .order(ByteOrder.nativeOrder())
                    .apply {
                        put(bytes)
                        rewind()
                    }
                val created = Interpreter(buffer, Interpreter.Options().setNumThreads(1))
                interpreter = created
                LiteRTModelInterpreter(model, created)
            }
        } catch (cancellation: CancellationException) {
            closeQuietly(interpreter)
            throw cancellation
        } catch (error: Throwable) {
            closeQuietly(interpreter)
            throw ModelLifecycleException(
                "Could not load ${model.name} model ($assetPath).",
                error,
            )
        }
    }

    private fun closeQuietly(interpreter: Interpreter?) {
        try {
            interpreter?.close()
        } catch (ignored: Throwable) {
            // Best-effort cleanup; the load failure is reported below.
        }
    }
}

/** Wrapper around a resident LiteRT [Interpreter] tied to [model]. */
class LiteRTModelInterpreter internal constructor(
    val model: InferenceModel,
    val interpreter: Interpreter,
) : ModelInterpreter {
    override fun close() {
        interpreter.close()
    }

    fun run(input: Any, output: Any) {
        interpreter.run(input, output)
    }
}

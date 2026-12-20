package com.danhkenyon.engine.assets.async

import com.danhkenyon.engine.*
import com.danhkenyon.engine.assets.*
import com.danhkenyon.engine.rendering.factories.*
import com.danhkenyon.engine.rendering.resources.ShaderProgram
import com.danhkenyon.engine.rendering.resources.texture.*
import java.util.concurrent.*
import java.util.concurrent.atomic.*

class AsyncAssetManager(
    private val renderAPI: RenderAPI,
    private val workerPool: AssetWorkerPool = AssetWorkerPool(),
    private val uploadQueue: GPUUploadQueue = GPUUploadQueue()
) : AutoCloseable {
    private val closed = AtomicBoolean(false)
    private val pendingFutures = ConcurrentHashMap.newKeySet<AssetFuture<*>>()
    private val workerTasks = ConcurrentHashMap.newKeySet<Future<*>>()

    fun bindRenderThread() {
        check(!closed.get()) { "AsyncAssetManager is closed" }
        uploadQueue.bindRenderThread()
    }
    fun processUploads(maxTasks: Int = Int.MAX_VALUE): Int {
        check(!closed.get()) { "AsyncAssetManager is closed" }
        return uploadQueue.process(maxTasks)
    }

    fun loadTextureAsync(path: AssetPath, config: TextureConfig = TextureConfig()): AssetFuture<AssetHandle<Texture>> {
        check(!closed.get()) { "AsyncAssetManager is closed" }

        val cancelled = AtomicBoolean(false)
        val workerReference = AtomicReference<Future<*>?>(null)
        val finishReference = AtomicReference<(() -> Unit)?>(null)

        val result = AssetFuture<AssetHandle<Texture>> {
            if (!cancelled.compareAndSet(false, true)) {
                false
            } else {
                workerReference.get()?.cancel(true)
                finishReference.get()?.invoke()
                true
            }
        }

        pendingFutures.add(result)

        fun finish() {
            pendingFutures.remove(result)
            workerReference.get()?.let(workerTasks::remove)
        }

        finishReference.set(::finish)

        val workerTask = Runnable {
            var decodedForWorker: DecodedTexture? = null

            try {
                if (cancelled.get() || result.isDone) {
                    finish()
                    return@Runnable
                }

                if (!result.transition(
                        AssetLoadState.PENDING,
                        AssetLoadState.LOADING
                    )
                ) {
                    finish()
                    return@Runnable
                }

                println("[ASYNC ASSETS] Reading image: $path")

                val decoded = AsyncImageDecoder.decode(path)
                decodedForWorker = decoded

                println("[ASYNC ASSETS] Decoder returned successfully")

                if (cancelled.get() || result.isDone) {
                    finish()
                    return@Runnable
                }

                if (!result.transition(
                        AssetLoadState.LOADING,
                        AssetLoadState.UPLOADING
                    )
                ) {
                    finish()
                    return@Runnable
                }

                // Ownership transfers to the upload task once enqueue succeeds.
                val decodedForUpload = decoded

                uploadQueue.enqueue(
                    action = {
                        if (cancelled.get() || result.isDone) {
                            throw CancellationException(
                                "Texture loading was cancelled"
                            )
                        }

                        val textureData = TextureData(
                            width = decodedForUpload.width,
                            height = decodedForUpload.height,
                            pixels = decodedForUpload.pixels.duplicate()
                        )

                        TextureFactory.create(
                            renderAPI,
                            textureData,
                            config
                        )
                    },
                    completion = { uploadResult ->
                        try {
                            val texture = uploadResult.getOrThrow()
                            val handle = AssetHandle(texture) {
                                texture.dispose()
                            }

                            if (!result.complete(handle)) {
                                handle.close()
                            }
                        } catch (exception: Throwable) {
                            result.fail(exception)
                        } finally {
                            // The upload task owns and releases this memory.
                            AsyncImageDecoder.release(decodedForUpload)
                            finish()
                        }
                    }
                )

                // Do not release in the worker's finally block after transfer.
                decodedForWorker = null

            } catch (exception: Throwable) {
                result.fail(exception)
                finish()
            } finally {
                // Only releases memory if ownership was not transferred.
                decodedForWorker?.let {
                    AsyncImageDecoder.release(it)
                }
            }
        }

        try {
            val task = workerPool.submit(workerTask)
            workerReference.set(task)

            if (result.isDone) {
                workerTasks.remove(task)
            } else {
                workerTasks.add(task)
            }
        } catch (exception: Throwable) {
            result.fail(exception)
            finish()
        }

        return result
    }
    fun loadShaderAsync(vertexPath: AssetPath, fragmentPath: AssetPath): AssetFuture<AssetHandle<ShaderProgram>> {
        check(!closed.get()) { "AsyncAssetManager is closed" }

        val cancelled = AtomicBoolean(false)
        val workerReference = AtomicReference<Future<*>?>(null)

        val result = AssetFuture<AssetHandle<ShaderProgram>> {
            cancelled.compareAndSet(false, true).also { accepted ->
                if (accepted) workerReference.get()?.cancel(true)
            }
        }

        pendingFutures.add(result)

        fun finish() {
            pendingFutures.remove(result)
            workerReference.get()?.let(workerTasks::remove)
        }

        val workerTask = Runnable {
            if (cancelled.get() || result.isDone) {
                finish()
                return@Runnable
            }
            if (!result.transition(AssetLoadState.PENDING, AssetLoadState.LOADING)) {
                finish()
                return@Runnable
            }

            try {
                println("[ASYNC ASSETS] Reading vertex shader: $vertexPath")

                val vertexSource = AssetIO.readText(vertexPath)

                println("[ASYNC ASSETS] Reading fragment shader: $fragmentPath")

                val fragmentSource = AssetIO.readText(fragmentPath)

                if (cancelled.get() || result.isDone) {
                    finish()
                    return@Runnable
                }

                println("[ASYNC ASSETS] Shader sources loaded successfully")

                if (!result.transition(AssetLoadState.LOADING, AssetLoadState.UPLOADING)) {
                    finish()
                    return@Runnable
                }

                uploadQueue.enqueue(
                    action = {
                        if (cancelled.get() || result.isDone) {
                            throw CancellationException(
                                "Shader loading was cancelled"
                            )
                        }

                        println(
                            "[ASYNC ASSETS] Compiling and linking shader program"
                        )

                        ShaderAssetLoader.createFromSource(
                            renderAPI = renderAPI,
                            vertexSource = vertexSource,
                            fragmentSource = fragmentSource
                        )
                    },
                    completion = { uploadResult ->
                        try {
                            val shaderProgram = uploadResult.getOrThrow()

                            val handle = AssetHandle(shaderProgram) { shaderProgram.dispose() }
                            if (!result.complete(handle)) handle.close()
                        } catch (exception: Throwable) {
                            result.fail(exception)
                        } finally {
                            finish()
                        }
                    }
                )
            } catch (exception: Throwable) {
                result.fail(exception)
                finish()
            }
        }

        try {
            val task = workerPool.submit(workerTask)
            workerReference.set(task)

            if (result.isDone) workerTasks.remove(task)
            else workerTasks.add(task)
        } catch (exception: Throwable) {
            result.fail(exception)
            finish()
        }

        return result
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return

        pendingFutures.toList().forEach { it.cancel() }

        workerTasks.forEach { it.cancel(true) }
        workerTasks.clear()

        workerPool.shutdownNow()
        uploadQueue.close()

        pendingFutures.clear()
    }
}
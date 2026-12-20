package com.danhkenyon.engine.assets.async

import com.danhkenyon.engine.*
import com.danhkenyon.engine.assets.*
import com.danhkenyon.engine.rendering.factories.*
import com.danhkenyon.engine.rendering.resources.GPUResource
import com.danhkenyon.engine.rendering.resources.ShaderProgram
import com.danhkenyon.engine.rendering.resources.texture.*
import java.util.concurrent.*
import java.util.concurrent.atomic.*

class AsyncAssetManager(
    private val renderAPI: RenderAPI,
    private val workerPool: AssetWorkerPool = AssetWorkerPool(),
    private val uploadQueue: GPUUploadQueue = GPUUploadQueue(),
    private val assetManager: AssetManager = AssetManager(renderAPI)
) : AutoCloseable {

    private data class TextureKey(
        val path: AssetPath,
        val config: TextureConfig
    )

    private data class ShaderKey(
        val vertexPath: AssetPath,
        val fragmentPath: AssetPath
    )

    private val lock = Any()

    private val closed = AtomicBoolean(false)

    private val workerTasks = ConcurrentHashMap.newKeySet<Future<*>>()

    private val textureRequests =
        HashMap<TextureKey, SharedRequest<Texture>>()

    private val shaderRequests =
        HashMap<ShaderKey, SharedRequest<ShaderProgram>>()

    private inner class SharedRequest<T : GPUResource>(
        private val acquireCached: () -> AssetHandle<T>,
        private val adoptResource: (T) -> AssetHandle<T>,
        private val disposeResource: (T) -> Unit,
        private val cancelWork: () -> Unit,
        private val removeFromCache: () -> Unit
    ) {

        private val waiters = LinkedHashSet<AssetFuture<AssetHandle<T>>>()
        private var finished = false

        val isFinished: Boolean
            get() = synchronized(lock) { finished }

        fun addWaiter(): AssetFuture<AssetHandle<T>> {
            lateinit var future: AssetFuture<AssetHandle<T>>

            future = AssetFuture {
                synchronized(lock) {
                    if (finished || !waiters.remove(future)) {
                        false
                    } else {
                        if (waiters.isEmpty()) {
                            finished = true
                            removeFromCache()
                            cancelWork()
                        }

                        true
                    }
                }
            }

            waiters.add(future)
            return future
        }

        fun succeed(resource: T) {
            synchronized(lock) {
                if (finished) {
                    disposeResourceSafely(resource)
                    return
                }

                finished = true
                removeFromCache()

                val activeWaiters = waiters.toList()
                waiters.clear()

                if (activeWaiters.isEmpty()) {
                    disposeResourceSafely(resource)
                    return
                }

                val handles = mutableListOf<AssetHandle<T>>()

                try {
                    handles.add(adoptResource(resource))
                    repeat(activeWaiters.size - 1) { handles.add(acquireCached()) }

                    activeWaiters.forEachIndexed { index, future ->
                        val handle = handles[index]
                        if (!future.complete(handle)) handle.close()
                    }
                } catch (exception: Throwable) {
                    handles.forEach { handle ->
                        try {
                            handle.close()
                        } catch (_: Throwable) { }
                    }

                    activeWaiters.forEach { it.fail(exception) }
                }
            }
        }
        fun fail(exception: Throwable) {
            synchronized(lock) {
                if (finished) return

                finished = true
                removeFromCache()

                val activeWaiters = waiters.toList()
                waiters.clear()

                activeWaiters.forEach { future ->
                    future.fail(exception)
                }
            }
        }

        fun cancelAll() {
            synchronized(lock) {
                if (finished) return

                finished = true
                removeFromCache()
                cancelWork()

                val activeWaiters = waiters.toList()
                waiters.clear()

                activeWaiters.forEach { future ->
                    future.markCancelled()
                }
            }
        }

        private fun disposeResourceSafely(resource: T) {
            try {
                disposeResource(resource)
            } catch (exception: Throwable) {
                println("[ASYNC ASSETS] Failed to dispose unused resource: " + exception.message)
            }
        }
    }

    fun bindRenderThread() {
        check(!closed.get()) {
            "AsyncAssetManager is closed"
        }

        uploadQueue.bindRenderThread()
    }

    fun processUploads(maxTasks: Int = Int.MAX_VALUE): Int {
        check(!closed.get()) {
            "AsyncAssetManager is closed"
        }

        return uploadQueue.process(maxTasks)
    }

    fun loadTextureAsync(
        path: AssetPath,
        config: TextureConfig = TextureConfig()
    ): AssetFuture<AssetHandle<Texture>> {
        check(!closed.get()) { "AsyncAssetManager is closed" }

        val key = TextureKey(path, config)

        synchronized(lock) {
            check(!closed.get()) { "AsyncAssetManager is closed" }

            assetManager.tryAcquireTexture(path, config)?.let { return completedFuture(it) }
            textureRequests[key]?.let { return it.addWaiter() }

            val workerReference = AtomicReference<Future<*>?>(null)
            val cancelled = AtomicBoolean(false)

            lateinit var request: SharedRequest<Texture>

            request = SharedRequest(
                acquireCached = { assetManager.tryAcquireTexture(path, config)
                        ?: error("Texture disappeared from the asset cache")
                },
                adoptResource = { texture -> assetManager.adoptTexture(path, config, texture) },
                disposeResource = { texture -> texture.dispose() },
                cancelWork = {
                    cancelled.set(true)
                    workerReference.get()?.cancel(true)
                },
                removeFromCache = { textureRequests.remove(key, request) }
            )

            textureRequests[key] = request

            val result = request.addWaiter()

            startTextureLoad(
                path = path,
                config = config,
                request = request,
                cancelled = cancelled,
                workerReference = workerReference
            )

            return result
        }
    }

    private fun startTextureLoad(
        path: AssetPath,
        config: TextureConfig,
        request: SharedRequest<Texture>,
        cancelled: AtomicBoolean,
        workerReference: AtomicReference<Future<*>?>
    ) {
        val workerTask = Runnable {
            var decodedForWorker: DecodedTexture? = null

            try {
                if (cancelled.get()) return@Runnable

                println("[ASYNC ASSETS] Reading image: $path")

                val decoded = AsyncImageDecoder.decode(path)
                decodedForWorker = decoded

                if (cancelled.get()) return@Runnable

                uploadQueue.enqueue(
                    action = {
                        if (cancelled.get()) {
                            throw CancellationException(
                                "Texture loading was cancelled"
                            )
                        }

                        val textureData = TextureData(
                            width = decoded.width,
                            height = decoded.height,
                            pixels = decoded.pixels.duplicate()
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
                            request.succeed(texture)
                        } catch (exception: Throwable) {
                            request.fail(exception)
                        } finally {
                            AsyncImageDecoder.release(decoded)
                        }
                    }
                )

                // The upload completion callback now owns the decoded data.
                decodedForWorker = null

            } catch (exception: Throwable) {
                if (!cancelled.get()) {
                    request.fail(exception)
                }
            } finally {
                decodedForWorker?.let {
                    AsyncImageDecoder.release(it)
                }

                workerReference.get()?.let(workerTasks::remove)
            }
        }

        try {
            val task = workerPool.submit(workerTask)
            workerReference.set(task)

            if (request.isFinished) {
                task.cancel(true)
            } else {
                workerTasks.add(task)
            }
        } catch (exception: Throwable) {
            request.fail(exception)
        }
    }

    fun loadShaderAsync(
        vertexPath: AssetPath,
        fragmentPath: AssetPath
    ): AssetFuture<AssetHandle<ShaderProgram>> {

        check(!closed.get()) {
            "AsyncAssetManager is closed"
        }

        val key = ShaderKey(vertexPath, fragmentPath)

        synchronized(lock) {
            check(!closed.get()) {
                "AsyncAssetManager is closed"
            }

            assetManager.tryAcquireShader(vertexPath, fragmentPath)?.let {
                return completedFuture(it)
            }

            shaderRequests[key]?.let {
                return it.addWaiter()
            }

            val workerReference = AtomicReference<Future<*>?>(null)
            val cancelled = AtomicBoolean(false)

            lateinit var request: SharedRequest<ShaderProgram>

            request = SharedRequest(
                acquireCached = {
                    assetManager.tryAcquireShader(vertexPath, fragmentPath)
                        ?: error("Shader disappeared from the asset cache")
                },
                adoptResource = { shader ->
                    assetManager.adoptShader(
                        vertexPath,
                        fragmentPath,
                        shader
                    )
                },
                disposeResource = { shader ->
                    shader.dispose()
                },
                cancelWork = {
                    cancelled.set(true)
                    workerReference.get()?.cancel(true)
                },
                removeFromCache = {
                    shaderRequests.remove(key, request)
                }
            )

            shaderRequests[key] = request

            val result = request.addWaiter()

            startShaderLoad(
                vertexPath = vertexPath,
                fragmentPath = fragmentPath,
                request = request,
                cancelled = cancelled,
                workerReference = workerReference
            )

            return result
        }
    }

    private fun startShaderLoad(
        vertexPath: AssetPath,
        fragmentPath: AssetPath,
        request: SharedRequest<ShaderProgram>,
        cancelled: AtomicBoolean,
        workerReference: AtomicReference<Future<*>?>
    ) {
        val workerTask = Runnable {
            try {
                if (cancelled.get()) return@Runnable

                println("[ASYNC ASSETS] Reading vertex shader: $vertexPath")
                val vertexSource = AssetIO.readText(vertexPath)

                println("[ASYNC ASSETS] Reading fragment shader: $fragmentPath")
                val fragmentSource = AssetIO.readText(fragmentPath)

                if (cancelled.get()) return@Runnable

                uploadQueue.enqueue(
                    action = {
                        if (cancelled.get()) {
                            throw CancellationException(
                                "Shader loading was cancelled"
                            )
                        }

                        ShaderAssetLoader.createFromSource(
                            renderAPI = renderAPI,
                            vertexSource = vertexSource,
                            fragmentSource = fragmentSource
                        )
                    },
                    completion = { uploadResult ->
                        try {
                            val shader = uploadResult.getOrThrow()
                            request.succeed(shader)
                        } catch (exception: Throwable) {
                            request.fail(exception)
                        }
                    }
                )
            } catch (exception: Throwable) {
                if (!cancelled.get()) {
                    request.fail(exception)
                }
            } finally {
                workerReference.get()?.let(workerTasks::remove)
            }
        }

        try {
            val task = workerPool.submit(workerTask)
            workerReference.set(task)

            if (request.isFinished) {
                task.cancel(true)
            } else {
                workerTasks.add(task)
            }
        } catch (exception: Throwable) {
            request.fail(exception)
        }
    }

    private fun <T : Any> completedFuture(
        handle: AssetHandle<T>
    ): AssetFuture<AssetHandle<T>> {
        val future = AssetFuture<AssetHandle<T>> {
            false
        }

        future.complete(handle)
        return future
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return

        synchronized(lock) {
            textureRequests.values.toList().forEach { request ->
                request.cancelAll()
            }

            shaderRequests.values.toList().forEach { request ->
                request.cancelAll()
            }

            textureRequests.clear()
            shaderRequests.clear()
        }

        workerTasks.forEach {
            it.cancel(true)
        }

        workerTasks.clear()

        workerPool.shutdownNow()
        uploadQueue.close()

    }
}
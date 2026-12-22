package com.danhkenyon.engine.assets

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.resources.*
import com.danhkenyon.engine.rendering.resources.texture.*

class AssetManager(
    private val renderAPI: RenderAPI
) : AutoCloseable {

    private sealed interface AssetKey {

        data class TextureKey(
            val path: AssetPath,
            val config: TextureConfig
        ) : AssetKey

        data class ShaderKey(
            val vertexPath: AssetPath,
            val fragmentPath: AssetPath
        ) : AssetKey
    }

    private class AssetEntry(
        val resource: GPUResource,
        var references: Int = 0,
        var pinned: Boolean = false
    )

    private val lock = Any()
    private val cache = HashMap<AssetKey, AssetEntry>()

    @Volatile
    private var closed = false

    val isClosed: Boolean
        get() = closed

    val stats: AssetManagerStats
        get() = synchronized(lock) {
            AssetManagerStats(
                loadedAssetCount = cache.size,
                textureCount = cache.values.count {
                    it.resource is Texture
                },
                shaderCount = cache.values.count {
                    it.resource is ShaderProgram
                },
                totalReferences = cache.values.sumOf {
                    it.references
                }
            )
        }

    fun acquireTexture(
        path: AssetPath,
        config: TextureConfig = TextureConfig()
    ): AssetHandle<Texture> {
        val key = AssetKey.TextureKey(path, config)

        return acquire(key) {
            ImageAssetLoader.loadTexture(
                renderAPI,
                path,
                config
            )
        }
    }

    fun acquireShader(
        vertexPath: AssetPath,
        fragmentPath: AssetPath
    ): AssetHandle<ShaderProgram> {
        val key = AssetKey.ShaderKey(
            vertexPath,
            fragmentPath
        )

        return acquire(key) {
            ShaderAssetLoader.load(
                renderAPI,
                vertexPath,
                fragmentPath
            )
        }
    }

    private fun <T : GPUResource> acquire(
        key: AssetKey,
        loader: () -> T
    ): AssetHandle<T> = synchronized(lock) {

        ensureOpen()

        val entry = cache[key] ?: run {
            val resource = loader()

            AssetEntry(resource).also {
                cache[key] = it
            }
        }

        entry.references++

        @Suppress("UNCHECKED_CAST")
        val resource = entry.resource as T

        AssetHandle(resource) {
            release(key, entry)
        }
    }

    internal fun adoptTexture(
        path: AssetPath,
        config: TextureConfig,
        texture: Texture
    ): AssetHandle<Texture> = synchronized(lock) {
        ensureOpen()

        val key = AssetKey.TextureKey(path, config)

        val entry = cache[key] ?: AssetEntry(texture).also {
            cache[key] = it
        }

        if (entry.resource !== texture) {
            texture.dispose()
        }

        entry.references++

        AssetHandle(entry.resource as Texture) {
            release(key, entry)
        }
    }

    internal fun adoptShader(
        vertexPath: AssetPath,
        fragmentPath: AssetPath,
        shader: ShaderProgram
    ): AssetHandle<ShaderProgram> = synchronized(lock) {
        ensureOpen()

        val key = AssetKey.ShaderKey(
            vertexPath,
            fragmentPath
        )

        val entry = cache[key] ?: AssetEntry(shader).also {
            cache[key] = it
        }

        if (entry.resource !== shader) {
            shader.dispose()
        }

        entry.references++

        AssetHandle(entry.resource as ShaderProgram) {
            release(key, entry)
        }
    }

    internal fun tryAcquireTexture(
        path: AssetPath,
        config: TextureConfig = TextureConfig()
    ): AssetHandle<Texture>? {
        val key = AssetKey.TextureKey(path, config)
        return tryAcquire(key)
    }

    internal fun tryAcquireShader(
        vertexPath: AssetPath,
        fragmentPath: AssetPath
    ): AssetHandle<ShaderProgram>? {
        val key = AssetKey.ShaderKey(
            vertexPath,
            fragmentPath
        )

        return tryAcquire(key)
    }

    private fun <T : GPUResource> tryAcquire(
        key: AssetKey
    ): AssetHandle<T>? = synchronized(lock) {

        ensureOpen()

        val entry = cache[key] ?: return@synchronized null

        entry.references++

        @Suppress("UNCHECKED_CAST")
        val resource = entry.resource as T

        AssetHandle(resource) {
            release(key, entry)
        }
    }

    private fun release(
        key: AssetKey,
        entry: AssetEntry
    ) {
        synchronized(lock) {
            // Do not reject releases just because the manager is closed.
            // Outstanding handles must still release their references.
            if (cache[key] !== entry) return

            check(entry.references > 0) {
                "Asset reference count became negative"
            }

            entry.references--

            disposeIfUnused(key, entry)
        }
    }

    fun loadTexture(
        path: AssetPath,
        config: TextureConfig = TextureConfig()
    ): Texture = synchronized(lock) {

        ensureOpen()

        val key = AssetKey.TextureKey(path, config)

        val entry = cache[key] ?: run {
            val texture = ImageAssetLoader.loadTexture(
                renderAPI,
                path,
                config
            )

            AssetEntry(texture).also {
                cache[key] = it
            }
        }

        entry.pinned = true

        entry.resource as Texture
    }

    fun loadShader(
        vertexPath: AssetPath,
        fragmentPath: AssetPath
    ): ShaderProgram = synchronized(lock) {

        ensureOpen()

        val key = AssetKey.ShaderKey(
            vertexPath,
            fragmentPath
        )

        val entry = cache[key] ?: run {
            val shader = ShaderAssetLoader.load(
                renderAPI,
                vertexPath,
                fragmentPath
            )

            AssetEntry(shader).also {
                cache[key] = it
            }
        }

        entry.pinned = true

        entry.resource as ShaderProgram
    }

    fun unloadTexture(
        path: AssetPath,
        config: TextureConfig = TextureConfig()
    ): Boolean = unload(
        AssetKey.TextureKey(path, config)
    )

    fun unloadShader(
        vertexPath: AssetPath,
        fragmentPath: AssetPath
    ): Boolean = unload(
        AssetKey.ShaderKey(vertexPath, fragmentPath)
    )

    private fun unload(key: AssetKey): Boolean {
        synchronized(lock) {
            ensureOpen()

            val entry = cache[key] ?: return false

            if (!entry.pinned) return false

            entry.pinned = false

            disposeIfUnused(key, entry)

            return true
        }
    }

    private fun disposeIfUnused(
        key: AssetKey,
        entry: AssetEntry
    ) {
        if (entry.references != 0 || entry.pinned) return

        // Remove before disposal so a failed dispose cannot leave
        // a stale resource available for future acquisition.
        if (cache[key] !== entry) return

        cache.remove(key)

        entry.resource.dispose()
    }

    private fun ensureOpen() {
        check(!closed) {
            "AssetManager has already been closed"
        }
    }

    override fun close() {
        val resourcesToDispose = synchronized(lock) {
            if (closed) return

            closed = true

            val disposableEntries = mutableListOf<GPUResource>()

            val iterator = cache.entries.iterator()

            while (iterator.hasNext()) {
                val entry = iterator.next().value

                // Pinned resources lose their implicit ownership
                // during manager shutdown.
                entry.pinned = false

                if (entry.references == 0) {
                    disposableEntries.add(entry.resource)
                    iterator.remove()
                }
            }

            disposableEntries
        }

        var failure: RuntimeException? = null

        resourcesToDispose.forEach { resource ->
            try {
                resource.dispose()
            } catch (exception: Throwable) {
                if (failure == null) {
                    failure = RuntimeException(
                        "One or more assets failed to dispose"
                    )
                }

                failure.addSuppressed(exception)
            }
        }

        failure?.let { throw it }
    }
}
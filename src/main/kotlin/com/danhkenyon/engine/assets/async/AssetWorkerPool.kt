package com.danhkenyon.engine.assets.async

import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicInteger

class AssetWorkerPool(
    threadCount: Int = Runtime.getRuntime()
        .availableProcessors()
        .coerceAtLeast(2)
        .minus(1)
        .coerceAtLeast(1)
) : AutoCloseable {
    private val threadCounter = AtomicInteger(0)
    private val executor = Executors.newFixedThreadPool(
        threadCount,
        ThreadFactory { task ->
            Thread(
                task,
                "Nexus-AssetWorker-${threadCounter.incrementAndGet()}"
            ).apply {
                isDaemon = true
            }
        }
    )

    init {
        require(threadCount > 0) { "Asset worker thread count must be positive" }
    }

    fun submit(task: Runnable): Future<*> {
        return executor.submit(task)
    }
    fun <T> submit(task: () -> T): Future<T> {
        return executor.submit<T> {
            task()
        }
    }

    fun shutdown() {
        executor.shutdown()
    }
    fun shutdownNow() {
        executor.shutdownNow()
    }

    override fun close() {
        shutdown()
    }
}
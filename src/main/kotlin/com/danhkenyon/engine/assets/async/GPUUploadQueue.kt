package com.danhkenyon.engine.assets.async

import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CancellationException

class GPUUploadQueue : AutoCloseable {
    private val queue = ConcurrentLinkedQueue<UploadTask<*>>()
    private val lock = Any()
    private var closed = false
    private var renderThread: Thread? = null
    val pendingCount: Int
        get() = queue.size

    private class UploadTask<T : Any>(
        private val action: () -> T,
        private val completion: (Result<T>) -> Unit
    ) {
        fun execute() {
            val result = try { Result.success(action()) }
                catch (exception: Exception) {
                    Result.failure(exception)
                }
            completion(result)
        }

        fun cancel() {
            completion(Result.failure(
                CancellationException("GPU upload queue was closed")
            ))
        }
    }

    fun <T : Any> enqueue(
        action: () -> T,
        completion: (Result<T>) -> Unit
    ) {
        synchronized(lock) {
            check(!closed) { "GPU upload queue has been closed" }
            queue.add(UploadTask(action, completion))
        }
    }

    fun bindRenderThread() {
        synchronized(lock) {
            val currentThread = Thread.currentThread()

            check(renderThread == null || renderThread === currentThread) {
                "GPU upload queue is already bound to another thread"
            }

            check(!closed) { "GPU upload queue has been closed" }

            renderThread = currentThread
        }
    }

    fun process(
        maxTasks: Int = Int.MAX_VALUE
    ): Int {
        require(maxTasks > 0)

        check(Thread.currentThread() === renderThread) {
            "GPU uploads must run on the bound render thread"
        }

        synchronized(lock) {
            check(!closed) {
                "GPU upload queue has been closed"
            }
        }

        var processed = 0

        while (processed < maxTasks) {
            val task = queue.poll() ?: break

            task.execute()
            processed++
        }

        return processed
    }

    override fun close() {
        val pendingTasks = synchronized(lock) {
            if (closed) return

            closed = true

            buildList {
                while (true) {
                    add(queue.poll() ?: break)
                }
            }
        }

        pendingTasks.forEach { task ->
            try {
                task.cancel()
            } catch (_: Exception) { }
        }
    }
}
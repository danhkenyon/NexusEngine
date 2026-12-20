package com.danhkenyon.engine.assets.async

import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class AssetFuture<T : Any> internal constructor(
    private val cancellationAction: () -> Boolean
) {
    private val stateReference = AtomicReference(AssetLoadState.PENDING)
    private val completion = CompletableFuture<T>()
    private val failureReference = AtomicReference<Throwable?>(null)

    val state: AssetLoadState
        get() = stateReference.get()

    val isDone: Boolean
        get() = state in setOf(
            AssetLoadState.LOADED,
            AssetLoadState.FAILED,
            AssetLoadState.CANCELLED
        )

    val isSuccessful: Boolean
        get() = state == AssetLoadState.LOADED

    val error: Throwable?
        get() = failureReference.get()

    fun get(): T = completion.get()

    fun get(timeout: Long, unit: TimeUnit): T =
        completion.get(timeout, unit)

    fun cancel(): Boolean {
        if (isDone) return false
        if (!cancellationAction()) return false

        return markCancelled()
    }

    internal fun transition(expected: AssetLoadState, next: AssetLoadState): Boolean {
        if (isTerminal(expected) || isTerminal(next)) return false
        return stateReference.compareAndSet(expected, next)
    }
    internal fun complete(value: T): Boolean {
        while (true) {
            val current = stateReference.get()
            if (isTerminal(current)) return false

            if (stateReference.compareAndSet(current, AssetLoadState.LOADED)) {
                completion.complete(value)
                return true
            }
        }
    }
    internal fun fail(throwable: Throwable): Boolean {
        while (true) {
            val current = stateReference.get()
            if (isTerminal(current)) return false

            if (stateReference.compareAndSet(current, AssetLoadState.FAILED)) {
                failureReference.set(throwable)
                completion.completeExceptionally(throwable)
                return true
            }
        }
    }
    internal fun markCancelled(): Boolean {
        while (true) {
            val current = stateReference.get()
            if (isTerminal(current)) return false

            if (stateReference.compareAndSet(current, AssetLoadState.CANCELLED)) {
                completion.cancel(false)
                return true
            }
        }
    }
    private fun isTerminal(state: AssetLoadState): Boolean =
                state == AssetLoadState.LOADED ||
                state == AssetLoadState.FAILED ||
                state == AssetLoadState.CANCELLED
}
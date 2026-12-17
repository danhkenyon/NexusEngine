package com.danhkenyon.engine.event

import java.util.concurrent.*
import java.util.concurrent.atomic.*

class EventBus(
    private val onListenerError: (Event, Throwable) -> Unit = { _, error ->
        error.printStackTrace()
    }
) {
    private class Handler<T : Event>(
        val priority: EventPriority,
        val order: Long,
        val listener: (T) -> Unit
    ) {
        val active = AtomicBoolean(true)
    }

    private val handlers = ConcurrentHashMap<Class<out Event>, CopyOnWriteArrayList<Handler<*>>>()
    private val queue = ConcurrentLinkedQueue<Event>()
    private val sequence = AtomicLong(0)

    inline fun <reified T : Event> subscribe(
        priority: EventPriority = EventPriority.NORMAL,
        noinline listener: (T) -> Unit
    ): Subscription = subscribe(T::class.java, priority, listener)

    fun <T : Event> subscribe(
        type: Class<T>,
        priority: EventPriority = EventPriority.NORMAL,
        listener: (T) -> Unit
    ): Subscription {
        val handler = Handler(
            priority = priority,
            order = sequence.getAndIncrement(),
            listener = listener
        )
        val list = handlers.computeIfAbsent(type) {
            CopyOnWriteArrayList()
        }

        list.add(handler)

        return Subscription {
            if (handler.active.compareAndSet(true, false)) {
                list.remove(handler)
            }
        }
    }

    fun post(event: Event) {
        val listeners = handlers[event.javaClass] ?: return
        val ordered = listeners.sortedWith(
            compareByDescending<Handler<*>> { it.priority.ordinal }
                .thenBy { it.order }
        )

        for (handler in ordered) {
            if (!handler.active.get()) continue

            try {
                @Suppress("UNCHECKED_CAST")
                (handler as Handler<Event>).listener(event)
            } catch (exception: Throwable) {
                onListenerError(event, exception)
            }
        }
    }

    fun queue(event: Event) {
        queue.add(event)
    }
    fun dispatchQueued(maxEvents: Int = Int.MAX_VALUE): Int {
        require(maxEvents >= 0)
        var dispatched = 0

        while (dispatched < maxEvents) {
            val event = queue.poll() ?: break

            post(event)
            dispatched++
        }

        return dispatched
    }

    fun clear() {
        handlers.values.forEach { list ->
            list.forEach { it.active.set(false) }
            list.clear()
        }

        queue.clear()
    }
    fun clearQueued() {
        queue.clear()
    }

    fun listenerCount(): Int {
        return handlers.values.sumOf { it.size }
    }
    fun queuedEventCount(): Int {
        return queue.size
    }
}
package com.danhkenyon.engine.event

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EventBusTest {
    private data class SampleEvent(val value: Int) : Event

    @Test
    fun `listeners run in priority order and preserve registration order for ties`() {
        val bus = EventBus()
        val calls = mutableListOf<String>()

        bus.subscribe<SampleEvent>(EventPriority.NORMAL) { calls += "normal-first" }
        bus.subscribe<SampleEvent>(EventPriority.HIGH) { calls += "high" }
        bus.subscribe<SampleEvent>(EventPriority.NORMAL) { calls += "normal-second" }

        bus.post(SampleEvent(1))

        assertEquals(listOf("high", "normal-first", "normal-second"), calls)
    }

    @Test
    fun `queued events are dispatched up to the requested limit`() {
        val bus = EventBus()
        val received = mutableListOf<Int>()
        bus.subscribe<SampleEvent> { received += it.value }

        bus.queue(SampleEvent(1))
        bus.queue(SampleEvent(2))
        bus.queue(SampleEvent(3))

        assertEquals(2, bus.dispatchQueued(maxEvents = 2))
        assertEquals(listOf(1, 2), received)
        assertEquals(1, bus.queuedEventCount())

        assertEquals(1, bus.dispatchQueued())
        assertEquals(listOf(1, 2, 3), received)
        assertEquals(0, bus.queuedEventCount())
    }

    @Test
    fun `subscription can be removed and repeated removal is harmless`() {
        val bus = EventBus()
        var calls = 0
        val subscription = bus.subscribe<SampleEvent> { calls++ }

        assertEquals(1, bus.listenerCount())
        subscription.unsubscribe()
        subscription.unsubscribe()

        bus.post(SampleEvent(1))

        assertEquals(0, bus.listenerCount())
        assertEquals(0, calls)
        assertFalse(bus.queuedEventCount() > 0)
    }

    @Test
    fun `clear removes listeners and queued events`() {
        val bus = EventBus()
        bus.subscribe<SampleEvent> { }
        bus.queue(SampleEvent(1))

        bus.clear()

        assertEquals(0, bus.listenerCount())
        assertEquals(0, bus.queuedEventCount())
        assertTrue(bus.dispatchQueued() == 0)
    }
}

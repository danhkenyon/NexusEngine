package com.danhkenyon.engine.event.events.input

import com.danhkenyon.engine.event.Event

data class MouseMovedEvent(
    val x: Double,
    val y: Double,
    val deltaX: Double,
    val deltaY: Double
) : Event
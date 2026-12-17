package com.danhkenyon.engine.event.events.input

import com.danhkenyon.engine.event.Event

data class MouseScrolledEvent(val xOffset: Double, val yOffset: Double) : Event
package com.danhkenyon.engine.event.events.input

import com.danhkenyon.engine.event.Event
import com.danhkenyon.engine.input.MouseButton

data class MouseButtonReleasedEvent(
    val button: MouseButton,
    val modifiers: Int
) : Event
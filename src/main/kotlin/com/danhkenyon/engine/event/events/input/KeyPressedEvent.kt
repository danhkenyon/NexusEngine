package com.danhkenyon.engine.event.events.input

import com.danhkenyon.engine.event.Event
import com.danhkenyon.engine.input.Key

data class KeyPressedEvent(
    val key: Key,
    val modifiers: Int,
    val repeat: Boolean
) : Event
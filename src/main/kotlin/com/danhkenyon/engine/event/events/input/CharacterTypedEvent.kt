package com.danhkenyon.engine.event.events.input

import com.danhkenyon.engine.event.Event

data class CharacterTypedEvent(
    val character: Char
) : Event
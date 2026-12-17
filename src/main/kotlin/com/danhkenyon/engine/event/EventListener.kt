package com.danhkenyon.engine.event

fun interface EventListener<T : Event> {
    fun onEvent(event: T)
}
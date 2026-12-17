package com.danhkenyon.engine.input.type

data class ControllerState(
    val id: Int,
    val name: String,
    val axes: List<Float>,
    val buttons: List<Boolean>
)
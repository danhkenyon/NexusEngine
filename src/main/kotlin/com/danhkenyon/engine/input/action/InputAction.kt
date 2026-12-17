package com.danhkenyon.engine.input.action

data class InputAction(
    val name: String,
    val bindings: MutableSet<InputBinding> = mutableSetOf()
) {
    fun bind(binding: InputBinding) {
        bindings.add(binding)
    }
    fun unbind(binding: InputBinding) {
        bindings.remove(binding)
    }
}
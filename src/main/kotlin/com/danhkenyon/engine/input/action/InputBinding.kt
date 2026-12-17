package com.danhkenyon.engine.input.action

sealed interface InputBinding {
    data class Key(val key: com.danhkenyon.engine.input.Key) : InputBinding
    data class Mouse(val button: com.danhkenyon.engine.input.MouseButton) : InputBinding
}
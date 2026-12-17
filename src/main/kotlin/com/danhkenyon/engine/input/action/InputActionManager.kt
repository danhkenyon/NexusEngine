package com.danhkenyon.engine.input.action

import com.danhkenyon.engine.input.Input

class InputActionManager(private val input: Input) {
    private val actions = mutableMapOf<String, InputAction>()

    fun register(action: InputAction) {
        require(action.name.isNotBlank()) { "Input action name cannot be empty" }
        require(action.name !in actions) { "Input action '${action.name}' already exists" }

        actions[action.name] = action
    }

    fun get(name: String): InputAction? {
        return actions[name]
    }

    fun isPressed(name: String): Boolean {
        return isMatching(name) { binding ->
            when (binding) {
                is InputBinding.Key -> input.isKeyPressed(binding.key)
                is InputBinding.Mouse -> input.isMouseButtonPressed(binding.button)
            }
        }
    }
    fun isDown(name: String): Boolean {
        return isMatching(name) { binding ->
            when (binding) {
                is InputBinding.Key -> input.isKeyDown(binding.key)
                is InputBinding.Mouse -> input.isMouseButtonDown(binding.button)
            }
        }
    }
    fun isReleased(name: String): Boolean {
        return isMatching(name) { binding ->
            when (binding) {
                is InputBinding.Key -> input.isKeyReleased(binding.key)
                is InputBinding.Mouse -> input.isMouseButtonReleased(binding.button)
            }
        }
    }

    private fun isMatching(
        name: String,
        predicate: (InputBinding) -> Boolean
    ): Boolean {
        val action = actions[name] ?: return false
        return action.bindings.any(predicate)
    }

    fun remove(name: String) {
        actions.remove(name)
    }
    fun clear() {
        actions.clear()
    }
}
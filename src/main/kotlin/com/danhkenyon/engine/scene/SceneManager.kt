package com.danhkenyon.engine.scene

import com.danhkenyon.engine.core.EngineContext
import com.danhkenyon.engine.core.EngineModule

/**
 * Optional engine module that owns scenes and forwards engine callbacks to
 * the currently active scene. Register it with Engine before starting.
 */
class SceneManager : EngineModule {
    private val scenesByName = LinkedHashMap<String, Scene>()

    var activeScene: Scene? = null
        private set

    val scenes: List<Scene>
        get() = scenesByName.values.toList()

    fun addScene(scene: Scene, makeActive: Boolean = false): Scene {
        require(scenesByName[scene.name] == null) {
            "A scene named '${scene.name}' is already registered."
        }
        scenesByName[scene.name] = scene
        if (makeActive || activeScene == null) setActiveScene(scene.name)
        return scene
    }

    fun getScene(name: String): Scene? = scenesByName[name]

    fun setActiveScene(name: String) {
        val next = scenesByName[name]
            ?: throw IllegalArgumentException("No scene named '$name' is registered.")
        if (activeScene === next) return

        activeScene?.deactivate()
        activeScene = next
        try {
            next.activate()
        } catch (exception: Throwable) {
            activeScene = null
            throw exception
        }
    }

    fun removeScene(name: String): Boolean {
        val scene = scenesByName.remove(name) ?: return false
        if (activeScene === scene) {
            scene.deactivate()
            activeScene = null
        }
        scene.clear()
        return true
    }

    override fun onFixedUpdate(context: EngineContext, fixedDeltaTime: Double) {
        activeScene?.fixedUpdate(fixedDeltaTime)
    }

    override fun onUpdate(context: EngineContext, deltaTime: Double) {
        activeScene?.update(deltaTime)
    }

    override fun onRender(context: EngineContext) {
        activeScene?.render()
    }

    override fun onShutdown(context: EngineContext) {
        activeScene?.deactivate()
        activeScene = null
        scenesByName.values.forEach { it.clear() }
        scenesByName.clear()
    }
}

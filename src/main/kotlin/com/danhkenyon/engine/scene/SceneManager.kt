package com.danhkenyon.engine.scene

import com.danhkenyon.engine.core.EngineContext
import com.danhkenyon.engine.core.EngineModule

/**
 * Optional engine module that owns scenes and forwards engine callbacks to
 * the currently active scene. Register it with Engine before starting.
 *
 * Scenes may be assembled before engine startup; component onAttach callbacks
 * are deferred until the module receives onInitialize.
 */
class SceneManager : EngineModule {
    private val scenesByName = LinkedHashMap<String, Scene>()
    private var initialized = false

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

        if (initialized) activeScene?.deactivate()
        activeScene = next
        if (initialized) {
            try {
                next.activate()
            } catch (exception: Throwable) {
                activeScene = null
                throw exception
            }
        }
    }

    fun removeScene(name: String): Boolean {
        val scene = scenesByName.remove(name) ?: return false
        if (activeScene === scene) {
            if (initialized) scene.deactivate()
            activeScene = null
        }
        scene.clear()
        return true
    }

    override fun onInitialize(context: EngineContext) {
        initialized = true
        activeScene?.activate()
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
        initialized = false
        scenesByName.values.forEach { it.clear() }
        scenesByName.clear()
    }
}

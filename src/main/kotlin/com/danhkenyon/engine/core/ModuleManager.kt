package com.danhkenyon.engine.core

class ModuleManager(
    private val context: EngineContext
) {
    private val modules = mutableListOf<EngineModule>()
    private val initializedModules = mutableListOf<EngineModule>()

    fun register(module: EngineModule) {
        check(initializedModules.isEmpty()) {
            "Cannot register modules after initialization"
        }

        require(modules.none { it === module }) {
            "Module is already registered"
        }

        modules.add(module)
    }

    fun initialize() {
        for (module in modules) {
            module.onInitialize(context)
            initializedModules.add(module)
        }
    }

    fun beginFrame() {
        for (module in initializedModules) {
            module.onBeginFrame(context)
        }
    }
    fun fixedUpdate(deltaTime: Double) {
        for (module in initializedModules) {
            module.onFixedUpdate(context, deltaTime)
        }
    }
    fun update(deltaTime: Double) {
        for (module in initializedModules) {
            module.onUpdate(context, deltaTime)
        }
    }

    fun render() {
        for (module in initializedModules) {
            module.onRender(context)
        }
    }
    fun shutdown() {
        for (module in initializedModules.asReversed()) {
            try {
                module.onShutdown(context)
            } catch (exception: Exception) {
                context.logger.error(
                    "Failed to shut down module ${module.javaClass.simpleName}",
                    exception
                )
            }
        }

        initializedModules.clear()
    }
}
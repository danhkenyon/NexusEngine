package com.danhkenyon.engine

import com.danhkenyon.engine.core.*
import com.danhkenyon.engine.input.*
import com.danhkenyon.engine.core.logger.*
import com.danhkenyon.engine.event.EventBus
import com.danhkenyon.engine.event.events.engine.*
import com.danhkenyon.engine.window.*

class Engine(val config: EngineConfig = EngineConfig()) {
    @Volatile
    var state: EngineState = EngineState.NEW
        private set

    private lateinit var eventBus: EventBus

    private val logger = Logger()
    private val input = Input()

    private var window: Window? = null
    private var context: EngineContext? = null
    private var moduleManager: ModuleManager? = null

    private var running = false

    val isRunning: Boolean
        get() = state == EngineState.RUNNING

    fun registerModule(module: EngineModule) {
        check(state == EngineState.NEW) { "Modules must be registered before the engine starts" }

        val manager = moduleManager
        if (manager != null) manager.register(module) else pendingModules.add(module)
    }

    private val pendingModules = mutableListOf<EngineModule>()

    fun run() {
        check(state == EngineState.NEW) { "Engine can only be started once" }

        state = EngineState.INITIALIZING

        logger.info("Starting Nexus Engine")
        logger.info("Rendering API: ${config.renderAPI}")

        try {
            initialise()

            state = EngineState.RUNNING
            running = true
            eventBus.post(EngineStartedEvent)

            logger.info("Nexus Engine started")

            mainLoop()

        } catch (exception: Throwable) {
            state = EngineState.FAILED

            logger.error(
                "Engine encountered a fatal error",
                exception
            )

            throw exception
        } finally {
            shutdown()
        }
    }

    private fun initialise() {
        val createdWindow = WindowManager.create(
            config.renderAPI,
            config.window
        )

        window = createdWindow
        createdWindow.create()

        logger.info("Window created successfully")
        eventBus = EventBus { event, error ->
            logger.error(
                "Error handling event ${event.javaClass.simpleName}",
                error
            )
        }

        val engineContext = EngineContext(
            config = config,
            window = createdWindow,
            logger = logger,
            eventBus = eventBus,
            input = input,
            stopAction = { stop() }
        )

        context = engineContext

        val manager = ModuleManager(engineContext)

        manager.register(InputModule())

        for (module in pendingModules) {
            manager.register(module)
        }

        moduleManager = manager

        manager.initialize()

        logger.info("Engine modules initialised")
    }

    private fun mainLoop() {
        val manager = moduleManager
            ?: throw IllegalStateException("Module manager not initialised")
        val activeWindow = window
            ?: throw IllegalStateException("Window not initialised")

        val fixedDelta = 1.0 / config.targetUPS

        var previousTime = System.nanoTime()
        var accumulator = 0.0

        while (running && state == EngineState.RUNNING && !activeWindow.shouldClose()) {
            val currentTime = System.nanoTime()
            val rawDelta = (currentTime - previousTime) / 1_000_000_000.0

            previousTime = currentTime
            val deltaTime = rawDelta.coerceIn(
                0.0,
                config.maxFrameDelta
            )

            accumulator += deltaTime
            manager.beginFrame()
            activeWindow.pollEvents()
            eventBus.dispatchQueued()

            while (accumulator >= fixedDelta) {
                manager.fixedUpdate(fixedDelta)
                accumulator -= fixedDelta
            }

            manager.update(deltaTime)
            manager.render()
            activeWindow.present()
        }
    }

    fun stop() {
        if (state == EngineState.RUNNING) {
            running = false
            state = EngineState.STOPPING
            eventBus.post(EngineStoppingEvent)
        }
    }

    fun getWindow(): Window? = window

    private fun shutdown() {
        running = false

        if (state != EngineState.FAILED) {
            state = EngineState.STOPPING
        }

        logger.info("Shutting down Nexus Engine")

        try {
            moduleManager?.shutdown()
        } catch (exception: Exception) {
            logger.error("Failed to shut down engine modules", exception)
        }

        eventBus.clear()

        try {
            window?.destroy()
        } catch (exception: Exception) {
            logger.error("Failed to destroy window", exception)
        }

        window = null
        context = null
        moduleManager = null

        if (state != EngineState.FAILED) {
            state = EngineState.STOPPED
            eventBus.post(EngineStoppedEvent)
        }

        logger.info("Nexus Engine stopped")
    }
}
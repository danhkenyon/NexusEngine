package com.danhkenyon.engine

import com.danhkenyon.engine.core.*
import com.danhkenyon.engine.core.logger.*
import com.danhkenyon.engine.event.EventBus
import com.danhkenyon.engine.event.events.engine.*
import com.danhkenyon.engine.input.*
import com.danhkenyon.engine.rendering.*
import com.danhkenyon.engine.rendering.factories.RendererFactory
import com.danhkenyon.engine.window.*

import java.util.concurrent.locks.LockSupport

class Engine(val config: EngineConfig = EngineConfig()) {

    @Volatile
    var state: EngineState = EngineState.NEW
        private set

    @Volatile
    private var running = false

    private var eventBus: EventBus? = null

    private val logger = Logger()
    private val input = Input()

    private var window: Window? = null
    private var context: EngineContext? = null
    private var moduleManager: ModuleManager? = null

    private var renderer: Renderer? = null
    private var renderContext: RenderContext? = null

    private val pendingModules = mutableListOf<EngineModule>()

    val isRunning: Boolean
        get() = state == EngineState.RUNNING

    fun registerModule(module: EngineModule) {
        check(state == EngineState.NEW) { "Modules must be registered before the engine starts." }

        val manager = moduleManager

        if (manager != null) manager.register(module)
        else pendingModules.add(module)
    }

    fun run() {
        check(state == EngineState.NEW) { "Engine can only be started once." }

        state = EngineState.INITIALIZING

        logger.info("Starting Nexus Engine")
        logger.info("Rendering API: ${config.renderAPI}")

        try {
            initialise()

            state = EngineState.RUNNING
            running = true

            eventBus?.post(EngineStartedEvent)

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

        val activeEventBus = EventBus { event, error ->
            logger.error(
                "Error handling event ${event.javaClass.simpleName}",
                error
            )
        }

        eventBus = activeEventBus

        val engineContext = EngineContext(
            config = config,
            window = createdWindow,
            logger = logger,
            eventBus = activeEventBus,
            input = input,
            stopAction = { stop() }
        )

        context = engineContext

        val activeRenderer = RendererFactory.create(config.renderAPI)
        renderer = activeRenderer

        val activeRenderContext = RenderContext(
            engine = engineContext,
            settings = config.renderSettings
        )

        renderContext = activeRenderContext

        activeRenderer.initialize(activeRenderContext)

        logger.info("Renderer initialised successfully")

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
            ?: throw IllegalStateException("Module manager not initialised.")
        val activeWindow = window
            ?: throw IllegalStateException("Window not initialised.")
        val activeRenderer = renderer
            ?: throw IllegalStateException("Renderer not initialised.")
        val activeEventBus = eventBus
            ?: throw IllegalStateException("Event bus not initialised.")

        val fixedDelta = 1.0 / config.targetUPS
        val targetFrameTimeNs = config.maxFPS?.let { 1_000_000_000L / it }
        var previousTime = System.nanoTime()
        var accumulator = 0.0

        while (running && state == EngineState.RUNNING && !activeWindow.shouldClose()) {
            val frameStartTime = System.nanoTime()
            val rawDelta = (frameStartTime - previousTime) / 1_000_000_000.0
            previousTime = frameStartTime

            val deltaTime = rawDelta.coerceIn(
                0.0,
                config.maxFrameDelta
            )

            accumulator += deltaTime

            manager.beginFrame()
            activeWindow.pollEvents()
            activeEventBus.dispatchQueued()

            while (accumulator >= fixedDelta) {
                manager.fixedUpdate(fixedDelta)
                accumulator -= fixedDelta
            }

            manager.update(deltaTime)
            activeRenderer.beginFrame()
            manager.render()
            activeRenderer.endFrame()

            if (targetFrameTimeNs != null) {
                val elapsed = System.nanoTime() - frameStartTime
                val remaining = targetFrameTimeNs - elapsed

                if (remaining > 0L) {
                    LockSupport.parkNanos(remaining)
                }
            }
        }
    }

    fun stop() {
        if (state == EngineState.RUNNING) {
            running = false
            state = EngineState.STOPPING

            eventBus?.post(EngineStoppingEvent)
        }
    }

    private fun shutdown() {
        running = false

        if (state == EngineState.RUNNING) {
            state = EngineState.STOPPING
            eventBus?.post(EngineStoppingEvent)
        } else if (state != EngineState.FAILED) {
            state = EngineState.STOPPING
        }

        logger.info("Shutting down Nexus Engine")

        try {
            moduleManager?.shutdown()
        } catch (exception: Exception) {
            logger.error(
                "Failed to shut down engine modules",
                exception
            )
        }

        try {
            renderer?.shutdown()
        } catch (exception: Exception) {
            logger.error(
                "Failed to shut down renderer",
                exception
            )
        }

        renderer = null
        renderContext = null

        try {
            window?.destroy()
        } catch (exception: Exception) {
            logger.error("Failed to destroy window", exception)
        }

        window = null

        if (state != EngineState.FAILED) {
            state = EngineState.STOPPED
            eventBus?.post(EngineStoppedEvent)
        }

        eventBus?.clear()
        eventBus = null
        context = null
        moduleManager = null

        logger.info("Nexus Engine stopped")
    }

    fun getWindow(): Window? = window
    fun getRenderer(): Renderer? = renderer
    fun getInput(): Input = input
    fun getEventBus(): EventBus? = eventBus
}
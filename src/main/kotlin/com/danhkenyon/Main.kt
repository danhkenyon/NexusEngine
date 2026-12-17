package com.danhkenyon

import org.lwjgl.opengl.GL11.*

import com.danhkenyon.engine.*
import com.danhkenyon.engine.core.*
import com.danhkenyon.engine.event.EventPriority
import com.danhkenyon.engine.event.events.input.*
import com.danhkenyon.engine.event.events.window.*
import com.danhkenyon.engine.input.*
import com.danhkenyon.engine.window.*

fun main() {
    val engine = Engine(
        EngineConfig(
            renderAPI = RenderAPI.OPENGL,
            window = WindowConfig(
                title = "Nexus Engine - Phase 2",
                width = 1280,
                height = 720
            )
        )
    )

    engine.registerModule(object : EngineModule {
        override fun onInitialize(context: EngineContext) {
            context.logger.info("Test module initialised")

            context.eventBus.subscribe<KeyPressedEvent>(priority = EventPriority.LOW) { event ->
                context.logger.info("[LOW] Key pressed: ${event.key}")
            }
            context.eventBus.subscribe<KeyPressedEvent>(priority = EventPriority.HIGH) { event ->
                context.logger.info("[HIGH] Key pressed: ${event.key}")
            }

            context.eventBus.subscribe<MouseButtonPressedEvent> { event ->
                context.logger.info("Mouse pressed: ${event.button}")
            }

            context.eventBus.subscribe<WindowFocusChangedEvent> { event ->
                context.logger.info("Window focused: ${event.focused}")
            }
        }

        override fun onUpdate(context: EngineContext, deltaTime: Double) {
            val input = context.input

            if (input.isKeyPressed(Key.SPACE)) context.logger.info("Jump!")
            if (input.isKeyDown(Key.ESCAPE)) context.stopEngine()
        }

        override fun onRender(context: EngineContext) {
            if (context.config.renderAPI == RenderAPI.OPENGL) {
                glClearColor(
                    0.08f,
                    0.08f,
                    0.12f,
                    1.0f
                )

                glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
            }
        }

        override fun onShutdown(context: EngineContext) {
            context.logger.info("Test module shut down")
        }
    })
    engine.registerModule(object : EngineModule {
        override fun onInitialize(context: EngineContext) {
            context.logger.info("Test module 2 initialised")
        }

        override fun onUpdate(context: EngineContext, deltaTime: Double) {}
        override fun onRender(context: EngineContext) {}

        override fun onShutdown(context: EngineContext) {
            context.logger.info("Test module 2 shut down")
        }
    })

    engine.run()
}

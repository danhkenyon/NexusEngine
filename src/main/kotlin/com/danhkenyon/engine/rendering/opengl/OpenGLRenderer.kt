package com.danhkenyon.engine.rendering.opengl

import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.rendering.*
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL11.*

class OpenGLRenderer : Renderer {
    override var state: RendererState = RendererState.NEW
        private set
    override var capabilities: RendererCapabilities? = null
        private set

    var openGLCapabilities: OpenGLCapabilities? = null
        private set
    var info: OpenGLInfo? = null
        private set

    private var context: RenderContext? = null
    private var debug: OpenGLDebug? = null

    private var lastFramebufferWidth = -1
    private var lastFramebufferHeight = -1

    override fun initialize(context: RenderContext) {
        check(state == RendererState.NEW) { "OpenGL renderer has already been initialized." }

        state = RendererState.INITIALIZING

        try {
            require(context.config.renderAPI == RenderAPI.OPENGL) { "OpenGLRenderer requires RenderAPI.OPENGL." }
            require(context.window.isCreated) { "The GLFW window must be created before initializing OpenGL." }

            this.context = context

            val glCapabilities = GL.getCapabilities()
            val graphicsInfo = OpenGLInfo.query()
            info = graphicsInfo

            openGLCapabilities = OpenGLCapabilities(
                majorVersion = graphicsInfo.majorVersion,
                minorVersion = graphicsInfo.minorVersion,
                supportsDebugOutput = glCapabilities.OpenGL43 || glCapabilities.GL_KHR_debug,
                supportsComputeShaders = glCapabilities.OpenGL43,
                supportsInstancing = glCapabilities.OpenGL31,
                supportsGeometryShaders = glCapabilities.OpenGL32,
                supportsTessellationShaders = glCapabilities.OpenGL40,
                supportsDirectStateAccess = glCapabilities.OpenGL45 || glCapabilities.GL_ARB_direct_state_access
            )
            capabilities = RendererCapabilities(
                api = RenderAPI.OPENGL,
                apiVersion = graphicsInfo.version,
                vendor = graphicsInfo.vendor,
                renderer = graphicsInfo.renderer,
                supportsVSync = context.config.window.vsync,
                supportsComputeShaders = glCapabilities.OpenGL43,
                supportsInstancing = glCapabilities.OpenGL31,
                supportsGeometryShaders = glCapabilities.OpenGL32,
                maxTextureSize = graphicsInfo.maxTextureSize
            )

            configureOpenGL(context)

            debug = OpenGLDebug(context.engine.logger).also { it.initialize() }
            state = RendererState.READY

            context.engine.logger.info("OpenGL renderer initialised: ${graphicsInfo.vendor} - ${graphicsInfo.renderer}")
            context.engine.logger.info("OpenGL version: ${graphicsInfo.version}")
            context.engine.logger.info("GLSL version: ${graphicsInfo.shadingLanguageVersion}")
        } catch (exception: Exception) {
            state = RendererState.FAILED

            try {
                debug?.shutdown()
            } catch (_: Exception) { }

            debug = null
            capabilities = null
            openGLCapabilities = null
            info = null
            this.context = null

            throw exception
        }
    }

    private fun configureOpenGL(context: RenderContext) {
        val settings = context.settings

        configureDepth(settings.depthTest, settings.depthWrite, settings.depthFunction)
        configureStencil(settings.stencilTest)

        updateViewport(context)
    }

    private fun configureDepth(
        enabled: Boolean,
        writeEnabled: Boolean,
        function: DepthFunction
    ) {
        if (enabled) glEnable(GL_DEPTH_TEST)
        else glDisable(GL_DEPTH_TEST)

        glDepthMask(writeEnabled)
        glDepthFunc(function.toOpenGL())
    }

    private fun configureStencil(enabled: Boolean) {
        if (enabled) glEnable(GL_STENCIL_TEST)
        else glDisable(GL_STENCIL_TEST)
    }

    private fun DepthFunction.toOpenGL(): Int =
        when (this) {
            DepthFunction.NEVER -> GL_NEVER
            DepthFunction.LESS -> GL_LESS
            DepthFunction.EQUAL -> GL_EQUAL
            DepthFunction.LESS_OR_EQUAL -> GL_LEQUAL
            DepthFunction.GREATER -> GL_GREATER
            DepthFunction.NOT_EQUAL -> GL_NOTEQUAL
            DepthFunction.GREATER_OR_EQUAL -> GL_GEQUAL
            DepthFunction.ALWAYS -> GL_ALWAYS
        }

    private fun updateViewport(context: RenderContext) {
        val width = context.window.framebufferWidth
        val height = context.window.framebufferHeight

        if (
            width != lastFramebufferWidth ||
            height != lastFramebufferHeight
        ) {
            glViewport(0, 0, width, height)

            lastFramebufferWidth = width
            lastFramebufferHeight = height
        }
    }

    override fun beginFrame() {
        check(state == RendererState.READY) {
            "Cannot begin frame while renderer is in state $state."
        }

        val activeContext = checkNotNull(context)
        val settings = activeContext.settings

        updateViewport(activeContext)

        configureDepth(
            settings.depthTest,
            settings.depthWrite,
            settings.depthFunction
        )

        configureStencil(settings.stencilTest)

        glClearColor(
            settings.clearRed,
            settings.clearGreen,
            settings.clearBlue,
            settings.clearAlpha
        )

        var clearMask = 0

        if (settings.clearColorBuffer) {
            clearMask = clearMask or GL_COLOR_BUFFER_BIT
        }

        if (settings.clearDepthBuffer) {
            glDepthMask(true)
            clearMask = clearMask or GL_DEPTH_BUFFER_BIT
        }

        if (settings.clearStencilBuffer) {
            glStencilMask(0xFF)
            glClearStencil(0)
            clearMask = clearMask or GL_STENCIL_BUFFER_BIT
        }

        if (clearMask != 0) {
            glClear(clearMask)
        }

        glDepthMask(settings.depthWrite)
        glStencilMask(0xFF)

        state = RendererState.FRAME_STARTED
    }

    override fun endFrame() {
        check(state == RendererState.FRAME_STARTED) {
            "Cannot end frame while renderer is in state $state."
        }

        val activeContext = checkNotNull(context)
        activeContext.window.present()

        state = RendererState.READY
    }

    override fun shutdown() {
        if (state == RendererState.SHUTDOWN) return

        if (state == RendererState.NEW) {
            state = RendererState.SHUTDOWN
            return
        }

        state = RendererState.SHUTTING_DOWN

        try {
            debug?.shutdown()
        } finally {
            debug = null
            capabilities = null
            openGLCapabilities = null
            info = null
            context = null

            lastFramebufferWidth = -1
            lastFramebufferHeight = -1

            state = RendererState.SHUTDOWN
        }
    }
}
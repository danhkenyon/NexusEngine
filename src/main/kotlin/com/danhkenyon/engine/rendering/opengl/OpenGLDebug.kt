package com.danhkenyon.engine.rendering.opengl

import com.danhkenyon.engine.core.logger.Logger
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL43.*
import org.lwjgl.opengl.GLDebugMessageCallback

class OpenGLDebug(private val logger: Logger) {
    private var callback: GLDebugMessageCallback? = null

    val isEnabled: Boolean
        get() = callback != null

    fun initialize() {
        if (callback != null) return

        val capabilities = org.lwjgl.opengl.GL.getCapabilities()

        if (!capabilities.OpenGL43 && !capabilities.GL_KHR_debug) {
            logger.info("OpenGL debug output is not supported")
            return
        }

        glEnable(GL_DEBUG_OUTPUT)
        glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS)

        val debugCallback = GLDebugMessageCallback.create { source, type, id, severity, length, message, userParam ->
            val messageText = GLDebugMessageCallback.getMessage(
                length,
                message
            )

            val description = buildString {
                append("OpenGL Debug Message")
                append(" | ID: $id")
                append(" | Source: ${sourceName(source)}")
                append(" | Type: ${typeName(type)}")
                append(" | Severity: ${severityName(severity)}")
                append(" | Message: $messageText")
            }

            when (severity) {
                GL_DEBUG_SEVERITY_HIGH -> logger.error(description)
                GL_DEBUG_SEVERITY_MEDIUM -> logger.error(description)
                else -> logger.info(description)
            }
        }

        callback = debugCallback

        glDebugMessageCallback(debugCallback, 0L)

        glDebugMessageControl(
            GL_DONT_CARE,
            GL_DONT_CARE,
            GL_DEBUG_SEVERITY_NOTIFICATION,
            null as IntArray?,
            false
        )

        logger.info("OpenGL debug output enabled")
    }

    fun shutdown() {
        val activeCallback = callback ?: return

        glDebugMessageCallback(null, 0L)

        glDisable(GL_DEBUG_OUTPUT_SYNCHRONOUS)
        glDisable(GL_DEBUG_OUTPUT)

        activeCallback.free()
        callback = null
    }

    private fun sourceName(source: Int): String = when (source) {
        GL_DEBUG_SOURCE_API -> "API"
        GL_DEBUG_SOURCE_WINDOW_SYSTEM -> "WINDOW_SYSTEM"
        GL_DEBUG_SOURCE_SHADER_COMPILER -> "SHADER_COMPILER"
        GL_DEBUG_SOURCE_THIRD_PARTY -> "THIRD_PARTY"
        GL_DEBUG_SOURCE_APPLICATION -> "APPLICATION"
        GL_DEBUG_SOURCE_OTHER -> "OTHER"
        else -> "UNKNOWN"
    }
    private fun typeName(type: Int): String = when (type) {
        GL_DEBUG_TYPE_ERROR -> "ERROR"
        GL_DEBUG_TYPE_DEPRECATED_BEHAVIOR -> "DEPRECATED_BEHAVIOR"
        GL_DEBUG_TYPE_UNDEFINED_BEHAVIOR -> "UNDEFINED_BEHAVIOR"
        GL_DEBUG_TYPE_PORTABILITY -> "PORTABILITY"
        GL_DEBUG_TYPE_PERFORMANCE -> "PERFORMANCE"
        GL_DEBUG_TYPE_MARKER -> "MARKER"
        GL_DEBUG_TYPE_PUSH_GROUP -> "PUSH_GROUP"
        GL_DEBUG_TYPE_POP_GROUP -> "POP_GROUP"
        GL_DEBUG_TYPE_OTHER -> "OTHER"
        else -> "UNKNOWN"
    }
    private fun severityName(severity: Int): String = when (severity) {
        GL_DEBUG_SEVERITY_HIGH -> "HIGH"
        GL_DEBUG_SEVERITY_MEDIUM -> "MEDIUM"
        GL_DEBUG_SEVERITY_LOW -> "LOW"
        GL_DEBUG_SEVERITY_NOTIFICATION -> "NOTIFICATION"
        else -> "UNKNOWN"
    }
}
package com.danhkenyon.engine.rendering.opengl

import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL30.*

data class OpenGLInfo(
    val vendor: String,
    val renderer: String,
    val version: String,
    val shadingLanguageVersion: String,
    val majorVersion: Int,
    val minorVersion: Int,
    val maxTextureSize: Int,
    val maxCombinedTextureUnits: Int,
    val maxVertexAttributes: Int
) {
    companion object {
        fun query(): OpenGLInfo {
            val major = glGetInteger(GL_MAJOR_VERSION)
            val minor = glGetInteger(GL_MINOR_VERSION)

            return OpenGLInfo(
                vendor = glGetString(GL_VENDOR) ?: "Unknown",
                renderer = glGetString(GL_RENDERER) ?: "Unknown",
                version = glGetString(GL_VERSION) ?: "Unknown",
                shadingLanguageVersion = glGetString(GL_SHADING_LANGUAGE_VERSION) ?: "Unknown",
                majorVersion = major,
                minorVersion = minor,
                maxTextureSize = glGetInteger(GL_MAX_TEXTURE_SIZE),
                maxCombinedTextureUnits = glGetInteger(GL_MAX_COMBINED_TEXTURE_IMAGE_UNITS),
                maxVertexAttributes = glGetInteger(GL_MAX_VERTEX_ATTRIBS)
            )
        }
    }
}
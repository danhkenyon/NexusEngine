package com.danhkenyon.engine.rendering.opengl

import com.danhkenyon.engine.rendering.scene.TransparencyController
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL14

/** Conventional source-alpha blending with depth testing retained and depth writes disabled. */
class OpenGLTransparencyController : TransparencyController {
    private var active = false

    override fun beginTransparent() {
        check(!active) { "Transparent rendering is already active." }
        GL11.glEnable(GL11.GL_BLEND)
        GL14.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA)
        GL11.glDepthMask(false)
        active = true
    }

    override fun endTransparent() {
        if (!active) return
        GL11.glDepthMask(true)
        GL11.glDisable(GL11.GL_BLEND)
        active = false
    }
}

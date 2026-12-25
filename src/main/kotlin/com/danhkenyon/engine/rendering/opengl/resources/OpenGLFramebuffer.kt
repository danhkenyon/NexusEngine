package com.danhkenyon.engine.rendering.opengl.resources

import com.danhkenyon.engine.rendering.resources.Framebuffer
import com.danhkenyon.engine.rendering.resources.texture.*
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL30
import org.lwjgl.system.MemoryStack

/** OpenGL framebuffer with RGBA8 colour and a 24-bit depth renderbuffer. */
class OpenGLFramebuffer(width: Int, height: Int) : Framebuffer {
    private var framebufferId = 0
    private var depthBufferId = 0
    private var disposed = false
    private var bound = false
    private var previousFramebuffer = 0
    private var previousViewport = IntArray(4)

    override var width: Int = width
        private set
    override var height: Int = height
        private set
    override lateinit var colorTexture: OpenGLTexture
        private set

    override val isDisposed: Boolean get() = disposed

    init {
        validateSize(width, height)
        framebufferId = GL30.glGenFramebuffers()
        try {
            allocateAttachments()
        } catch (exception: Throwable) {
            dispose()
            throw exception
        }
    }

    private fun allocateAttachments() {
        colorTexture = OpenGLTexture(
            TextureData(width, height, BufferUtils.createByteBuffer(width * height * 4)),
            TextureConfig(
                minFilter = TextureFilter.LINEAR,
                magFilter = TextureFilter.LINEAR,
                wrapS = TextureWrap.CLAMP_TO_EDGE,
                wrapT = TextureWrap.CLAMP_TO_EDGE
            )
        )
        depthBufferId = GL30.glGenRenderbuffers()
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebufferId)
        GL30.glFramebufferTexture2D(
            GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0,
            GL11.GL_TEXTURE_2D, colorTexture.handle, 0
        )
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depthBufferId)
        GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH_COMPONENT24, width, height)
        GL30.glFramebufferRenderbuffer(
            GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT,
            GL30.GL_RENDERBUFFER, depthBufferId
        )
        GL11.glDrawBuffer(GL30.GL_COLOR_ATTACHMENT0)
        val status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER)
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0)
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, 0)
        check(status == GL30.GL_FRAMEBUFFER_COMPLETE) {
            "Framebuffer is incomplete (status 0x" + status.toString(16) + ")."
        }
    }

    override fun bind() {
        checkAlive()
        check(!bound) { "Framebuffer is already bound." }
        previousFramebuffer = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING)
        MemoryStack.stackPush().use { stack ->
            val viewport = stack.mallocInt(4)
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport)
            previousViewport = IntArray(4) { viewport.get(it) }
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebufferId)
        GL11.glViewport(0, 0, width, height)
        bound = true
    }

    override fun unbind() {
        checkAlive()
        if (!bound) return
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, previousFramebuffer)
        GL11.glViewport(previousViewport[0], previousViewport[1], previousViewport[2], previousViewport[3])
        bound = false
    }

    override fun resize(width: Int, height: Int) {
        checkAlive()
        validateSize(width, height)
        check(!bound) { "Cannot resize a framebuffer while it is bound." }
        if (this.width == width && this.height == height) return
        colorTexture.dispose()
        if (depthBufferId != 0) GL30.glDeleteRenderbuffers(depthBufferId)
        this.width = width
        this.height = height
        depthBufferId = 0
        allocateAttachments()
    }

    override fun dispose() {
        if (disposed) return
        if (bound) unbind()
        if (::colorTexture.isInitialized && !colorTexture.isDisposed) colorTexture.dispose()
        if (depthBufferId != 0) GL30.glDeleteRenderbuffers(depthBufferId)
        if (framebufferId != 0) GL30.glDeleteFramebuffers(framebufferId)
        depthBufferId = 0
        framebufferId = 0
        disposed = true
    }

    private fun checkAlive() = check(!disposed) { "Framebuffer has been disposed." }

    private fun validateSize(width: Int, height: Int) {
        require(width > 0 && height > 0) { "Framebuffer dimensions must be positive." }
        require(width.toLong() * height.toLong() * 4L <= Int.MAX_VALUE) { "Framebuffer dimensions are too large." }
    }
}

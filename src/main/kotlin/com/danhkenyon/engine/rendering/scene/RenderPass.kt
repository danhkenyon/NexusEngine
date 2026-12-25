package com.danhkenyon.engine.rendering.scene

import com.danhkenyon.engine.rendering.RenderCommandExecutor
import com.danhkenyon.engine.scene.Scene

/** Per-frame data passed to configurable render passes. */
data class RenderFrameContext(
    val scene: Scene,
    val viewportWidth: Int,
    val viewportHeight: Int,
    val executor: RenderCommandExecutor
)

interface RenderPass {
    val order: Int
    fun execute(context: RenderFrameContext)
}

/** Small composable pipeline; passes are ordered by order, preserving registration order for ties. */
class RenderPipeline {
    private val passes = mutableListOf<RenderPass>()
    val registeredPasses: List<RenderPass> get() = passes.toList()

    fun add(pass: RenderPass) {
        require(passes.none { it === pass }) { "Render pass is already registered." }
        passes.add(pass)
    }

    fun remove(pass: RenderPass): Boolean = passes.remove(pass)
    fun clear() = passes.clear()

    fun execute(context: RenderFrameContext) {
        passes.withIndex().sortedWith(compareBy<IndexedValue<RenderPass>> { it.value.order }
            .thenBy { it.index }).forEach { it.value.execute(context) }
    }
}

class SceneRenderPass(
    private val renderer: SceneRenderer,
    override val order: Int = 0
) : RenderPass {
    var lastStats: SceneRenderStats = SceneRenderStats(0, 0, 0, 0)
        private set

    override fun execute(context: RenderFrameContext) {
        lastStats = renderer.render(context.scene, context.viewportWidth, context.viewportHeight)
    }
}


/**
 * Executes another pass into an off-screen framebuffer. Later passes can sample
 * [framebuffer]'s colour texture for compositing or post-processing.
 */
class FramebufferRenderPass(
    private val framebuffer: com.danhkenyon.engine.rendering.resources.Framebuffer,
    private val delegate: RenderPass,
    override val order: Int = delegate.order
) : RenderPass {
    override fun execute(context: RenderFrameContext) {
        if (framebuffer.width != context.viewportWidth || framebuffer.height != context.viewportHeight) {
            framebuffer.resize(context.viewportWidth, context.viewportHeight)
        }
        framebuffer.bind()
        try {
            delegate.execute(context.copy(
                viewportWidth = framebuffer.width,
                viewportHeight = framebuffer.height
            ))
        } finally {
            framebuffer.unbind()
        }
    }
}

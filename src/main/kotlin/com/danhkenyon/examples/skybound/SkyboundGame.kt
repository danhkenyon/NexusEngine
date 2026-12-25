package com.danhkenyon.examples.skybound

import com.danhkenyon.engine.Engine
import com.danhkenyon.engine.EngineConfig
import com.danhkenyon.engine.RenderAPI
import com.danhkenyon.engine.core.EngineContext
import com.danhkenyon.engine.core.EngineModule
import com.danhkenyon.engine.input.Input
import com.danhkenyon.engine.input.Key
import com.danhkenyon.engine.rendering.factories.MeshFactory
import com.danhkenyon.engine.rendering.opengl.OpenGLRenderCommandExecutor
import com.danhkenyon.engine.rendering.resources.PrimitiveType
import com.danhkenyon.engine.rendering.resources.VertexAttribute
import com.danhkenyon.engine.rendering.resources.VertexLayout
import com.danhkenyon.engine.rendering.resources.mesh.Mesh
import com.danhkenyon.engine.rendering.resources.mesh.MeshData
import com.danhkenyon.engine.rendering.resources.texture.Material
import com.danhkenyon.engine.rendering.scene.*
import com.danhkenyon.engine.scene.*
import com.danhkenyon.engine.assets.AssetIO
import com.danhkenyon.engine.assets.AssetPath
import com.danhkenyon.engine.assets.AssetSource
import com.danhkenyon.engine.assets.ShaderAssetLoader
import com.danhkenyon.engine.window.WindowConfig
import kotlin.math.abs
import kotlin.math.sqrt

fun main() {
    val scenes = SceneManager()
    val world = Scene("Skybound")
    scenes.addScene(world, makeActive = true)
    val engine = Engine(EngineConfig(
        renderAPI = RenderAPI.OPENGL,
        window = WindowConfig(title = "Nexus Engine | Skybound 3D", width = 1366, height = 768, vsync = true),
        maxFPS = 144
    ))
    engine.registerModule(scenes)
    engine.registerModule(SkyboundModule(world))
    engine.run()
}

/** Perspective 3D arena game used as an end-to-end engine integration sample. */
private class SkyboundModule(private val scene: Scene) : EngineModule {
    private val executor = OpenGLRenderCommandExecutor()
    private val pipeline = RenderPipeline()
    private lateinit var player: Entity
    private lateinit var mesh: Mesh
    private lateinit var shader: com.danhkenyon.engine.rendering.resources.ShaderProgram
    private val gems = mutableListOf<Entity>()
    private val blockers = listOf(
        Vector3(-4f, 0.8f, -3f), Vector3(0f, 0.8f, -4.5f), Vector3(4f, 0.8f, -3f),
        Vector3(-2.5f, 0.8f, 1f), Vector3(2.5f, 0.8f, 1f),
        Vector3(-4f, 0.8f, 5f), Vector3(4f, 0.8f, 5f)
    )
    private var score = 0
    private var won = false

    override fun onInitialize(context: EngineContext) {
        require(context.config.renderAPI == RenderAPI.OPENGL) {
            "Skybound currently uses the OpenGL resource and command executor."
        }
        val vertex = AssetIO.readText(AssetPath("assets/shaders/collectathon.vert", AssetSource.CLASSPATH))
        val fragment = AssetIO.readText(AssetPath("assets/shaders/collectathon.frag", AssetSource.CLASSPATH))
        shader = ShaderAssetLoader.createFromSource(context.config.renderAPI, vertex, fragment)
        mesh = MeshFactory.create(context.config.renderAPI, cubeData())

        val camera = scene.createEntity("Chase Camera")
        camera.transform.position = Vector3(0f, 7.5f, 13f)
        camera.transform.rotation = Vector3(-25f, 0f, 0f)
        camera.addComponent(Camera(
            projection = CameraProjection.PERSPECTIVE,
            fieldOfViewDegrees = 55f,
            nearPlane = 0.1f,
            farPlane = 120f
        ))

        box("Arena floor", Vector3(0f, -0.45f, 0f), Vector3(6.5f, 0.45f, 11f), 0.10f, 0.16f, 0.23f)
        box("North barrier", Vector3(0f, 0.4f, -10.7f), Vector3(6.5f, 0.85f, 0.3f), 0.22f, 0.32f, 0.44f)
        box("South barrier", Vector3(0f, 0.4f, 10.7f), Vector3(6.5f, 0.85f, 0.3f), 0.22f, 0.32f, 0.44f)
        box("West barrier", Vector3(-6.3f, 0.4f, 0f), Vector3(0.3f, 0.85f, 11f), 0.22f, 0.32f, 0.44f)
        box("East barrier", Vector3(6.3f, 0.4f, 0f), Vector3(0.3f, 0.85f, 11f), 0.22f, 0.32f, 0.44f)

        blockers.forEachIndexed { i, p ->
            box("Hazard ${i + 1}", p, Vector3(0.8f, 0.8f, 0.8f), 0.82f, 0.18f, 0.20f)
        }

        player = scene.createEntity("Pilot").apply {
            transform.position = Vector3(0f, 0.65f, 8f)
            transform.scale = Vector3(0.55f, 0.8f, 0.55f)
            addComponent(MeshRenderer(mesh, material(0.12f, 0.68f, 0.98f)))
            addComponent(PilotMovement(context.input, blockers))
        }

        val gemPositions = listOf(
            Vector3(-4.5f, 0.85f, -8f), Vector3(0f, 0.85f, -8f), Vector3(4.5f, 0.85f, -8f),
            Vector3(-4.5f, 0.85f, -1f), Vector3(4.5f, 0.85f, -1f),
            Vector3(-4.5f, 0.85f, 4f), Vector3(0f, 0.85f, 4f), Vector3(4.5f, 0.85f, 4f)
        )
        gemPositions.forEachIndexed { i, position ->
            gems += scene.createEntity("Energy core ${i + 1}").apply {
                transform.position = position
                transform.scale = Vector3(0.32f, 0.48f, 0.32f)
                addComponent(MeshRenderer(mesh, material(0.18f, 1f, 0.64f)))
                addComponent(GemAnimation())
            }
        }

        pipeline.add(SceneRenderPass(SceneRenderer(executor)))
        context.window.setTitle("Skybound 3D | 0/${gems.size} energy cores | WASD move, Shift boost")
        context.logger.info("Skybound 3D ready.")
    }

    private fun material(r: Float, g: Float, b: Float) = Material(shader).apply {
        tintRed = r; tintGreen = g; tintBlue = b
    }

    private fun box(name: String, position: Vector3, scale: Vector3, r: Float, g: Float, b: Float) {
        scene.createEntity(name).apply {
            transform.position = position
            transform.scale = scale
            addComponent(MeshRenderer(mesh, material(r, g, b)))
        }
    }

    override fun onUpdate(context: EngineContext, deltaTime: Double) {
        if (context.input.isKeyPressed(Key.ESCAPE)) context.stopEngine()
        if (context.input.isKeyPressed(Key.R)) restart()
        gems.filter { it.active }.forEach { gem ->
            val dx = player.worldPosition.x - gem.worldPosition.x
            val dy = player.worldPosition.y - gem.worldPosition.y
            val dz = player.worldPosition.z - gem.worldPosition.z
            if (dx * dx + dy * dy + dz * dz < 1.15f * 1.15f) {
                gem.active = false
                score++
                won = score == gems.size
                val status = if (won) "ALL CORES FOUND! Press R to replay" else "WASD move | Shift boost"
                context.window.setTitle("Skybound 3D | $score/${gems.size} energy cores | $status")
            }
        }
    }

    private fun restart() {
        score = 0
        won = false
        gems.forEach { it.active = true }
        player.transform.position = Vector3(0f, 0.65f, 8f)
    }

    override fun onRender(context: EngineContext) {
        pipeline.execute(RenderFrameContext(
            scene, context.window.framebufferWidth.coerceAtLeast(1),
            context.window.framebufferHeight.coerceAtLeast(1), executor
        ))
    }

    override fun onShutdown(context: EngineContext) {
        mesh.dispose()
        shader.dispose()
    }
}

private class PilotMovement(private val input: Input, private val blockers: List<Vector3>) : Component() {
    override fun onFixedUpdate(fixedDeltaTime: Double) {
        val owner = entity ?: return
        var x = 0f
        var z = 0f
        if (input.isKeyDown(Key.A) || input.isKeyDown(Key.LEFT)) x -= 1f
        if (input.isKeyDown(Key.D) || input.isKeyDown(Key.RIGHT)) x += 1f
        if (input.isKeyDown(Key.W) || input.isKeyDown(Key.UP)) z -= 1f
        if (input.isKeyDown(Key.S) || input.isKeyDown(Key.DOWN)) z += 1f
        if (x == 0f && z == 0f) return
        val magnitude = sqrt(x * x + z * z)
        val boost = if (input.isKeyDown(Key.LEFT_SHIFT) || input.isKeyDown(Key.RIGHT_SHIFT)) 1.7f else 1f
        val step = 6f * boost * fixedDeltaTime.toFloat() / magnitude
        val p = owner.transform.position
        val nextX = (p.x + x * step).coerceIn(-5.6f, 5.6f)
        val nextZ = (p.z + z * step).coerceIn(-9.8f, 9.8f)
        val collision = blockers.any { abs(nextX - it.x) < 1.05f && abs(nextZ - it.z) < 1.05f }
        if (!collision) owner.transform.position = Vector3(nextX, p.y, nextZ)
    }
}

private class GemAnimation : Component() {
    private var time = 0f
    override fun onUpdate(deltaTime: Double) {
        val owner = entity ?: return
        time += deltaTime.toFloat()
        owner.transform.rotation = Vector3(time * 30f, time * 100f, time * 12f)
        owner.transform.position = owner.transform.position.copy(y = 0.85f + kotlin.math.sin(time * 2.7f) * 0.16f)
    }
}

private fun cubeData(): MeshData {
    val points = floatArrayOf(
        -1f,-1f, 1f,  1f,-1f, 1f,  1f, 1f, 1f, -1f, 1f, 1f,
         1f,-1f,-1f, -1f,-1f,-1f, -1f, 1f,-1f,  1f, 1f,-1f,
        -1f, 1f, 1f,  1f, 1f, 1f,  1f, 1f,-1f, -1f, 1f,-1f,
        -1f,-1f,-1f,  1f,-1f,-1f,  1f,-1f, 1f, -1f,-1f, 1f,
         1f,-1f, 1f,  1f,-1f,-1f,  1f, 1f,-1f,  1f, 1f, 1f,
        -1f,-1f,-1f, -1f,-1f, 1f, -1f, 1f, 1f, -1f, 1f,-1f
    )
    val vertices = ArrayList<Float>(36 * 6)
    val faces = listOf(
        Triple(0,1,2), Triple(0,2,3), Triple(4,5,6), Triple(4,6,7),
        Triple(8,9,10), Triple(8,10,11), Triple(12,13,14), Triple(12,14,15),
        Triple(16,17,18), Triple(16,18,19), Triple(20,21,22), Triple(20,22,23)
    )
    faces.forEachIndexed { faceIndex, face ->
        val color = if (faceIndex < 2) floatArrayOf(1f,1f,1f) else floatArrayOf(0.82f,0.9f,1f)
        listOf(face.first, face.second, face.third).forEach { index ->
            val offset = index * 3
            vertices.addAll(listOf(points[offset], points[offset + 1], points[offset + 2], color[0], color[1], color[2]))
        }
    }
    return MeshData(vertices.toFloatArray(), VertexLayout(listOf(VertexAttribute(0, 3), VertexAttribute(1, 3))), primitiveType = PrimitiveType.TRIANGLES)
}

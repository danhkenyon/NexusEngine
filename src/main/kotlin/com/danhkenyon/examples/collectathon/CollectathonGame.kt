package com.danhkenyon.examples.collectathon

import com.danhkenyon.engine.Engine
import com.danhkenyon.engine.EngineConfig
import com.danhkenyon.engine.core.EngineContext
import com.danhkenyon.engine.core.EngineModule
import com.danhkenyon.engine.input.Input
import com.danhkenyon.engine.input.Key
import com.danhkenyon.engine.rendering.factories.MeshFactory
import com.danhkenyon.engine.rendering.opengl.OpenGLRenderCommandExecutor
import com.danhkenyon.engine.rendering.opengl.OpenGLTransparencyController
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
import kotlin.math.sqrt

fun main() {
    val scenes = SceneManager()
    val scene = Scene("Collectathon")
    scenes.addScene(scene, makeActive = true)
    val engine = Engine(EngineConfig(
        window = WindowConfig(title = "Nexus Engine | Collectathon", width = 1280, height = 800, vsync = true),
        maxFPS = 144
    ))
    engine.registerModule(scenes)
    engine.registerModule(CollectathonModule(scene))
    engine.run()
}

/**
 * Playable top-down arena sample demonstrating scene entities, components, input,
 * camera projection, GPU resources, materials, transparent sorting and render passes.
 */
private class CollectathonModule(private val scene: Scene) : EngineModule {
    private val executor = OpenGLRenderCommandExecutor()
    private val transparency = OpenGLTransparencyController()
    private val pipeline = RenderPipeline()
    private lateinit var scenePass: SceneRenderPass
    private var shader: com.danhkenyon.engine.rendering.resources.ShaderProgram? = null
    private var sharedMesh: Mesh? = null
    private var player: Entity? = null
    private var playerMaterial: Material? = null
    private var pickupMaterial: Material? = null
    private val pickups = mutableListOf<Entity>()
    private val obstacles = listOf(
        Vector3(-3f, 0.55f, -2f), Vector3(2.5f, 0.55f, -3f),
        Vector3(3.5f, 0.55f, 2.5f), Vector3(-2.5f, 0.55f, 3f)
    )
    private var score = 0
    private var won = false

    override fun onInitialize(context: EngineContext) {
        require(context.config.renderAPI.name == "OPENGL") {
            "The Collectathon sample currently requires the OpenGL backend."
        }
        val vertex = AssetIO.readText(AssetPath("assets/shaders/collectathon.vert", AssetSource.CLASSPATH))
        val fragment = AssetIO.readText(AssetPath("assets/shaders/collectathon.frag", AssetSource.CLASSPATH))
        val activeShader = ShaderAssetLoader.createFromSource(context.config.renderAPI, vertex, fragment)
        shader = activeShader
        val mesh = MeshFactory.create(context.config.renderAPI, createCubeMesh())
        sharedMesh = mesh

        playerMaterial = Material(activeShader).apply {
            tintRed = 0.18f; tintGreen = 0.62f; tintBlue = 0.98f
        }
        pickupMaterial = Material(activeShader).apply {
            tintRed = 1f; tintGreen = 0.78f; tintBlue = 0.12f; tintAlpha = 0.86f
        }

        val camera = scene.createEntity("Main Camera")
        camera.transform.position = Vector3(0f, 17f, 0f)
        camera.transform.rotation = Vector3(-90f, 0f, 0f)
        camera.addComponent(Camera(
            projection = CameraProjection.ORTHOGRAPHIC,
            orthographicHeight = 19f,
            nearPlane = 0.1f,
            farPlane = 100f
        ))

        createBox("Arena", Vector3(0f, -0.35f, 0f), Vector3(9f, 0.35f, 9f), 0.12f, 0.30f, 0.22f)
        createBox("North Wall", Vector3(0f, 0.35f, -8.7f), Vector3(9f, 0.7f, 0.3f), 0.28f, 0.36f, 0.33f)
        createBox("South Wall", Vector3(0f, 0.35f, 8.7f), Vector3(9f, 0.7f, 0.3f), 0.28f, 0.36f, 0.33f)
        createBox("West Wall", Vector3(-8.7f, 0.35f, 0f), Vector3(0.3f, 0.7f, 9f), 0.28f, 0.36f, 0.33f)
        createBox("East Wall", Vector3(8.7f, 0.35f, 0f), Vector3(0.3f, 0.7f, 9f), 0.28f, 0.36f, 0.33f)
        obstacles.forEachIndexed { index, position ->
            createBox("Obstacle " + index, position, Vector3(0.85f, 0.85f, 0.85f), 0.55f, 0.22f, 0.20f)
        }

        player = scene.createEntity("Player").apply {
            transform.position = Vector3(0f, 0.65f, 0f)
            transform.scale = Vector3(0.65f, 0.65f, 0.65f)
            addComponent(MeshRenderer(mesh, checkNotNull(playerMaterial)))
            addComponent(PlayerMovement(context.input, obstacles))
        }

        val positions = listOf(
            Vector3(-6f, 0.65f, -6f), Vector3(-3f, 0.65f, -5f),
            Vector3(1f, 0.65f, -6f), Vector3(6f, 0.65f, -5f),
            Vector3(-6f, 0.65f, 1f), Vector3(5.5f, 0.65f, 1f),
            Vector3(-5f, 0.65f, 6f), Vector3(2f, 0.65f, 6f)
        )
        positions.forEachIndexed { index, position ->
            val pickup = scene.createEntity("Pickup " + (index + 1)).apply {
                transform.position = position
                transform.scale = Vector3(0.42f, 0.42f, 0.42f)
                addComponent(MeshRenderer(mesh, checkNotNull(pickupMaterial), RenderLayer.TRANSPARENT, 10))
                addComponent(PickupAnimation())
            }
            pickups += pickup
        }

        scenePass = SceneRenderPass(SceneRenderer(executor, transparency))
        pipeline.add(scenePass)
        context.window.setTitle("Nexus Collectathon | 0/" + pickups.size + " gems | WASD move, Shift sprint")
        context.logger.info("Collectathon ready: collect all gems and avoid the red blocks.")
    }

    private fun createBox(name: String, position: Vector3, scale: Vector3, r: Float, g: Float, b: Float) {
        val entity = scene.createEntity(name)
        entity.transform.position = position
        entity.transform.scale = scale
        val material = Material(checkNotNull(shader)).apply {
            tintRed = r; tintGreen = g; tintBlue = b
        }
        entity.addComponent(MeshRenderer(checkNotNull(sharedMesh), material))
    }

    override fun onUpdate(context: EngineContext, deltaTime: Double) {
        if (context.input.isKeyPressed(Key.ESCAPE)) context.stopEngine()
        if (context.input.isKeyPressed(Key.R)) resetGame()
        val playerEntity = player ?: return
        pickups.filter { it.active }.forEach { pickup ->
            val dx = playerEntity.worldPosition.x - pickup.worldPosition.x
            val dz = playerEntity.worldPosition.z - pickup.worldPosition.z
            if (dx * dx + dz * dz < 0.72f * 0.72f) {
                pickup.active = false
                score++
                val status = if (score == pickups.size) "YOU WIN! Press R to replay" else "WASD move, Shift sprint"
                context.window.setTitle("Nexus Collectathon | " + score + "/" + pickups.size + " gems | " + status)
                if (score == pickups.size) won = true
            }
        }
        if (won && context.input.isKeyPressed(Key.R)) resetGame()
    }

    private fun resetGame() {
        score = 0
        won = false
        pickups.forEach { it.active = true }
        player?.transform?.position = Vector3(0f, 0.65f, 0f)
    }

    override fun onRender(context: EngineContext) {
        pipeline.execute(RenderFrameContext(
            scene,
            context.window.framebufferWidth.coerceAtLeast(1),
            context.window.framebufferHeight.coerceAtLeast(1),
            executor
        ))
    }

    override fun onShutdown(context: EngineContext) {
        transparency.endTransparent()
        sharedMesh?.dispose()
        sharedMesh = null
        shader?.dispose()
        shader = null
    }
}

private class PlayerMovement(
    private val input: Input,
    private val obstacles: List<Vector3>
) : Component() {
    override fun onFixedUpdate(fixedDeltaTime: Double) {
        val owner = entity ?: return
        var x = 0f
        var z = 0f
        if (input.isKeyDown(Key.A) || input.isKeyDown(Key.LEFT)) x -= 1f
        if (input.isKeyDown(Key.D) || input.isKeyDown(Key.RIGHT)) x += 1f
        if (input.isKeyDown(Key.W) || input.isKeyDown(Key.UP)) z -= 1f
        if (input.isKeyDown(Key.S) || input.isKeyDown(Key.DOWN)) z += 1f
        if (x == 0f && z == 0f) return
        val length = sqrt(x * x + z * z)
        val sprint = if (input.isKeyDown(Key.LEFT_SHIFT) || input.isKeyDown(Key.RIGHT_SHIFT)) 1.65f else 1f
        val distance = (5.2f * sprint * fixedDeltaTime.toFloat()) / length
        val current = owner.transform.position
        val nextX = (current.x + x * distance).coerceIn(-7.7f, 7.7f)
        val nextZ = (current.z + z * distance).coerceIn(-7.7f, 7.7f)
        val blocked = obstacles.any { obstacle ->
            kotlin.math.abs(nextX - obstacle.x) < 1.15f && kotlin.math.abs(nextZ - obstacle.z) < 1.15f
        }
        if (!blocked) owner.transform.position = Vector3(nextX, current.y, nextZ)
    }
}

private class PickupAnimation : Component() {
    private var age = 0f
    override fun onUpdate(deltaTime: Double) {
        val owner = entity ?: return
        age += deltaTime.toFloat()
        owner.transform.rotation = Vector3(0f, age * 100f, 0f)
        owner.transform.position = owner.transform.position.copy(y = 0.65f + kotlin.math.sin(age * 3f) * 0.12f)
    }
}

private fun createCubeMesh(): MeshData {
    val faces = listOf(
        Face(Vector3(-1f,-1f,1f), Vector3(1f,-1f,1f), Vector3(1f,1f,1f), Vector3(-1f,1f,1f), 0.95f,0.95f,0.95f),
        Face(Vector3(1f,-1f,-1f), Vector3(-1f,-1f,-1f), Vector3(-1f,1f,-1f), Vector3(1f,1f,-1f), 0.72f,0.78f,0.88f),
        Face(Vector3(-1f,1f,1f), Vector3(1f,1f,1f), Vector3(1f,1f,-1f), Vector3(-1f,1f,-1f), 1f,1f,1f),
        Face(Vector3(-1f,-1f,-1f), Vector3(1f,-1f,-1f), Vector3(1f,-1f,1f), Vector3(-1f,-1f,1f), 0.62f,0.68f,0.72f),
        Face(Vector3(1f,-1f,1f), Vector3(1f,-1f,-1f), Vector3(1f,1f,-1f), Vector3(1f,1f,1f), 0.84f,0.88f,0.94f),
        Face(Vector3(-1f,-1f,-1f), Vector3(-1f,-1f,1f), Vector3(-1f,1f,1f), Vector3(-1f,1f,-1f), 0.76f,0.82f,0.90f)
    )
    val values = ArrayList<Float>(36 * 6)
    faces.forEach { face ->
        val corners = listOf(face.a, face.b, face.c, face.d)
        listOf(0,1,2,0,2,3).forEach { index ->
            val p = corners[index]
            values.addAll(listOf(p.x,p.y,p.z,face.red,face.green,face.blue))
        }
    }
    return MeshData(
        values.toFloatArray(),
        VertexLayout(listOf(VertexAttribute(0,3), VertexAttribute(1,3))),
        primitiveType = PrimitiveType.TRIANGLES
    )
}

private data class Face(
    val a: Vector3, val b: Vector3, val c: Vector3, val d: Vector3,
    val red: Float, val green: Float, val blue: Float
)

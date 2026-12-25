# NexusEngine

NexusEngine is a Kotlin/JVM game-engine foundation built on LWJGL. Its goal is to provide a flexible engine for both 2D and 3D applications, with a straightforward high-level API and lower-level access when an application needs more control.

The project is under active development. OpenGL is the feature-complete backend for the current engine APIs. Vulkan has a working presentation backend and is being extended towards 3D rendering; it does not yet have graphics-pipeline or mesh-resource parity with OpenGL.

## Requirements

- JDK 21
- Gradle (the checked-in Gradle wrapper is recommended)
- A desktop environment capable of creating a GLFW window for running the sample application

## Build and test

On Windows:

```powershell
.\gradlew.bat build
.\gradlew.bat test
```

On Linux or macOS:

```bash
./gradlew build
./gradlew test
```

LWJGL native libraries are selected from the host operating system and architecture by the Gradle build. The default runtime includes the LWJGL core, GLFW, OpenGL, STB and Vulkan bindings. Vulkan also requires a system Vulkan loader and compatible graphics driver.

## Run the sample

```bash
./gradlew run
```

The sample entry point opens a basic NexusEngine window. It is intentionally kept small; application-specific behaviour should live in engine modules rather than in the entry point.

## Current architecture

- **Engine** owns startup, the main loop and shutdown.
- **EngineConfig** and **WindowConfig** provide immutable configuration.
- **EngineModule** provides lifecycle, fixed-update, update and render hooks.
- **EventBus** supports synchronous and queued event delivery with listener priorities.
- **Input** exposes keyboard, mouse and controller-facing input abstractions.
- **AssetManager** provides cached, reference-counted GPU asset handles; asynchronous loading is available in the assets package.
- **Renderer** abstracts the rendering backend. OpenGL supports the current scene and resource pipeline; Vulkan supports swapchain presentation, clear/depth attachments and frame synchronization.
- **Rendering resources** include meshes, buffers, textures, materials and shader programs.

## Adding application behaviour

Register an `EngineModule` before calling `run()`:

```kotlin
import com.danhkenyon.engine.Engine
import com.danhkenyon.engine.core.EngineContext
import com.danhkenyon.engine.core.EngineModule

class GameModule : EngineModule {
    override fun onUpdate(context: EngineContext, deltaTime: Double) {
        // Update application state.
    }

    override fun onRender(context: EngineContext) {
        // Submit rendering work through the rendering APIs.
    }
}

fun main() {
    val engine = Engine()
    engine.registerModule(GameModule())
    engine.run()
}
```

Modules are initialised in registration order and shut down in reverse order. Keep GPU resource creation and destruction on the render/context thread unless an API explicitly documents otherwise.

## Platform and dependency notes

The build selects LWJGL native classifiers for Windows, Linux, macOS Intel and macOS Apple Silicon. The native selection is based on the machine running Gradle; cross-platform packaging should configure target-specific runtime artifacts in a future distribution task.

Optional capabilities such as model importing, audio, physics and UI should remain opt-in dependencies so applications do not pay for systems they do not use.

## Development direction

The planned architecture is general-purpose 2D/3D, with layered APIs:

1. A high-level scene, entity/component and rendering workflow for common use cases.
2. Lower-level resource, renderer and render-pass APIs for custom applications.
3. Optional modules and backend implementations so applications can choose the systems they need.

See the repository issues and pull requests for current implementation status.


## Scenes, entities and components

The optional scene system provides a lightweight object/component workflow without forcing applications to use it. Register a `SceneManager` as an engine module, prepare scenes before startup, and attach behaviours to entities:

```kotlin
import com.danhkenyon.engine.Engine
import com.danhkenyon.engine.core.EngineContext
import com.danhkenyon.engine.core.EngineModule
import com.danhkenyon.engine.scene.Component
import com.danhkenyon.engine.scene.Scene
import com.danhkenyon.engine.scene.SceneManager
import com.danhkenyon.engine.scene.Vector3

class PlayerController : Component() {
    override fun onUpdate(deltaTime: Double) {
        // Read input and update entity?.transform here.
    }
}

fun main() {
    val scenes = SceneManager()
    val gameplay = Scene("Gameplay")
    val player = gameplay.createEntity("Player")
    player.transform.position = Vector3(0f, 1f, 0f)
    player.addComponent(PlayerController())
    scenes.addScene(gameplay, makeActive = true)

    val engine = Engine()
    engine.registerModule(scenes)
    engine.run()
}
```

Components receive attach/detach, fixed-update, update and render callbacks. The scene manager activates the selected scene when the engine module initialises, so component attachment happens after the engine has created its window and renderer. Entities support parent/child organisation, local transforms, activation, component lookup and recursive destruction.

Transforms expose local position, Euler rotation (degrees) and scale. `Entity.worldMatrix` composes the full parent chain using `T * Rz * Ry * Rx * S`; `worldPosition` returns the resulting world-space origin. `Matrix4` is immutable, column-major and compatible with `ShaderProgram.setMatrix4`. It includes transform composition, inversion, point transformation, perspective projection and orthographic projection.

The `Camera` component provides perspective or orthographic projection matrices, an inverse-world-transform view matrix, and a combined view-projection matrix. `Scene.cameras` lists scene cameras and `Scene.primaryCamera` selects the first enabled primary camera once the scene is active. The camera API supplies matrices only: render passes remain responsible for binding them to shaders, keeping the scene model independent of a particular renderer. Scene serialization and automatic render-pass integration remain future work.


## Scene rendering and 2D sprites

The scene renderer is an optional high-level layer over the low-level mesh, material, shader and draw-command APIs.

- Attach a `MeshRenderer` component to an entity to submit a mesh/material pair.
- `SceneRenderer` selects the active primary camera, composes model/view/projection matrices, and traverses active entities.
- `RenderQueue` provides stable render ordering. Opaque items sort by render order; transparent items sort back-to-front within each order.
- `TransparencyController` lets a backend configure blending and depth-write behaviour. OpenGL's implementation uses conventional source-alpha blending.
- `RenderPipeline` executes custom `RenderPass` implementations in deterministic order. `SceneRenderPass` connects the built-in scene renderer.
- `SpriteMeshFactory` creates a textured XY quad, and `SpriteRenderer` provides a convenient component for 2D sprites using an orthographic camera.

Off-screen rendering is available through the `Framebuffer` abstraction and `FramebufferFactory`; `OpenGLFramebuffer` provides an RGBA8 colour texture and depth attachment, supports resize, and restores the previous framebuffer and viewport when unbound. `FramebufferRenderPass` wraps another pass so its output can be sampled by later compositing/post-processing passes.

These APIs are deliberately composable: applications can use `SceneRenderer`, add their own passes, render into a framebuffer, or bypass the scene layer and submit `DrawCommand` objects directly. The current scene renderer is a straightforward submission path, not yet a batching/instancing implementation.

## Playable Collectathon showcase

Run the 3D sample on a desktop with an OpenGL-capable graphics driver:

```bash
./gradlew runCollectathon
```

On Windows use `gradlew.bat runCollectathon`.

Collect all eight gold gems in the arena while avoiding the red obstacles.

- **WASD / arrow keys:** move
- **Left or right Shift:** sprint
- **R:** restart
- **Escape:** quit

The sample demonstrates a custom engine module, scene lifecycle, reusable cube mesh, per-object materials, a top-down orthographic camera, fixed-step player movement, component-driven pickup animation, collision checks, transparent sorting and a configurable render pipeline. The score and win state are shown in the window title.


## Optional 2D physics

The `physics2d` package contains a small opt-in fixed-step system:

- `RigidBody2D` supports static, dynamic and kinematic bodies, gravity scaling, force/impulse application, damping and restitution.
- `Collider2D` uses transformed rectangular bounds and supports trigger callbacks.
- `Physics2DModule` integrates bodies and resolves AABB contacts during the engine fixed-update phase.

Register it after the `SceneManager` module:

```kotlin
val scenes = SceneManager()
val world = Scene("World")
scenes.addScene(world, makeActive = true)

val physics = Physics2DModule(scenes)
val engine = Engine()
engine.registerModule(scenes)
engine.registerModule(physics)
```

Dynamic 2D bodies are root entities so their velocity and positional correction have unambiguous world-space semantics. This is a deliberately small 2D solver; it is not a 3D physics engine or a replacement for a dedicated physics backend.


## Vulkan backend foundation

Select Vulkan with `EngineConfig(renderAPI = RenderAPI.VULKAN)`. The GLFW window requests a no-client-API surface and the Vulkan renderer creates an instance, selects a graphics/presentation-capable physical device, creates a logical device and swapchain, and owns color/depth images, image views, a clear render pass, framebuffers, command buffers, semaphores and fences. Device extension enumeration uses bounded, scoped native allocations. Swapchain creation checks surface capabilities and supported composite-alpha modes; resize handling defers recreation while a window is minimized and retries once GLFW reports a drawable framebuffer.

This remains an early Vulkan milestone, not feature parity with OpenGL: the current Vulkan render pass clears and presents the swapchain and owns a depth attachment for each swapchain image, but does not yet create graphics pipelines or Vulkan mesh, shader, texture, or framebuffer resources. The existing `MeshFactory`, `ShaderAssetLoader`, and `FramebufferFactory` therefore remain OpenGL-only. Vulkan initialization requires a working Vulkan loader, driver and GLFW-compatible surface support.

Run the Vulkan presentation smoke test on a machine with a Vulkan loader/driver:

```bash
./gradlew runVulkanSmoke
```

The window should clear to a dark blue colour and continue presenting until closed. This is the practical runtime check for the current swapchain backend; the game samples still use OpenGL until Vulkan graphics pipelines and resource factories are implemented.


## Perspective 3D game showcase

Run the additional perspective-camera game:

```bash
./gradlew runSkybound
```

On Windows use `gradlew.bat runSkybound`. Skybound is a small 3D arena collection game with a perspective chase camera, player movement, boost, obstacles, animated energy cores, score/win state and restart. Controls: WASD or arrow keys to move, Shift to boost, R to restart, Escape to quit. It exercises the current scene, transform, camera, mesh, material, input, component-update and render-pipeline APIs through the OpenGL backend.

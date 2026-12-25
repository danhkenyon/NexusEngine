# NexusEngine

NexusEngine is a Kotlin/JVM game-engine foundation built on LWJGL. Its goal is to provide a flexible engine for both 2D and 3D applications, with a straightforward high-level API and lower-level access when an application needs more control.

The project is under active development. OpenGL is the currently implemented rendering backend; Vulkan is an architectural target and is **not yet implemented**.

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

LWJGL native libraries are selected from the host operating system and architecture by the Gradle build. The default runtime includes the LWJGL core, GLFW, OpenGL and STB bindings. Add other LWJGL modules as explicit dependencies when corresponding engine features are introduced.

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
- **Renderer** abstracts the rendering backend. OpenGL is implemented; Vulkan remains a placeholder.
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

Optional capabilities such as model importing, audio, Vulkan, physics and UI should remain opt-in dependencies so applications do not pay for systems they do not use.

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

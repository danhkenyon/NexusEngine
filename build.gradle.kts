import org.gradle.api.GradleException

plugins {
    kotlin("jvm") version "2.2.20"
    application
}

group = "com.danhkenyon"
version = "0.1"

repositories {
    mavenCentral()
}

application {
    mainClass.set("com.danhkenyon.MainKt")
}

val lwjglVersion = "3.4.3"
val lwjglNatives = run {
    val os = System.getProperty("os.name").lowercase()
    val arch = System.getProperty("os.arch").lowercase()

    when {
        os.contains("win") && (arch == "aarch64" || arch == "arm64") -> "natives-windows-arm64"
        os.contains("win") -> "natives-windows"
        os.contains("linux") && (arch == "aarch64" || arch == "arm64") -> "natives-linux-arm64"
        os.contains("linux") -> "natives-linux"
        os.contains("mac") && (arch == "aarch64" || arch == "arm64") -> "natives-macos-arm64"
        os.contains("mac") -> "natives-macos"
        else -> throw GradleException("Unsupported operating system for LWJGL: ${System.getProperty("os.name")}")
    }
}

dependencies {
    implementation(platform("org.lwjgl:lwjgl-bom:$lwjglVersion"))

    // Desktop runtime and native GLFW/OpenGL bindings. Vulkan calls use LWJGL's Vulkan binding.
    implementation("org.lwjgl:lwjgl")
    implementation("org.lwjgl:lwjgl-glfw")
    implementation("org.lwjgl:lwjgl-opengl")
    implementation("org.lwjgl:lwjgl-stb")
    implementation("org.lwjgl:lwjgl-vulkan")

    runtimeOnly("org.lwjgl:lwjgl::$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-glfw::$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-opengl::$lwjglNatives")
    runtimeOnly("org.lwjgl:lwjgl-stb::$lwjglNatives")

    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.13.4")
}

tasks.test {
    useJUnitPlatform()
}

// Separate runnable showcase so the default application entry point stays minimal.
tasks.register<JavaExec>("runCollectathon") {
    group = "application"
    description = "Runs the playable NexusEngine Collectathon showcase."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.danhkenyon.examples.collectathon.CollectathonGameKt")
    workingDir = rootDir
}

tasks.register<JavaExec>("runSkybound") {
    group = "application"
    description = "Runs the perspective 3D Skybound game showcase."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.danhkenyon.examples.skybound.SkyboundGameKt")
    workingDir = rootDir
}

tasks.register<JavaExec>("runVulkanSmoke") {
    group = "application"
    description = "Runs a clear-and-present smoke test using the Vulkan backend."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.danhkenyon.examples.vulkan.VulkanSmokeTestKt")
    workingDir = rootDir
}

kotlin {
    jvmToolchain(21)
}

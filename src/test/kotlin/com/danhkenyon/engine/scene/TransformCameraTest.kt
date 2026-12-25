package com.danhkenyon.engine.scene

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

class TransformCameraTest {
    @Test
    fun `world transform composes parent translation rotation and scale`() {
        val scene = Scene()
        val parent = scene.createEntity("parent")
        val child = scene.createEntity("child")
        parent.transform.position = Vector3(10f, 0f, 0f)
        parent.transform.rotation = Vector3(0f, 0f, 90f)
        parent.transform.scale = Vector3(2f, 2f, 2f)
        child.transform.position = Vector3(1f, 0f, 0f)
        child.setParent(parent)

        val world = child.worldPosition
        assertEquals(10f, world.x, 0.0001f)
        assertEquals(2f, world.y, 0.0001f)
        assertEquals(0f, world.z, 0.0001f)
    }

    @Test
    fun `matrix inverse restores transformed points`() {
        val matrix = Matrix4.translation(Vector3(3f, -2f, 5f)) *
            Matrix4.rotationY(0.4f) *
            Matrix4.scale(Vector3(2f, 3f, 4f))
        val point = Vector3(1.5f, -4f, 2f)

        val restored = matrix.inverse().transformPoint(matrix.transformPoint(point))

        assertEquals(point.x, restored.x, 0.0001f)
        assertEquals(point.y, restored.y, 0.0001f)
        assertEquals(point.z, restored.z, 0.0001f)
    }

    @Test
    fun `singular matrix cannot be inverted`() {
        assertFailsWith<IllegalArgumentException> {
            Matrix4.scale(Vector3(1f, 0f, 1f)).inverse()
        }
    }

    @Test
    fun `perspective projection maps clipping planes to OpenGL depth range`() {
        val projection = Matrix4.perspective(60f, 16f / 9f, 0.1f, 100f)

        assertEquals(-1f, projection.transformPoint(Vector3(0f, 0f, -0.1f)).z, 0.0001f)
        assertEquals(1f, projection.transformPoint(Vector3(0f, 0f, -100f)).z, 0.0001f)
    }

    @Test
    fun `camera view matrix inverts its entity world transform`() {
        val scene = Scene()
        val cameraEntity = scene.createEntity("camera")
        cameraEntity.transform.position = Vector3(0f, 0f, 5f)
        val camera = cameraEntity.addComponent(Camera())
        scene.activate()

        val cameraSpace = camera.viewMatrix().transformPoint(Vector3(0f, 0f, 5f))

        assertEquals(0f, cameraSpace.x, 0.0001f)
        assertEquals(0f, cameraSpace.y, 0.0001f)
        assertEquals(0f, cameraSpace.z, 0.0001f)
        assertSame(camera, scene.primaryCamera)
    }

    @Test
    fun `orthographic camera derives width from aspect ratio`() {
        val camera = Camera(
            projection = CameraProjection.ORTHOGRAPHIC,
            orthographicHeight = 8f,
            nearPlane = 0.1f,
            farPlane = 100f
        )
        val projection = camera.projectionMatrix(2f)

        val left = projection.transformPoint(Vector3(-8f, 0f, -1f))
        val right = projection.transformPoint(Vector3(8f, 0f, -1f))
        assertEquals(-1f, left.x, 0.0001f)
        assertEquals(1f, right.x, 0.0001f)
    }

    @Test
    fun `scene primary camera ignores disabled and non primary cameras`() {
        val scene = Scene()
        val disabled = scene.createEntity("disabled").addComponent(Camera())
        disabled.enabled = false
        val secondary = scene.createEntity("secondary").addComponent(Camera(isPrimary = false))
        scene.activate()

        assertTrue(disabled.entity != null)
        assertNotNull(secondary.entity)
        assertEquals(null, scene.primaryCamera)
    }
}

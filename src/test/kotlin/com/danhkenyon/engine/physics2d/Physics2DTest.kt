package com.danhkenyon.engine.physics2d

import com.danhkenyon.engine.scene.Scene
import com.danhkenyon.engine.scene.Vector3
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Physics2DTest {
    @Test
    fun `AABB overlap detects intersection and reports penetration`() {
        val a = Aabb2D(Vector2(0f, 0f), Vector2(2f, 2f))
        val b = Aabb2D(Vector2(1f, 0.5f), Vector2(3f, 1.5f))
        assertTrue(a.overlaps(b))
        assertEquals(Vector2(1f, 1f), a.overlap(b))
        assertFalse(a.overlaps(Aabb2D(Vector2(2f, 0f), Vector2(3f, 1f))))
    }

    @Test
    fun `dynamic body integrates velocity using fixed delta`() {
        val scene = Scene()
        val entity = scene.createEntity("body")
        val body = entity.addComponent(RigidBody2D(gravityScale = 0f))
        body.velocity = Vector2(2f, -1f)
        scene.activate()

        Physics2DModule(object : com.danhkenyon.engine.scene.SceneManager() {}).simulate(scene, 0.5)

        assertEquals(1f, entity.transform.position.x, 0.0001f)
        assertEquals(-0.5f, entity.transform.position.y, 0.0001f)
    }

    @Test
    fun `dynamic body is separated from static collider`() {
        val scene = Scene()
        val dynamic = scene.createEntity("dynamic")
        dynamic.addComponent(RigidBody2D(gravityScale = 0f))
        dynamic.addComponent(Collider2D(1f, 1f))
        val fixed = scene.createEntity("fixed")
        fixed.transform.position = Vector3(0.75f, 0f, 0f)
        fixed.addComponent(Collider2D(1f, 1f))
        scene.activate()

        Physics2DModule(com.danhkenyon.engine.scene.SceneManager()).simulate(scene, 0.0)

        assertTrue(dynamic.transform.position.x < 0f)
        assertEquals(0.25f, -dynamic.transform.position.x, 0.0001f)
    }

    @Test
    fun `overlapping trigger does not move dynamic body`() {
        val scene = Scene()
        val dynamic = scene.createEntity("dynamic")
        dynamic.addComponent(RigidBody2D(gravityScale = 0f))
        dynamic.addComponent(Collider2D(1f, 1f))
        val trigger = scene.createEntity("trigger")
        trigger.transform.position = Vector3(0.5f, 0f, 0f)
        trigger.addComponent(Collider2D(1f, 1f, isTrigger = true))
        scene.activate()

        Physics2DModule(com.danhkenyon.engine.scene.SceneManager()).simulate(scene, 0.0)

        assertEquals(0f, dynamic.transform.position.x, 0.0001f)
    }
}

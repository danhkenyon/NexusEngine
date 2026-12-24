package com.danhkenyon.engine.scene

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

class SceneTest {
    private class ProbeComponent(
        private val calls: MutableList<String>,
        private val label: String
    ) : Component() {
        override fun onAttach() { calls += "$label:attach" }
        override fun onDetach() { calls += "$label:detach" }
        override fun onFixedUpdate(fixedDeltaTime: Double) { calls += "$label:fixed" }
        override fun onUpdate(deltaTime: Double) { calls += "$label:update" }
        override fun onRender() { calls += "$label:render" }
    }

    @Test
    fun `components follow scene activation and frame lifecycle`() {
        val calls = mutableListOf<String>()
        val scene = Scene("Gameplay")
        val entity = scene.createEntity("Player")
        entity.addComponent(ProbeComponent(calls, "player"))

        assertTrue(calls.isEmpty())
        scene.activate()
        scene.fixedUpdate(1.0 / 60.0)
        scene.update(1.0 / 60.0)
        scene.render()
        scene.deactivate()

        assertEquals(
            listOf("player:attach", "player:fixed", "player:update", "player:render", "player:detach"),
            calls
        )
    }

    @Test
    fun `inactive parent suspends child component callbacks`() {
        val calls = mutableListOf<String>()
        val scene = Scene()
        val parent = scene.createEntity("Parent")
        val child = scene.createEntity("Child")
        child.setParent(parent)
        child.addComponent(ProbeComponent(calls, "child"))

        scene.activate()
        parent.active = false
        scene.update(0.016)
        assertEquals(listOf("child:attach", "child:detach"), calls)

        parent.active = true
        scene.update(0.016)
        assertEquals(listOf("child:attach", "child:detach", "child:attach", "child:update"), calls)
        scene.deactivate()
    }

    @Test
    fun `hierarchy rejects cycles and cross-scene parenting`() {
        val scene = Scene()
        val otherScene = Scene("Other")
        val parent = scene.createEntity("Parent")
        val child = scene.createEntity("Child")

        child.setParent(parent)
        assertFailsWith<IllegalArgumentException> { parent.setParent(child) }
        assertFailsWith<IllegalArgumentException> { child.setParent(otherScene.createEntity()) }
    }

    @Test
    fun `destroying an entity recursively detaches and removes descendants`() {
        val calls = mutableListOf<String>()
        val scene = Scene()
        val parent = scene.createEntity("Parent")
        val child = scene.createEntity("Child")
        child.setParent(parent)
        child.addComponent(ProbeComponent(calls, "child"))
        scene.activate()

        parent.destroy()

        assertTrue(scene.entities.isEmpty())
        assertNull(child.parent)
        assertEquals(listOf("child:attach", "child:detach"), calls)
        assertFalse(scene.removeEntity(child))
    }

    @Test
    fun `components can be queried and removed`() {
        val scene = Scene()
        val entity = scene.createEntity()
        val component = entity.addComponent(ProbeComponent(mutableListOf(), "probe"))

        assertNotNull(entity.getComponent<ProbeComponent>())
        assertTrue(entity.removeComponent(component))
        assertNull(entity.getComponent<ProbeComponent>())
    }
}

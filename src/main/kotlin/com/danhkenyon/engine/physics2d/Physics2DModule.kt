package com.danhkenyon.engine.physics2d

import com.danhkenyon.engine.core.EngineContext
import com.danhkenyon.engine.core.EngineModule
import com.danhkenyon.engine.scene.Entity
import com.danhkenyon.engine.scene.Scene
import com.danhkenyon.engine.scene.SceneManager
import com.danhkenyon.engine.scene.Vector3
import kotlin.math.abs

/**
 * Optional fixed-step 2D physics module. It provides gravity, force integration,
 * AABB collision detection, positional correction, restitution and trigger callbacks.
 * It intentionally remains a small 2D system rather than pretending to be a full 3D solver.
 */
class Physics2DModule(
    private val scenes: SceneManager,
    var gravity: Vector2 = Vector2(0f, -9.81f)
) : EngineModule {
    private data class PairKey(val first: Collider2D, val second: Collider2D)
    private data class CollisionPair(val first: Collider2D, val second: Collider2D)

    private var previousPairs = LinkedHashMap<PairKey, CollisionPair>()
    private var previousScene: Scene? = null

    override fun onFixedUpdate(context: EngineContext, fixedDeltaTime: Double) {
        scenes.activeScene?.let { simulate(it, fixedDeltaTime) }
    }

    fun simulate(scene: Scene, fixedDeltaTime: Double) {
        require(fixedDeltaTime >= 0.0 && fixedDeltaTime.isFinite())
        if (previousScene !== scene) {
            previousPairs.clear()
            previousScene = scene
        }
        val dt = fixedDeltaTime.toFloat()
        val entities = scene.entities.filter { it.isActiveInHierarchy }
        val bodies = entities.mapNotNull { entity ->
            entity.getComponent<RigidBody2D>()?.takeIf { it.enabled && it.isAttached }
        }
        bodies.forEach { body ->
            if (body.bodyType != BodyType2D.DYNAMIC) return@forEach
            val owner = checkNotNull(body.entity)
            require(owner.parent == null) { "Dynamic 2D bodies must be root entities; use world-space positions for physics." }
            val acceleration = gravity * body.gravityScale + body.consumeForce() * (1f / body.mass)
            body.velocity += acceleration * dt
            val damping = (1f - body.linearDamping * dt).coerceAtLeast(0f)
            body.velocity *= damping
            val position = owner.transform.position
            owner.transform.position = Vector3(
                position.x + body.velocity.x * dt,
                position.y + body.velocity.y * dt,
                position.z
            )
        }

        val colliders = entities.flatMap { entity ->
            entity.components.filterIsInstance<Collider2D>()
                .filter { it.enabled && it.isAttached }
        }
        val currentPairs = LinkedHashMap<PairKey, CollisionPair>()
        for (i in 0 until colliders.size) {
            for (j in i + 1 until colliders.size) {
                val a = colliders[i]
                val b = colliders[j]
                if (a.entity === b.entity) continue
                val boundsA = bounds(a)
                val boundsB = bounds(b)
                if (!boundsA.overlaps(boundsB)) continue
                val idA = checkNotNull(a.entity).id
                val idB = checkNotNull(b.entity).id
                val aFirst = idA < idB || (idA == idB && System.identityHashCode(a) < System.identityHashCode(b))
                val key = if (aFirst) PairKey(a, b) else PairKey(b, a)
                currentPairs[key] = if (aFirst) CollisionPair(a, b) else CollisionPair(b, a)
                if (!a.isTrigger && !b.isTrigger) resolve(a, b, boundsA, boundsB)
            }
        }

        currentPairs.forEach { (key, pair) ->
            if (key !in previousPairs) {
                pair.first.onCollisionEnter(pair.second)
                pair.second.onCollisionEnter(pair.first)
            }
        }
        previousPairs.forEach { (key, pair) ->
            if (key !in currentPairs) {
                pair.first.onCollisionExit(pair.second)
                pair.second.onCollisionExit(pair.first)
            }
        }
        previousPairs = currentPairs
    }

    private fun bounds(collider: Collider2D): Aabb2D {
        val entity = checkNotNull(collider.entity)
        val halfWidth = collider.width / 2f
        val halfHeight = collider.height / 2f
        val corners = listOf(
            Vector3(collider.offset.x - halfWidth, collider.offset.y - halfHeight, 0f),
            Vector3(collider.offset.x + halfWidth, collider.offset.y - halfHeight, 0f),
            Vector3(collider.offset.x + halfWidth, collider.offset.y + halfHeight, 0f),
            Vector3(collider.offset.x - halfWidth, collider.offset.y + halfHeight, 0f)
        ).map(entity.worldMatrix::transformPoint)
        return Aabb2D(
            Vector2(corners.minOf { it.x }, corners.minOf { it.y }),
            Vector2(corners.maxOf { it.x }, corners.maxOf { it.y })
        )
    }

    private fun resolve(a: Collider2D, b: Collider2D, boundsA: Aabb2D, boundsB: Aabb2D) {
        val bodyA = a.entity?.getComponent<RigidBody2D>()
        val bodyB = b.entity?.getComponent<RigidBody2D>()
        val invA = if (bodyA?.bodyType == BodyType2D.DYNAMIC) 1f / bodyA.mass else 0f
        val invB = if (bodyB?.bodyType == BodyType2D.DYNAMIC) 1f / bodyB.mass else 0f
        if (invA + invB == 0f) return

        val overlap = boundsA.overlap(boundsB)
        val centerAX = (boundsA.min.x + boundsA.max.x) * 0.5f
        val centerAY = (boundsA.min.y + boundsA.max.y) * 0.5f
        val centerBX = (boundsB.min.x + boundsB.max.x) * 0.5f
        val centerBY = (boundsB.min.y + boundsB.max.y) * 0.5f
        val useX = overlap.x < overlap.y
        val normal = if (useX) Vector2(if (centerAX < centerBX) -1f else 1f, 0f)
                     else Vector2(0f, if (centerAY < centerBY) -1f else 1f)
        val penetration = if (useX) overlap.x else overlap.y
        val totalInverseMass = invA + invB

        if (invA > 0f) move(a.entity!!, normal * (penetration * invA / totalInverseMass))
        if (invB > 0f) move(b.entity!!, normal * (-penetration * invB / totalInverseMass))

        val velocityA = bodyA?.velocity ?: Vector2.ZERO
        val velocityB = bodyB?.velocity ?: Vector2.ZERO
        val relative = velocityA - velocityB
        val alongNormal = relative.x * normal.x + relative.y * normal.y
        if (alongNormal < 0f) {
            val restitution = minOf(bodyA?.restitution ?: 0f, bodyB?.restitution ?: 0f)
            val impulseMagnitude = -(1f + restitution) * alongNormal / totalInverseMass
            val impulse = normal * impulseMagnitude
            if (invA > 0f) bodyA!!.velocity += impulse * invA
            if (invB > 0f) bodyB!!.velocity -= impulse * invB
        }
    }

    private fun move(entity: Entity, amount: Vector2) {
        val p = entity.transform.position
        entity.transform.position = Vector3(p.x + amount.x, p.y + amount.y, p.z)
    }
}

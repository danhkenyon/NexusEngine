package com.danhkenyon.engine.physics2d

import com.danhkenyon.engine.scene.Component

enum class BodyType2D { STATIC, DYNAMIC, KINEMATIC }

/** Lightweight XY rigid body. Dynamic bodies should be root scene entities. */
class RigidBody2D(
    var bodyType: BodyType2D = BodyType2D.DYNAMIC,
    var mass: Float = 1f,
    var gravityScale: Float = 1f,
    var linearDamping: Float = 0f,
    var restitution: Float = 0f
) : Component() {
    var velocity: Vector2 = Vector2.ZERO
    private var accumulatedForce: Vector2 = Vector2.ZERO

    init {
        require(mass > 0f && mass.isFinite())
        require(gravityScale.isFinite())
        require(linearDamping >= 0f && linearDamping.isFinite())
        require(restitution in 0f..1f)
    }

    fun applyForce(force: Vector2) {
        accumulatedForce += force
    }

    fun applyImpulse(impulse: Vector2) {
        if (bodyType == BodyType2D.DYNAMIC) velocity += impulse * (1f / mass)
    }

    internal fun consumeForce(): Vector2 = accumulatedForce.also { accumulatedForce = Vector2.ZERO }
}

package com.danhkenyon.engine.scene

/** Behaviour attached to an [Entity], with scene-aware lifecycle callbacks. */
abstract class Component {
    var entity: Entity? = null
        internal set

    var enabled: Boolean = true

    internal var isAttached: Boolean = false
        private set

    open fun onAttach() {}
    open fun onDetach() {}
    open fun onFixedUpdate(fixedDeltaTime: Double) {}
    open fun onUpdate(deltaTime: Double) {}
    open fun onRender() {}

    internal fun attachTo(owner: Entity) {
        check(entity == null || entity === owner) { "A component cannot belong to multiple entities." }
        if (isAttached) return
        entity = owner
        try {
            onAttach()
            isAttached = true
        } catch (exception: Throwable) {
            entity = null
            throw exception
        }
    }

    internal fun detach() {
        if (!isAttached) {
            entity = null
            return
        }
        try {
            onDetach()
        } finally {
            isAttached = false
            entity = null
        }
    }
}

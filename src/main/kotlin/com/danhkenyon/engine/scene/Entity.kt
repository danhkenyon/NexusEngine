package com.danhkenyon.engine.scene

/** An object in a [Scene], with a local transform and a set of behaviours. */
class Entity internal constructor(
    val id: Long,
    name: String,
    internal val scene: Scene
) {
    var name: String = name
        set(value) {
            require(value.isNotBlank()) { "Entity name cannot be blank." }
            field = value
        }

    var active: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            refreshAttachmentRecursively()
        }

    val transform: Transform = Transform()
    /** Transform composed with every ancestor, from this entity's local space to world space. */
    val worldMatrix: Matrix4
        get() = (parentEntity?.worldMatrix ?: Matrix4.IDENTITY) * transform.toMatrix()
    val worldPosition: Vector3
        get() = worldMatrix.transformPoint(Vector3.ZERO)
    /** True only when this entity and every ancestor are active and it has not been destroyed. */
    val isActiveInHierarchy: Boolean
        get() = isEffectivelyActive()
    val parent: Entity?
        get() = parentEntity
    val children: List<Entity>
        get() = childEntities.toList()
    val components: List<Component>
        get() = componentList.toList()

    private var parentEntity: Entity? = null
    private val childEntities = mutableListOf<Entity>()
    private val componentList = mutableListOf<Component>()
    private var destroyed = false

    init {
        require(name.isNotBlank()) { "Entity name cannot be blank." }
    }

    fun setParent(newParent: Entity?) {
        checkAlive()
        newParent?.checkAlive()
        require(newParent == null || newParent.scene === scene) {
            "Entities can only be parented to another entity in the same scene."
        }
        require(newParent !== this) { "An entity cannot be parented to itself." }

        var ancestor = newParent
        while (ancestor != null) {
            require(ancestor !== this) { "Parenting would create a hierarchy cycle." }
            ancestor = ancestor.parentEntity
        }

        if (parentEntity === newParent) return
        parentEntity?.childEntities?.remove(this)
        parentEntity = newParent
        newParent?.childEntities?.add(this)
        refreshAttachmentRecursively()
    }

    fun addChild(child: Entity): Entity {
        child.setParent(this)
        return child
    }

    fun <T : Component> addComponent(component: T): T {
        checkAlive()
        require(component.entity == null) { "Component is already attached to an entity." }
        componentList.add(component)
        if (isEffectivelyActive() && scene.isActive) {
            try {
                component.attachTo(this)
            } catch (exception: Throwable) {
                componentList.remove(component)
                throw exception
            }
        }
        return component
    }

    inline fun <reified T : Component> addComponent(): T =
        addComponent(T::class.java.getDeclaredConstructor().newInstance())

    fun <T : Component> getComponent(type: Class<T>): T? =
        componentList.firstOrNull { type.isInstance(it) }?.let(type::cast)

    inline fun <reified T : Component> getComponent(): T? = getComponent(T::class.java)

    fun removeComponent(component: Component): Boolean {
        if (!componentList.remove(component)) return false
        component.detach()
        return true
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        childEntities.toList().forEach { it.destroy() }
        componentList.toList().asReversed().forEach { removeComponent(it) }
        parentEntity?.childEntities?.remove(this)
        parentEntity = null
        scene.unregisterEntity(this)
    }

    internal fun attachComponents() {
        if (!isEffectivelyActive()) return
        componentList.toList().forEach { it.attachTo(this) }
    }

    internal fun detachComponents() {
        componentList.toList().asReversed().forEach { it.detach() }
    }

    internal fun fixedUpdate(deltaTime: Double) {
        if (!isEffectivelyActive()) return
        componentList.toList().forEach { if (it.enabled && it.isAttached) it.onFixedUpdate(deltaTime) }
    }

    internal fun update(deltaTime: Double) {
        if (!isEffectivelyActive()) return
        componentList.toList().forEach { if (it.enabled && it.isAttached) it.onUpdate(deltaTime) }
    }

    internal fun render() {
        if (!isEffectivelyActive()) return
        componentList.toList().forEach { if (it.enabled && it.isAttached) it.onRender() }
    }

    internal fun markDestroyed() {
        destroyed = true
    }

    private fun isEffectivelyActive(): Boolean =
        !destroyed && active && (parentEntity?.isEffectivelyActive() ?: true)

    private fun refreshAttachmentRecursively() {
        if (isEffectivelyActive() && scene.isActive) attachComponents()
        else detachComponents()
        childEntities.toList().forEach { it.refreshAttachmentRecursively() }
    }

    private fun checkAlive() {
        check(!destroyed) { "Entity has been destroyed." }
    }
}

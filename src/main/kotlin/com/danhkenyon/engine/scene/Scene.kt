package com.danhkenyon.engine.scene

/** Owns entities and dispatches their component lifecycle and frame callbacks. */
class Scene(val name: String = "Scene") {
    private val entitiesById = LinkedHashMap<Long, Entity>()
    private var nextEntityId = 1L

    var isActive: Boolean = false
        private set

    val entities: List<Entity>
        get() = entitiesById.values.toList()

    /** Cameras currently present in this scene, in entity/component insertion order. */
    val cameras: List<Camera>
        get() = entities.flatMap { entity -> entity.components.filterIsInstance<Camera>() }

    /** First enabled primary camera attached to an active scene. */
    val primaryCamera: Camera?
        get() = cameras.firstOrNull { it.isPrimary && it.enabled && it.isAttached }

    init {
        require(name.isNotBlank()) { "Scene name cannot be blank." }
    }

    fun createEntity(name: String = "Entity"): Entity {
        val entity = Entity(nextEntityId++, name, this)
        entitiesById[entity.id] = entity
        if (isActive) entity.attachComponents()
        return entity
    }

    fun findEntity(id: Long): Entity? = entitiesById[id]

    fun findEntities(name: String): List<Entity> =
        entitiesById.values.filter { it.name == name }

    fun removeEntity(entity: Entity): Boolean {
        if (entitiesById[entity.id] !== entity) return false
        entity.destroy()
        return true
    }

    internal fun unregisterEntity(entity: Entity) {
        if (entitiesById[entity.id] === entity) entitiesById.remove(entity.id)
        entity.markDestroyed()
    }

    fun activate() {
        if (isActive) return
        isActive = true
        try {
            entities.forEach { it.attachComponents() }
        } catch (exception: Throwable) {
            entities.asReversed().forEach { it.detachComponents() }
            isActive = false
            throw exception
        }
    }

    fun deactivate() {
        if (!isActive) return
        entities.asReversed().forEach { it.detachComponents() }
        isActive = false
    }

    fun fixedUpdate(fixedDeltaTime: Double) {
        require(fixedDeltaTime >= 0.0 && fixedDeltaTime.isFinite())
        if (isActive) entities.forEach { it.fixedUpdate(fixedDeltaTime) }
    }

    fun update(deltaTime: Double) {
        require(deltaTime >= 0.0 && deltaTime.isFinite())
        if (isActive) entities.forEach { it.update(deltaTime) }
    }

    fun render() {
        if (isActive) entities.forEach { it.render() }
    }

    fun clear() {
        entities.toList().asReversed().forEach { it.destroy() }
    }
}

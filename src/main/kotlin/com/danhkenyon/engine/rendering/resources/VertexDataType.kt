package com.danhkenyon.engine.rendering.resources

enum class VertexDataType(val byteSize: Int) {
    BYTE(1),
    UNSIGNED_BYTE(1),
    SHORT(2),
    UNSIGNED_SHORT(2),
    INT(4),
    UNSIGNED_INT(4),
    FLOAT(4)
}
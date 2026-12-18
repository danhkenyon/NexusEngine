package com.danhkenyon.engine.assets

data class AssetPath(
    val path: String,
    val source: AssetSource = AssetSource.AUTO
) {
    init {
        require(path.isNotBlank()) { "Asset path cannot be blank" }
    }
}
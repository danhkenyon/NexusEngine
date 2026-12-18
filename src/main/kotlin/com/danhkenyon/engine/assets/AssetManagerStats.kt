package com.danhkenyon.engine.assets

data class AssetManagerStats(
    val loadedAssetCount: Int,
    val textureCount: Int,
    val shaderCount: Int,
    val totalReferences: Int
)
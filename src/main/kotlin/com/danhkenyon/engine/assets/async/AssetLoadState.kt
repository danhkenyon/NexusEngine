package com.danhkenyon.engine.assets.async

enum class AssetLoadState {
    PENDING,
    LOADING,
    UPLOADING,
    LOADED,
    FAILED,
    CANCELLED
}
package com.danhkenyon.engine.assets

class AssetLoadException(
    message: String,
    cause: Throwable? = null
) : RuntimeException(message, cause)
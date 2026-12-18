package com.danhkenyon.engine.assets

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.Path

object AssetIO {

    fun readBytes(assetPath: AssetPath): ByteArray {
        return when (assetPath.source) {
            AssetSource.FILE_SYSTEM -> readFileSystem(assetPath)
            AssetSource.CLASSPATH -> readClasspath(assetPath)
            AssetSource.AUTO -> readAutomatic(assetPath)
        }
    }

    fun readText(assetPath: AssetPath): String {
        return String(
            readBytes(assetPath),
            StandardCharsets.UTF_8
        )
    }

    private fun readAutomatic(assetPath: AssetPath): ByteArray {
        val path = Path(assetPath.path)

        if (Files.isRegularFile(path)) {
            return readFileSystem(assetPath)
        }

        return readClasspath(assetPath)
    }

    private fun readFileSystem(assetPath: AssetPath): ByteArray {
        return try {
            Files.readAllBytes(Path(assetPath.path))
        } catch (exception: Exception) {
            throw AssetLoadException(
                "Failed to read filesystem asset: ${assetPath.path}",
                exception
            )
        }
    }

    private fun readClasspath(assetPath: AssetPath): ByteArray {
        val resourcePath = assetPath.path
            .replace('\\', '/')
            .trimStart('/')

        val classLoader =
            Thread.currentThread().contextClassLoader
                ?: AssetIO::class.java.classLoader

        return try {
            classLoader.getResourceAsStream(resourcePath)?.use {
                it.readBytes()
            } ?: throw AssetLoadException(
                "Classpath asset not found: $resourcePath"
            )
        } catch (exception: AssetLoadException) {
            throw exception
        } catch (exception: Exception) {
            throw AssetLoadException(
                "Failed to read classpath asset: $resourcePath",
                exception
            )
        }
    }
}
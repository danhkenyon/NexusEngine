package com.danhkenyon.engine.rendering.opengl.resources

import com.danhkenyon.engine.rendering.resources.ShaderProgram
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL20
import org.lwjgl.system.MemoryStack

class OpenGLShaderProgram(
    vertexSource: String,
    fragmentSource: String
) : ShaderProgram {
    private var programId = 0
    private var disposed = false
    private val uniformLocations = HashMap<String, Int>()
    override val isDisposed: Boolean
        get() = disposed

    init {
        createProgram(vertexSource, fragmentSource)
    }

    private fun createProgram(
        vertexSource: String,
        fragmentSource: String
    ) {
        val vertexShader = compileShader(
            GL20.GL_VERTEX_SHADER,
            vertexSource
        )

        val fragmentShader = try {
            compileShader(
                GL20.GL_FRAGMENT_SHADER,
                fragmentSource
            )
        } catch (exception: Exception) {
            GL20.glDeleteShader(vertexShader)
            throw exception
        }

        programId = GL20.glCreateProgram()
        var linked = false

        try {
            GL20.glAttachShader(programId, vertexShader)
            GL20.glAttachShader(programId, fragmentShader)

            GL20.glLinkProgram(programId)

            if (
                GL20.glGetProgrami(
                    programId,
                    GL20.GL_LINK_STATUS
                ) == GL11.GL_FALSE
            ) {
                throw IllegalStateException(
                    "Shader linking failed:\n" +
                            GL20.glGetProgramInfoLog(programId)
                )
            }

            linked = true
        } finally {
            GL20.glDetachShader(programId, vertexShader)
            GL20.glDetachShader(programId, fragmentShader)

            GL20.glDeleteShader(vertexShader)
            GL20.glDeleteShader(fragmentShader)

            if (!linked) {
                GL20.glDeleteProgram(programId)
                programId = 0
            }
        }
    }

    private fun compileShader(
        type: Int,
        source: String
    ): Int {
        val shader = GL20.glCreateShader(type)

        GL20.glShaderSource(shader, source)
        GL20.glCompileShader(shader)

        if (
            GL20.glGetShaderi(
                shader,
                GL20.GL_COMPILE_STATUS
            ) == GL11.GL_FALSE
        ) {
            val log = GL20.glGetShaderInfoLog(shader)

            GL20.glDeleteShader(shader)

            throw IllegalStateException(
                "Shader compilation failed:\n$log"
            )
        }

        return shader
    }

    override fun bind() {
        checkNotDisposed()
        GL20.glUseProgram(programId)
    }

    override fun unbind() {
        checkNotDisposed()
        GL20.glUseProgram(0)
    }

    private fun getUniformLocation(name: String): Int {
        checkNotDisposed()

        return uniformLocations.getOrPut(name) {
            GL20.glGetUniformLocation(programId, name)
        }
    }

    override fun setInt(name: String, value: Int) {
        val location = getUniformLocation(name)
        if (location == -1) return

        GL20.glUniform1i(location, value)
    }

    override fun setFloat(name: String, value: Float) {
        val location = getUniformLocation(name)
        if (location == -1) return

        GL20.glUniform1f(location, value)
    }

    override fun setVec2(
        name: String,
        x: Float,
        y: Float
    ) {
        val location = getUniformLocation(name)
        if (location == -1) return

        GL20.glUniform2f(location, x, y)
    }

    override fun setVec3(
        name: String,
        x: Float,
        y: Float,
        z: Float
    ) {
        val location = getUniformLocation(name)
        if (location == -1) return

        GL20.glUniform3f(location, x, y, z)
    }

    override fun setVec4(
        name: String,
        x: Float,
        y: Float,
        z: Float,
        w: Float
    ) {
        val location = getUniformLocation(name)
        if (location == -1) return

        GL20.glUniform4f(location, x, y, z, w)
    }

    override fun setMatrix4(
        name: String,
        values: FloatArray,
        transpose: Boolean
    ) {
        require(values.size == 16) {
            "A 4x4 matrix must contain exactly 16 floats."
        }

        val location = getUniformLocation(name)
        if (location == -1) return

        MemoryStack.stackPush().use { stack ->
            val buffer = stack.mallocFloat(16)
            buffer.put(values)
            buffer.flip()

            GL20.glUniformMatrix4fv(
                location,
                transpose,
                buffer
            )
        }
    }

    override fun dispose() {
        if (disposed) return
        if (programId != 0) {
            GL20.glDeleteProgram(programId)
            programId = 0
        }

        uniformLocations.clear()
        disposed = true
    }

    private fun checkNotDisposed() {
        check(!disposed) {
            "Shader program has already been disposed."
        }
    }
}
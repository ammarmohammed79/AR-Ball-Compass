package com.arballcompass.gl

import android.opengl.GLES30

/**
 * Compiles and links OpenGL ES 3.0 vertex & fragment shaders.
 */
object ShaderProgram {

    const val LINE_VERTEX_SHADER = """#version 300 es
        uniform mat4 uMvpMatrix;
        layout(location = 0) in vec3 aPosition;
        void main() {
            gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
        }
    """

    const val LINE_FRAGMENT_SHADER = """#version 300 es
        precision mediump float;
        uniform vec4 uColor;
        out vec4 fragColor;
        void main() {
            fragColor = uColor;
        }
    """

    const val LABEL_VERTEX_SHADER = """#version 300 es
        uniform mat4 uMvpMatrix;
        layout(location = 0) in vec3 aPosition;
        layout(location = 1) in vec2 aTexCoord;
        out vec2 vTexCoord;
        void main() {
            vTexCoord = aTexCoord;
            gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
        }
    """

    const val LABEL_FRAGMENT_SHADER = """#version 300 es
        precision mediump float;
        uniform sampler2D uTexture;
        uniform float uAlpha;
        in vec2 vTexCoord;
        out vec4 fragColor;
        void main() {
            vec4 tex = texture(uTexture, vTexCoord);
            if (tex.a < 0.02) discard;
            fragColor = vec4(tex.rgb, tex.a * uAlpha);
        }
    """

    fun buildProgram(vertexSource: String, fragmentSource: String): Int {
        val vertexShader = compileShader(GLES30.GL_VERTEX_SHADER, vertexSource)
        val fragmentShader = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSource)

        val program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vertexShader)
        GLES30.glAttachShader(program, fragmentShader)
        GLES30.glLinkProgram(program)

        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val log = GLES30.glGetProgramInfoLog(program)
            GLES30.glDeleteProgram(program)
            throw RuntimeException("Failed to link OpenGL ES 3.0 program: $log")
        }

        GLES30.glDeleteShader(vertexShader)
        GLES30.glDeleteShader(fragmentShader)
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)

        val compileStatus = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, compileStatus, 0)
        if (compileStatus[0] == 0) {
            val log = GLES30.glGetShaderInfoLog(shader)
            GLES30.glDeleteShader(shader)
            throw RuntimeException("Failed to compile OpenGL shader ($type): $log")
        }
        return shader
    }
}

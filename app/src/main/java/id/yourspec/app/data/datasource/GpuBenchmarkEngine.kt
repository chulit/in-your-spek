package id.yourspec.app.data.datasource

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Runs real offscreen OpenGL ES 2.0 fragment shader benchmarks using an EGL Pbuffer:
 * - Complex procedural scene render (frames/s)
 * - Real highp (FP32) ALU shader matmul/FMA throughput (GFLOPS)
 * - Real mediump (FP16) ALU shader FMA throughput (GFLOPS)
 * Falls back gracefully if EGL/GLES20 is unavailable on headless environments.
 */
object GpuBenchmarkEngine {

    fun runOffscreenShaderScore(): Int = runCatching {
        val fps = runSceneRenderFps(size = 512, frames = 90)
        (fps * 100.0).toInt()
    }.getOrDefault(0)

    fun runSceneRenderFps(size: Int = 512, frames: Int = 90): Double = withEglContext(size) {
        val frag = """
            precision mediump float;
            uniform float uTime;
            void main() {
                vec2 uv = (gl_FragCoord.xy / ${size.toFloat()}) * 2.0 - 1.0;
                float acc = 0.0;
                vec2 p = uv;
                for (int i = 0; i < 24; i++) {
                    float fi = float(i + 1);
                    p = vec2(p.x * cos(0.37) - p.y * sin(0.37), p.x * sin(0.37) + p.y * cos(0.37));
                    acc += sin(p.x * fi * 1.7 + uTime) * cos(p.y * fi * 1.3 - uTime);
                    acc += 1.0 / (0.15 + dot(p, p) * 2.5);
                }
                gl_FragColor = vec4(abs(sin(acc)), abs(cos(acc * 0.7)), clamp(acc * 0.04, 0.0, 1.0), 1.0);
            }
        """.trimIndent()
        runShaderLoop(frag, frames) { elapsedSec ->
            frames / elapsedSec
        }
    } ?: 0.0

    fun runAluGflops(precision: String, size: Int = 512, passes: Int = 48): Double = withEglContext(size) {
        val unrollIters = 64
        val frag = """
            precision $precision float;
            uniform float uTime;
            void main() {
                vec4 a = vec4(gl_FragCoord.x * 0.001 + uTime, gl_FragCoord.y * 0.001, 0.37, 0.73);
                vec4 b = vec4(0.991, 0.997, 0.983, 0.989);
                vec4 c = vec4(0.11, 0.13, 0.17, 0.19);
                for (int i = 0; i < $unrollIters; i++) {
                    a = a * b + c;
                    c = c * a + b;
                    b = b * c + a;
                }
                gl_FragColor = clamp(a * 0.001 + b * 0.001 + c * 0.001, 0.0, 1.0);
            }
        """.trimIndent()
        // 3 vec4 FMAs per loop = 3 * 4 * 2 = 24 FLOPs per iteration per pixel
        val flopsPerPass = size.toDouble() * size.toDouble() * unrollIters * 24.0
        runShaderLoop(frag, passes) { elapsedSec ->
            ((flopsPerPass * passes) / elapsedSec) / 1e9
        }
    } ?: 0.0

    private fun <T> withEglContext(size: Int, block: () -> T): T? = runCatching {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (display == EGL14.EGL_NO_DISPLAY) return null
        val version = IntArray(2)
        if (!EGL14.eglInitialize(display, version, 0, version, 1)) return null

        val configAttribs = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        if (!EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] == 0) {
            EGL14.eglTerminate(display)
            return null
        }

        val surfaceAttribs = intArrayOf(EGL14.EGL_WIDTH, size, EGL14.EGL_HEIGHT, size, EGL14.EGL_NONE)
        val surface = EGL14.eglCreatePbufferSurface(display, configs[0], surfaceAttribs, 0)
        val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
        val context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
        EGL14.eglMakeCurrent(display, surface, surface, context)

        try {
            block()
        } finally {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, surface)
            EGL14.eglDestroyContext(display, context)
            EGL14.eglTerminate(display)
        }
    }.getOrNull()

    private fun runShaderLoop(
        fragSource: String,
        passes: Int,
        computeResult: (Double) -> Double
    ): Double {
        val vShader = compileShader(
            GLES20.GL_VERTEX_SHADER,
            "attribute vec4 aPos; void main() { gl_Position = aPos; }"
        )
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vShader)
        GLES20.glAttachShader(program, fShader)
        GLES20.glLinkProgram(program)
        GLES20.glUseProgram(program)

        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        val vb = ByteBuffer.allocateDirect(quad.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(quad); position(0) }

        val posLoc = GLES20.glGetAttribLocation(program, "aPos")
        val timeLoc = GLES20.glGetUniformLocation(program, "uTime")
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, vb)

        // Warm-up pass so GPU clocks ramp before timing
        GLES20.glUniform1f(timeLoc, 0.01f)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glFinish()

        val start = System.nanoTime()
        for (f in 0 until passes) {
            GLES20.glUniform1f(timeLoc, f * 0.05f)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }
        GLES20.glFinish()
        val elapsedSec = ((System.nanoTime() - start) / 1e9).coerceAtLeast(1e-4)

        GLES20.glDeleteProgram(program)
        GLES20.glDeleteShader(vShader)
        GLES20.glDeleteShader(fShader)
        return computeResult(elapsedSec)
    }

    private fun compileShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        return shader
    }
}

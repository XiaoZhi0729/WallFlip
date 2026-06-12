package com.xz.wallflip.domain.livewallpaper.rife

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLUtils
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * 把 RIFE 输出的 Bitmap 上传为 2D 纹理并绘制到当前绑定的 framebuffer（编码器面）。
 *
 * 用于慢放区：RIFE 在 CPU 侧产出插值帧 Bitmap，经此上传回 GL 管线编码。
 * 坐标做 Y 翻转：Bitmap 原点在左上，GL 纹理原点在左下。
 */
class GlTextureUploader {
    private var texId = 0
    private var program = 0
    private var posLoc = -1
    private var texLoc = -1
    private var posBuffer: FloatBuffer? = null
    private var texBuffer: FloatBuffer? = null

    fun setup() {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        texId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        program = createProgram(VERT, FRAG)
        if (program == 0) throw RuntimeException("GlTextureUploader program failed")
        posLoc = GLES20.glGetAttribLocation(program, "aPosition")
        texLoc = GLES20.glGetAttribLocation(program, "aTexCoord")

        posBuffer = allocFloat(QUAD_POS)
        texBuffer = allocFloat(QUAD_TEX)
    }

    fun draw(bitmap: Bitmap, viewportW: Int, viewportH: Int) {
        GLES20.glViewport(0, 0, viewportW, viewportH)
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)

        posBuffer!!.position(0)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, posBuffer)
        GLES20.glEnableVertexAttribArray(posLoc)
        texBuffer!!.position(0)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 0, texBuffer)
        GLES20.glEnableVertexAttribArray(texLoc)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(texLoc)
    }

    fun release() {
        if (texId != 0) { GLES20.glDeleteTextures(1, intArrayOf(texId), 0); texId = 0 }
        if (program != 0) { GLES20.glDeleteProgram(program); program = 0 }
    }

    private fun createProgram(vert: String, frag: String): Int {
        val vs = loadShader(GLES20.GL_VERTEX_SHADER, vert)
        val fs = loadShader(GLES20.GL_FRAGMENT_SHADER, frag)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            GLES20.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun loadShader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }

    private fun allocFloat(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
            .asFloatBuffer().also { it.put(data).position(0) }

    companion object {
        private val QUAD_POS = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        // 输入 Bitmap 来自 glReadPixels（GL 原点左下，逐行自下而上），已是 bottom-up 数据。
        // 因此这里用直通映射（screen 底 → 纹理 t=0 → 图像底），不再额外做 Y 翻转，
        // 否则会与回读的翻转叠加导致画面倒立。
        private val QUAD_TEX = floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f)

        private const val VERT = """
            attribute vec4 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTex;
            void main() {
                gl_Position = aPosition;
                vTex = aTexCoord;
            }
        """

        private const val FRAG = """
            precision mediump float;
            uniform sampler2D sTexture;
            varying vec2 vTex;
            void main() {
                gl_FragColor = texture2D(sTexture, vTex);
            }
        """
    }
}

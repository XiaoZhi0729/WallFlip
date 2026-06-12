package com.xz.wallflip.domain.livewallpaper.gl

import android.opengl.GLES11Ext
import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * 慢动作转码专用渲染器，持有两套 program：
 *
 * 1. OES passthrough：采样 OES（解码帧），按 stMatrix 校正坐标，输出到当前绑定的 framebuffer。
 *    用于「正常区/慢放区源帧 → 编码器面」以及「OES → FBO 拷贝到 texPrev」。
 * 2. Blend：同时采样 OES（当前帧，stMatrix 校正）与 2D（上一帧 texPrev，普通坐标），
 *    `mix(prev, cur, uMix)` 输出融合帧。
 *
 * 坐标一致性：拷贝 pass 与融合 pass 使用同一组 quad，texPrev 在拷贝时已写入校正后的图像，
 * 因此 blend pass 中 sPrev 用普通坐标、sCur 用 stMatrix，两者采样到同一图像点。
 */
class GlBlendRenderer {
    private var oesProgram = 0
    private var blendProgram = 0

    private var posBuffer: FloatBuffer? = null
    private var texBuffer: FloatBuffer? = null

    // OES program locations
    private var oesPos = -1
    private var oesTex = -1
    private var oesStMatrix = -1

    // Blend program locations
    private var blendPos = -1
    private var blendTex = -1
    private var blendStMatrix = -1
    private var blendMix = -1
    private var blendSCur = -1
    private var blendSPrev = -1

    fun setup() {
        oesProgram = GlShaderUtil.createProgram(OES_VERTEX, OES_FRAGMENT)
        if (oesProgram == 0) throw RuntimeException("GlBlendRenderer oes program failed")
        blendProgram = GlShaderUtil.createProgram(BLEND_VERTEX, BLEND_FRAGMENT)
        if (blendProgram == 0) throw RuntimeException("GlBlendRenderer blend program failed")

        oesPos = GLES20.glGetAttribLocation(oesProgram, "aPosition")
        oesTex = GLES20.glGetAttribLocation(oesProgram, "aTexCoord")
        oesStMatrix = GLES20.glGetUniformLocation(oesProgram, "uStMatrix")

        blendPos = GLES20.glGetAttribLocation(blendProgram, "aPosition")
        blendTex = GLES20.glGetAttribLocation(blendProgram, "aTexCoord")
        blendStMatrix = GLES20.glGetUniformLocation(blendProgram, "uStMatrix")
        blendMix = GLES20.glGetUniformLocation(blendProgram, "uMix")
        blendSCur = GLES20.glGetUniformLocation(blendProgram, "sCur")
        blendSPrev = GLES20.glGetUniformLocation(blendProgram, "sPrev")

        posBuffer = allocFloat(QUAD_POS)
        texBuffer = allocFloat(QUAD_TEX)
    }

    /** 采样 OES → 当前绑定的 framebuffer（编码器面或 FBO）。 */
    fun drawOes(oesTexId: Int, stMatrix: FloatArray) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        GLES20.glUseProgram(oesProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
        GLES20.glUniformMatrix4fv(oesStMatrix, 1, false, stMatrix, 0)

        bindQuad(oesPos, oesTex)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        unbindQuad(oesPos, oesTex)
    }

    /** mix(prev2D, OES) → 当前绑定的 framebuffer。 */
    fun drawBlend(oesTexId: Int, prevTexId: Int, stMatrix: FloatArray, mix: Float) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        GLES20.glUseProgram(blendProgram)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
        GLES20.glUniform1i(blendSCur, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, prevTexId)
        GLES20.glUniform1i(blendSPrev, 1)

        GLES20.glUniformMatrix4fv(blendStMatrix, 1, false, stMatrix, 0)
        GLES20.glUniform1f(blendMix, mix)

        bindQuad(blendPos, blendTex)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        unbindQuad(blendPos, blendTex)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    }

    fun release() {
        if (oesProgram != 0) {
            GLES20.glDeleteProgram(oesProgram); oesProgram = 0
        }
        if (blendProgram != 0) {
            GLES20.glDeleteProgram(blendProgram); blendProgram = 0
        }
    }

    private fun bindQuad(posLoc: Int, texLoc: Int) {
        posBuffer!!.position(0)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, posBuffer)
        GLES20.glEnableVertexAttribArray(posLoc)
        texBuffer!!.position(0)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 0, texBuffer)
        GLES20.glEnableVertexAttribArray(texLoc)
    }

    private fun unbindQuad(posLoc: Int, texLoc: Int) {
        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(texLoc)
    }

    private fun allocFloat(data: FloatArray): FloatBuffer {
        val buf = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(data).position(0)
        return buf
    }

    companion object {
        private val QUAD_POS = floatArrayOf(
            -1f, -1f,
             1f, -1f,
            -1f,  1f,
             1f,  1f,
        )
        private val QUAD_TEX = floatArrayOf(
            0f, 0f,
            1f, 0f,
            0f, 1f,
            1f, 1f,
        )

        private const val OES_VERTEX = """
            attribute vec4 aPosition;
            attribute vec4 aTexCoord;
            uniform mat4 uStMatrix;
            varying vec2 vTex;
            void main() {
                gl_Position = aPosition;
                vTex = (uStMatrix * aTexCoord).xy;
            }
        """

        private const val OES_FRAGMENT = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            uniform samplerExternalOES sTexture;
            varying vec2 vTex;
            void main() {
                gl_FragColor = texture2D(sTexture, vTex);
            }
        """

        // OES 帧用 stMatrix 校正坐标 vTex；2D 上一帧用普通坐标 vRaw
        private const val BLEND_VERTEX = """
            attribute vec4 aPosition;
            attribute vec4 aTexCoord;
            uniform mat4 uStMatrix;
            varying vec2 vTex;
            varying vec2 vRaw;
            void main() {
                gl_Position = aPosition;
                vTex = (uStMatrix * aTexCoord).xy;
                vRaw = aTexCoord.xy;
            }
        """

        // sCur 用 OES（stMatrix 校正坐标 vTex），sPrev 用 2D（普通坐标 vRaw）
        private const val BLEND_FRAGMENT = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            uniform samplerExternalOES sCur;
            uniform sampler2D sPrev;
            uniform float uMix;
            varying vec2 vTex;
            varying vec2 vRaw;
            void main() {
                vec4 cur = texture2D(sCur, vTex);
                vec4 prev = texture2D(sPrev, vRaw);
                gl_FragColor = mix(prev, cur, uMix);
            }
        """
    }
}

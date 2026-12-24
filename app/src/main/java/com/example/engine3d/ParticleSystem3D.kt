package com.example.engine3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight GPU point-sprite particle system adapting smoothly to GraphicsQuality
 * (dust motes, rain streaks, golden dawn pollen, shadow wisps, crimson dread sparks).
 */
class ParticleSystem3D(private val maxParticles: Int = 260) {

    // Per particle: x, y, z, r, g, b, a, size (8 floats)
    private val gpuData = FloatArray(maxParticles * 8)
    private val posX = FloatArray(maxParticles)
    private val posY = FloatArray(maxParticles)
    private val posZ = FloatArray(maxParticles)
    private val velX = FloatArray(maxParticles)
    private val velY = FloatArray(maxParticles)
    private val velZ = FloatArray(maxParticles)
    private val phase = FloatArray(maxParticles)
    private val kind = IntArray(maxParticles) // 0=dust, 1=rain, 2=wisp, 3=dread, 4=lampSpark

    private val buffer: FloatBuffer = ByteBuffer.allocateDirect(gpuData.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()

    private val rng = Random(2026)

    init {
        for (i in 0 until maxParticles) {
            phase[i] = rng.nextFloat() * 6.28f
            val bucket = when {
                i < 130 -> 0 // ambient room dust / dawn pollen
                i < 190 -> 1 // outside window rain
                i < 220 -> 2 // Sombra spectral wisps
                i < 245 -> 3 // Monstruo dread embers
                else -> 4    // Bedside lamp warm sparkles
            }
            kind[i] = bucket
            respawn(i, 0f, 0.7f, 0.4f, 0f)
        }
    }

    private fun respawn(i: Int, dayFactor: Float, sombraX: Float, sombraY: Float, lampPower: Float) {
        when (kind[i]) {
            0 -> { // Room dust motes
                posX[i] = rng.nextFloat() * 5.8f - 2.9f
                posY[i] = rng.nextFloat() * 2.6f + 0.25f
                posZ[i] = rng.nextFloat() * 5.4f - 3.3f
                velX[i] = (rng.nextFloat() - 0.5f) * 0.08f + dayFactor * 0.02f
                velY[i] = (rng.nextFloat() - 0.45f) * 0.06f
                velZ[i] = (rng.nextFloat() - 0.5f) * 0.08f
            }
            1 -> { // Window rain outside left wall (X < -3.3)
                posX[i] = -3.45f - rng.nextFloat() * 0.9f
                posY[i] = 2.95f + rng.nextFloat() * 0.4f
                posZ[i] = -1.6f + rng.nextFloat() * 2.8f
                velX[i] = -0.05f
                velY[i] = -3.2f - rng.nextFloat() * 1.4f
                velZ[i] = 0.25f
            }
            2 -> { // Shadow wisps near Sombra on back wall
                posX[i] = sombraX + (rng.nextFloat() - 0.5f) * 0.9f
                posY[i] = sombraY + (rng.nextFloat() - 0.5f) * 1.0f
                posZ[i] = -3.45f + rng.nextFloat() * 0.35f
                velX[i] = (rng.nextFloat() - 0.5f) * 0.18f
                velY[i] = 0.22f + rng.nextFloat() * 0.35f
                velZ[i] = 0.12f + rng.nextFloat() * 0.22f
            }
            3 -> { // Dread sparks in doorway
                posX[i] = -1.25f + (rng.nextFloat() - 0.5f) * 0.95f
                posY[i] = rng.nextFloat() * 2.1f + 0.15f
                posZ[i] = -3.75f + rng.nextFloat() * 0.65f
                velX[i] = (rng.nextFloat() - 0.5f) * 0.22f
                velY[i] = 0.12f + rng.nextFloat() * 0.35f
                velZ[i] = 0.35f + rng.nextFloat() * 0.3f
            }
            4 -> { // Lamp sparkles around nightstand (2.58, 0.98, -2.28)
                posX[i] = 2.52f + (rng.nextFloat() - 0.5f) * 0.8f
                posY[i] = 0.92f + rng.nextFloat() * 0.6f
                posZ[i] = -2.28f + (rng.nextFloat() - 0.5f) * 0.8f
                velX[i] = (rng.nextFloat() - 0.5f) * 0.1f
                velY[i] = (0.08f + rng.nextFloat() * 0.18f) * (0.4f + lampPower)
                velZ[i] = (rng.nextFloat() - 0.5f) * 0.1f
            }
        }
    }

    fun updateAndDraw(
        program: Int,
        vpMatrix: FloatArray,
        dt: Float,
        time: Float,
        activeCount: Int,
        dayFactor: Float,
        sombraX: Float,
        sombraY: Float,
        sombraAlert: Float,
        monsterDanger: Float,
        lampPower: Float,
        enableRain: Boolean,
        pointScale: Float,
    ) {
        val count = activeCount.coerceIn(0, maxParticles)
        if (count == 0) return

        var writeIdx = 0
        for (i in 0 until maxParticles) {
            val k = kind[i]
            if (k == 1 && !enableRain) continue
            if (writeIdx >= count) break

            posX[i] += velX[i] * dt
            posY[i] += velY[i] * dt
            posZ[i] += velZ[i] * dt
            val wobble = sin(time * 1.4f + phase[i]) * 0.015f

            var r = 1f; var g = 1f; var b = 1f; var a = 0.4f; var sz = 8f

            when (k) {
                0 -> {
                    posX[i] += wobble * dt * 12f
                    if (posY[i] < 0.15f || posY[i] > 2.95f || posX[i] < -3f || posX[i] > 3f || posZ[i] < -3.4f || posZ[i] > 2.8f) {
                        respawn(i, dayFactor, sombraX, sombraY, lampPower)
                    }
                    // Shift from cool moonlight dust -> golden warm daytime pollen
                    r = Math3D.lerp(0.68f, 1.0f, dayFactor)
                    g = Math3D.lerp(0.80f, 0.90f, dayFactor)
                    b = Math3D.lerp(1.0f, 0.62f, dayFactor)
                    a = (0.22f + 0.18f * (0.5f + 0.5f * sin(time * 1.7f + phase[i]))) * (0.65f + lampPower * 0.45f)
                    sz = 5.5f + dayFactor * 2.5f
                }
                1 -> {
                    if (posY[i] < 0.35f) respawn(i, dayFactor, sombraX, sombraY, lampPower)
                    r = 0.65f; g = 0.78f; b = 1.0f
                    a = (1f - dayFactor * 0.9f).coerceAtLeast(0f) * 0.55f
                    sz = 7f
                }
                2 -> {
                    if (posY[i] > 2.6f || posZ[i] > -2.4f) respawn(i, dayFactor, sombraX, sombraY, lampPower)
                    r = 0.42f; g = 0.86f; b = 1.0f
                    a = 0.16f + sombraAlert * 0.55f
                    sz = 9f + sombraAlert * 7f
                }
                3 -> {
                    if (posY[i] > 2.5f || posZ[i] > -1.5f) respawn(i, dayFactor, sombraX, sombraY, lampPower)
                    r = 0.95f; g = 0.22f; b = 0.26f
                    a = monsterDanger * 0.62f
                    sz = 7.5f + monsterDanger * 6f
                }
                4 -> {
                    if (posY[i] > 2.2f) respawn(i, dayFactor, sombraX, sombraY, lampPower)
                    r = 1.0f; g = 0.78f; b = 0.36f
                    a = lampPower * 0.65f
                    sz = 9f
                }
            }

            if (a <= 0.01f) continue
            val off = writeIdx * 8
            gpuData[off] = posX[i]
            gpuData[off + 1] = posY[i]
            gpuData[off + 2] = posZ[i]
            gpuData[off + 3] = r
            gpuData[off + 4] = g
            gpuData[off + 5] = b
            gpuData[off + 6] = a
            gpuData[off + 7] = sz
            writeIdx++
        }

        if (writeIdx == 0) return
        buffer.position(0)
        buffer.put(gpuData, 0, writeIdx * 8)
        buffer.position(0)

        GLES20.glUseProgram(program)
        val mvpLoc = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        val scaleLoc = GLES20.glGetUniformLocation(program, "uPointScale")
        val posLoc = GLES20.glGetAttribLocation(program, "aPosition")
        val colLoc = GLES20.glGetAttribLocation(program, "aColor")
        val sizeLoc = GLES20.glGetAttribLocation(program, "aSize")

        GLES20.glUniformMatrix4fv(mvpLoc, 1, false, vpMatrix, 0)
        GLES20.glUniform1f(scaleLoc, pointScale)

        val stride = 8 * 4
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(colLoc)
        GLES20.glVertexAttribPointer(colLoc, 4, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(7)
        GLES20.glEnableVertexAttribArray(sizeLoc)
        GLES20.glVertexAttribPointer(sizeLoc, 1, GLES20.GL_FLOAT, false, stride, buffer)

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, writeIdx)
        GLES20.glDepthMask(true)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_BLEND)

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(colLoc)
        GLES20.glDisableVertexAttribArray(sizeLoc)
    }
}

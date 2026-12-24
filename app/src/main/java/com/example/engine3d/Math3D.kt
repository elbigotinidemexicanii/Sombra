package com.example.engine3d

import android.opengl.Matrix
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object Math3D {
    fun clamp(v: Float, min: Float, max: Float): Float = when {
        v < min -> min
        v > max -> max
        else -> v
    }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * clamp(t, 0f, 1f)

    fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = clamp((x - edge0) / (edge1 - edge0), 0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun lerpColor(out: FloatArray, c0: FloatArray, c1: FloatArray, t: Float) {
        val k = clamp(t, 0f, 1f)
        out[0] = c0[0] + (c1[0] - c0[0]) * k
        out[1] = c0[1] + (c1[1] - c0[1]) * k
        out[2] = c0[2] + (c1[2] - c0[2]) * k
    }

    fun normalize(x: Float, y: Float, z: Float): FloatArray {
        val len = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-5f)
        return floatArrayOf(x / len, y / len, z / len)
    }

    fun setTransform(
        out: FloatArray,
        tx: Float,
        ty: Float,
        tz: Float,
        rxDeg: Float = 0f,
        ryDeg: Float = 0f,
        rzDeg: Float = 0f,
        sx: Float = 1f,
        sy: Float = 1f,
        sz: Float = 1f,
    ) {
        Matrix.setIdentityM(out, 0)
        Matrix.translateM(out, 0, tx, ty, tz)
        if (ryDeg != 0f) Matrix.rotateM(out, 0, ryDeg, 0f, 1f, 0f)
        if (rxDeg != 0f) Matrix.rotateM(out, 0, rxDeg, 1f, 0f, 0f)
        if (rzDeg != 0f) Matrix.rotateM(out, 0, rzDeg, 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(out, 0, sx, sy, sz)
    }

    fun computeNormalMatrix3(out3: FloatArray, model: FloatArray) {
        // Upper 3x3 inverse transpose approximated safely for orthogonal/scaled transforms
        val a00 = model[0]; val a01 = model[4]; val a02 = model[8]
        val a10 = model[1]; val a11 = model[5]; val a12 = model[9]
        val a20 = model[2]; val a21 = model[6]; val a22 = model[10]

        val det = a00 * (a11 * a22 - a12 * a21) -
            a01 * (a10 * a22 - a12 * a20) +
            a02 * (a10 * a21 - a11 * a20)
        val invDet = if (kotlin.math.abs(det) < 1e-6f) 1f else 1f / det

        // Transpose of inverse = cofactor matrix / det
        out3[0] = (a11 * a22 - a12 * a21) * invDet
        out3[1] = -(a10 * a22 - a12 * a20) * invDet
        out3[2] = (a10 * a21 - a11 * a20) * invDet

        out3[3] = -(a01 * a22 - a02 * a21) * invDet
        out3[4] = (a00 * a22 - a02 * a20) * invDet
        out3[5] = -(a00 * a21 - a01 * a20) * invDet

        out3[6] = (a01 * a12 - a02 * a11) * invDet
        out3[7] = -(a00 * a12 - a02 * a10) * invDet
        out3[8] = (a00 * a11 - a01 * a10) * invDet
    }

    fun degToRad(deg: Float): Float = (deg * PI / 180.0).toFloat()
    fun sinDeg(deg: Float): Float = sin(degToRad(deg))
    fun cosDeg(deg: Float): Float = cos(degToRad(deg))
}

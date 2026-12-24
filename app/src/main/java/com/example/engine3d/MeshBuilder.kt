package com.example.engine3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GpuMesh(
    val vertexBuffer: FloatBuffer,
    val indexBuffer: ShortBuffer,
    val indexCount: Int,
) {
    // Interleaved: px, py, pz, nx, ny, nz, u, v (8 floats = 32 bytes)
    companion object {
        const val STRIDE_BYTES = 8 * 4
    }

    fun bindAndDraw(posLoc: Int, normLoc: Int, uvLoc: Int) {
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, vertexBuffer)

        vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(normLoc)
        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, vertexBuffer)

        vertexBuffer.position(6)
        GLES20.glEnableVertexAttribArray(uvLoc)
        GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, vertexBuffer)

        indexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
    }
}

object MeshBuilder {

    private fun pack(verts: FloatArray, indices: ShortArray): GpuMesh {
        val vb = ByteBuffer.allocateDirect(verts.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(verts); position(0)
            }
        val ib = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(indices); position(0)
            }
        return GpuMesh(vb, ib, indices.size)
    }

    fun unitBox(uScale: Float = 1f, vScale: Float = 1f): GpuMesh {
        val s = 0.5f
        val verts = floatArrayOf(
            // Front (+Z)
            -s, -s, s, 0f, 0f, 1f, 0f, vScale,
            s, -s, s, 0f, 0f, 1f, uScale, vScale,
            s, s, s, 0f, 0f, 1f, uScale, 0f,
            -s, s, s, 0f, 0f, 1f, 0f, 0f,
            // Back (-Z)
            s, -s, -s, 0f, 0f, -1f, 0f, vScale,
            -s, -s, -s, 0f, 0f, -1f, uScale, vScale,
            -s, s, -s, 0f, 0f, -1f, uScale, 0f,
            s, s, -s, 0f, 0f, -1f, 0f, 0f,
            // Right (+X)
            s, -s, s, 1f, 0f, 0f, 0f, vScale,
            s, -s, -s, 1f, 0f, 0f, uScale, vScale,
            s, s, -s, 1f, 0f, 0f, uScale, 0f,
            s, s, s, 1f, 0f, 0f, 0f, 0f,
            // Left (-X)
            -s, -s, -s, -1f, 0f, 0f, 0f, vScale,
            -s, -s, s, -1f, 0f, 0f, uScale, vScale,
            -s, s, s, -1f, 0f, 0f, uScale, 0f,
            -s, s, -s, -1f, 0f, 0f, 0f, 0f,
            // Top (+Y)
            -s, s, s, 0f, 1f, 0f, 0f, vScale,
            s, s, s, 0f, 1f, 0f, uScale, vScale,
            s, s, -s, 0f, 1f, 0f, uScale, 0f,
            -s, s, -s, 0f, 1f, 0f, 0f, 0f,
            // Bottom (-Y)
            -s, -s, -s, 0f, -1f, 0f, 0f, vScale,
            s, -s, -s, 0f, -1f, 0f, uScale, vScale,
            s, -s, s, 0f, -1f, 0f, uScale, 0f,
            -s, -s, s, 0f, -1f, 0f, 0f, 0f,
        )
        val indices = ShortArray(36)
        for (f in 0 until 6) {
            val v = (f * 4).toShort()
            val idx = f * 6
            indices[idx] = v
            indices[idx + 1] = (v + 1).toShort()
            indices[idx + 2] = (v + 2).toShort()
            indices[idx + 3] = v
            indices[idx + 4] = (v + 2).toShort()
            indices[idx + 5] = (v + 3).toShort()
        }
        return pack(verts, indices)
    }

    fun quadXY(uScale: Float = 1f, vScale: Float = 1f): GpuMesh {
        val s = 0.5f
        val verts = floatArrayOf(
            -s, -s, 0f, 0f, 0f, 1f, 0f, vScale,
            s, -s, 0f, 0f, 0f, 1f, uScale, vScale,
            s, s, 0f, 0f, 0f, 1f, uScale, 0f,
            -s, s, 0f, 0f, 0f, 1f, 0f, 0f,
        )
        val indices = shortArrayOf(0, 1, 2, 0, 2, 3)
        return pack(verts, indices)
    }

    fun sphere(stacks: Int = 14, slices: Int = 20): GpuMesh {
        val vList = ArrayList<Float>()
        val iList = ArrayList<Short>()
        for (i in 0..stacks) {
            val v = i.toFloat() / stacks
            val phi = v * PI
            val sinPhi = sin(phi).toFloat()
            val cosPhi = cos(phi).toFloat()
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = u * PI * 2.0
                val x = cos(theta).toFloat() * sinPhi
                val y = cosPhi
                val z = sin(theta).toFloat() * sinPhi
                vList.add(x * 0.5f); vList.add(y * 0.5f); vList.add(z * 0.5f)
                vList.add(x); vList.add(y); vList.add(z)
                vList.add(u); vList.add(v)
            }
        }
        val row = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * row + j).toShort()
                val b = (a + 1).toShort()
                val c = ((i + 1) * row + j).toShort()
                val d = (c + 1).toShort()
                iList.add(a); iList.add(c); iList.add(b)
                iList.add(b); iList.add(c); iList.add(d)
            }
        }
        return pack(vList.toFloatArray(), iList.toShortArray())
    }

    /**
     * Smooth tapered cylinder/cone along Y ∈ [-0.5, 0.5].
     */
    fun taperedCylinder(topRadius: Float, bottomRadius: Float, segments: Int = 18): GpuMesh {
        val vList = ArrayList<Float>()
        val iList = ArrayList<Short>()
        val slope = bottomRadius - topRadius

        // Side vertices
        for (i in 0..segments) {
            val u = i.toFloat() / segments
            val theta = u * PI * 2.0
            val ct = cos(theta).toFloat()
            val st = sin(theta).toFloat()
            val n = Math3D.normalize(ct, slope, st)

            // Top ring
            vList.add(ct * topRadius); vList.add(0.5f); vList.add(st * topRadius)
            vList.add(n[0]); vList.add(n[1]); vList.add(n[2])
            vList.add(u); vList.add(0f)

            // Bottom ring
            vList.add(ct * bottomRadius); vList.add(-0.5f); vList.add(st * bottomRadius)
            vList.add(n[0]); vList.add(n[1]); vList.add(n[2])
            vList.add(u); vList.add(1f)
        }
        for (i in 0 until segments) {
            val a = (i * 2).toShort()
            val b = (a + 1).toShort()
            val c = (a + 2).toShort()
            val d = (a + 3).toShort()
            iList.add(a); iList.add(b); iList.add(c)
            iList.add(c); iList.add(b); iList.add(d)
        }

        // Top cap
        val topCenter = (vList.size / 8).toShort()
        vList.add(0f); vList.add(0.5f); vList.add(0f)
        vList.add(0f); vList.add(1f); vList.add(0f)
        vList.add(0.5f); vList.add(0.5f)
        for (i in 0..segments) {
            val u = i.toFloat() / segments
            val theta = u * PI * 2.0
            vList.add(cos(theta).toFloat() * topRadius); vList.add(0.5f); vList.add(sin(theta).toFloat() * topRadius)
            vList.add(0f); vList.add(1f); vList.add(0f)
            vList.add(0.5f + cos(theta).toFloat() * 0.5f); vList.add(0.5f + sin(theta).toFloat() * 0.5f)
        }
        for (i in 0 until segments) {
            iList.add(topCenter)
            iList.add((topCenter + 1 + i + 1).toShort())
            iList.add((topCenter + 1 + i).toShort())
        }

        // Bottom cap
        val botCenter = (vList.size / 8).toShort()
        vList.add(0f); vList.add(-0.5f); vList.add(0f)
        vList.add(0f); vList.add(-1f); vList.add(0f)
        vList.add(0.5f); vList.add(0.5f)
        for (i in 0..segments) {
            val u = i.toFloat() / segments
            val theta = u * PI * 2.0
            vList.add(cos(theta).toFloat() * bottomRadius); vList.add(-0.5f); vList.add(sin(theta).toFloat() * bottomRadius)
            vList.add(0f); vList.add(-1f); vList.add(0f)
            vList.add(0.5f + cos(theta).toFloat() * 0.5f); vList.add(0.5f + sin(theta).toFloat() * 0.5f)
        }
        for (i in 0 until segments) {
            iList.add(botCenter)
            iList.add((botCenter + 1 + i).toShort())
            iList.add((botCenter + 1 + i + 1).toShort())
        }

        return pack(vList.toFloatArray(), iList.toShortArray())
    }

    /**
     * Flat ring/ripple disc lying on XY plane for Sombra's ghostly alert wave.
     */
    fun ringXY(inner: Float = 0.36f, outer: Float = 0.5f, segments: Int = 28): GpuMesh {
        val vList = ArrayList<Float>()
        val iList = ArrayList<Short>()
        for (i in 0..segments) {
            val u = i.toFloat() / segments
            val t = u * PI * 2.0
            val ct = cos(t).toFloat(); val st = sin(t).toFloat()
            vList.add(ct * inner); vList.add(st * inner); vList.add(0f)
            vList.add(0f); vList.add(0f); vList.add(1f)
            vList.add(u); vList.add(0f)

            vList.add(ct * outer); vList.add(st * outer); vList.add(0f)
            vList.add(0f); vList.add(0f); vList.add(1f)
            vList.add(u); vList.add(1f)
        }
        for (i in 0 until segments) {
            val a = (i * 2).toShort()
            iList.add(a); iList.add((a + 1).toShort()); iList.add((a + 2).toShort())
            iList.add((a + 2).toShort()); iList.add((a + 1).toShort()); iList.add((a + 3).toShort())
        }
        return pack(vList.toFloatArray(), iList.toShortArray())
    }
}

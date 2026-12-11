package com.example.game3d

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class MeshData(
    vertices: FloatArray,
    val vertexCount: Int
) {
    // Interleaved: x, y, z, nx, ny, nz (6 floats per vertex)
    val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }
}

object MeshBuilder {

    fun createUnitCube(): MeshData {
        val v = ArrayList<Float>(36 * 6)
        // Front (+Z)
        addQuad(v, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0f, 0f, 1f)
        // Back (-Z)
        addQuad(v, 0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0f, 0f, -1f)
        // Left (-X)
        addQuad(v, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, -0.5f, -1f, 0f, 0f)
        // Right (+X)
        addQuad(v, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 1f, 0f, 0f)
        // Top (+Y)
        addQuad(v, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0f, 1f, 0f)
        // Bottom (-Y)
        addQuad(v, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f, 0f, -1f, 0f)
        return MeshData(v.toFloatArray(), v.size / 6)
    }

    fun createCylinder(segments: Int = 18): MeshData {
        val v = ArrayList<Float>(segments * 12 * 6)
        val step = (2.0 * PI / segments)
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val x0 = cos(a0).toFloat() * 0.5f
            val z0 = sin(a0).toFloat() * 0.5f
            val x1 = cos(a1).toFloat() * 0.5f
            val z1 = sin(a1).toFloat() * 0.5f

            val nx0 = cos(a0).toFloat()
            val nz0 = sin(a0).toFloat()
            val nx1 = cos(a1).toFloat()
            val nz1 = sin(a1).toFloat()

            // Side quad
            push(v, x0, -0.5f, z0, nx0, 0f, nz0)
            push(v, x1, -0.5f, z1, nx1, 0f, nz1)
            push(v, x1, 0.5f, z1, nx1, 0f, nz1)

            push(v, x0, -0.5f, z0, nx0, 0f, nz0)
            push(v, x1, 0.5f, z1, nx1, 0f, nz1)
            push(v, x0, 0.5f, z0, nx0, 0f, nz0)

            // Top cap
            push(v, 0f, 0.5f, 0f, 0f, 1f, 0f)
            push(v, x1, 0.5f, z1, 0f, 1f, 0f)
            push(v, x0, 0.5f, z0, 0f, 1f, 0f)

            // Bottom cap
            push(v, 0f, -0.5f, 0f, 0f, -1f, 0f)
            push(v, x0, -0.5f, z0, 0f, -1f, 0f)
            push(v, x1, -0.5f, z1, 0f, -1f, 0f)
        }
        return MeshData(v.toFloatArray(), v.size / 6)
    }

    fun createCone(segments: Int = 14): MeshData {
        val v = ArrayList<Float>(segments * 6 * 6)
        val step = 2.0 * PI / segments
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val x0 = cos(a0).toFloat() * 0.5f
            val z0 = sin(a0).toFloat() * 0.5f
            val x1 = cos(a1).toFloat() * 0.5f
            val z1 = sin(a1).toFloat() * 0.5f
            val midA = (a0 + a1) * 0.5
            val nx = cos(midA).toFloat() * 0.894f
            val nz = sin(midA).toFloat() * 0.894f
            val ny = 0.447f

            push(v, 0f, 0.5f, 0f, nx, ny, nz)
            push(v, x1, -0.5f, z1, nx, ny, nz)
            push(v, x0, -0.5f, z0, nx, ny, nz)

            push(v, 0f, -0.5f, 0f, 0f, -1f, 0f)
            push(v, x0, -0.5f, z0, 0f, -1f, 0f)
            push(v, x1, -0.5f, z1, 0f, -1f, 0f)
        }
        return MeshData(v.toFloatArray(), v.size / 6)
    }

    fun createSphere(stacks: Int = 10, slices: Int = 14): MeshData {
        val v = ArrayList<Float>(stacks * slices * 6 * 6)
        for (i in 0 until stacks) {
            val phi0 = PI * i / stacks - PI / 2.0
            val phi1 = PI * (i + 1) / stacks - PI / 2.0
            for (j in 0 until slices) {
                val theta0 = 2.0 * PI * j / slices
                val theta1 = 2.0 * PI * (j + 1) / slices

                val p00 = spherePoint(phi0, theta0)
                val p10 = spherePoint(phi1, theta0)
                val p11 = spherePoint(phi1, theta1)
                val p01 = spherePoint(phi0, theta1)

                push(v, p00[0] * 0.5f, p00[1] * 0.5f, p00[2] * 0.5f, p00[0], p00[1], p00[2])
                push(v, p10[0] * 0.5f, p10[1] * 0.5f, p10[2] * 0.5f, p10[0], p10[1], p10[2])
                push(v, p11[0] * 0.5f, p11[1] * 0.5f, p11[2] * 0.5f, p11[0], p11[1], p11[2])

                push(v, p00[0] * 0.5f, p00[1] * 0.5f, p00[2] * 0.5f, p00[0], p00[1], p00[2])
                push(v, p11[0] * 0.5f, p11[1] * 0.5f, p11[2] * 0.5f, p11[0], p11[1], p11[2])
                push(v, p01[0] * 0.5f, p01[1] * 0.5f, p01[2] * 0.5f, p01[0], p01[1], p01[2])
            }
        }
        return MeshData(v.toFloatArray(), v.size / 6)
    }

    fun createOctahedron(): MeshData {
        val v = ArrayList<Float>(8 * 3 * 6)
        val top = floatArrayOf(0f, 0.55f, 0f)
        val bot = floatArrayOf(0f, -0.55f, 0f)
        val ring = arrayOf(
            floatArrayOf(0.5f, 0f, 0f),
            floatArrayOf(0f, 0f, 0.5f),
            floatArrayOf(-0.5f, 0f, 0f),
            floatArrayOf(0f, 0f, -0.5f)
        )
        for (i in 0..3) {
            val a = ring[i]
            val b = ring[(i + 1) % 4]
            addTri(v, top, b, a)
            addTri(v, bot, a, b)
        }
        return MeshData(v.toFloatArray(), v.size / 6)
    }

    private fun spherePoint(phi: Double, theta: Double): FloatArray {
        val x = (cos(phi) * cos(theta)).toFloat()
        val y = sin(phi).toFloat()
        val z = (cos(phi) * sin(theta)).toFloat()
        return floatArrayOf(x, y, z)
    }

    private fun addQuad(
        v: MutableList<Float>,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float
    ) {
        push(v, x0, y0, z0, nx, ny, nz)
        push(v, x1, y1, z1, nx, ny, nz)
        push(v, x2, y2, z2, nx, ny, nz)

        push(v, x0, y0, z0, nx, ny, nz)
        push(v, x2, y2, z2, nx, ny, nz)
        push(v, x3, y3, z3, nx, ny, nz)
    }

    private fun addTri(v: MutableList<Float>, p0: FloatArray, p1: FloatArray, p2: FloatArray) {
        val ux = p1[0] - p0[0]
        val uy = p1[1] - p0[1]
        val uz = p1[2] - p0[2]
        val vx = p2[0] - p0[0]
        val vy = p2[1] - p0[1]
        val vz = p2[2] - p0[2]
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        nx /= len; ny /= len; nz /= len
        push(v, p0[0], p0[1], p0[2], nx, ny, nz)
        push(v, p1[0], p1[1], p1[2], nx, ny, nz)
        push(v, p2[0], p2[1], p2[2], nx, ny, nz)
    }

    private fun push(v: MutableList<Float>, x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float) {
        v.add(x); v.add(y); v.add(z)
        v.add(nx); v.add(ny); v.add(nz)
    }
}

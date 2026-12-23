package com.example.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Lightweight interleaved vertex buffer for OpenGL ES 2.0.
 * Layout per vertex (11 floats = 44 bytes):
 *   pos(3) + uv(2) + normal(3) + color(3)
 */
class Ps1Mesh(vertices: FloatArray) {
    val vertexCount: Int = vertices.size / FLOATS_PER_VERTEX
    val buffer: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    companion object {
        const val FLOATS_PER_VERTEX = 11
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

class Ps1MeshBuilder {
    private val data = ArrayList<Float>(1024)

    fun vertex(
        x: Float, y: Float, z: Float,
        u: Float, v: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float = 1f, g: Float = 1f, b: Float = 1f
    ) {
        data.add(x); data.add(y); data.add(z)
        data.add(u); data.add(v)
        data.add(nx); data.add(ny); data.add(nz)
        data.add(r); data.add(g); data.add(b)
    }

    /** Adds a quad given 4 CCW corners looking at its front face. */
    fun quad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        u0: Float, v0: Float, u1: Float, v1: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float = 1f, g: Float = 1f, b: Float = 1f
    ) {
        vertex(x0, y0, z0, u0, v1, nx, ny, nz, r, g, b)
        vertex(x1, y1, z1, u1, v1, nx, ny, nz, r, g, b)
        vertex(x2, y2, z2, u1, v0, nx, ny, nz, r, g, b)

        vertex(x0, y0, z0, u0, v1, nx, ny, nz, r, g, b)
        vertex(x2, y2, z2, u1, v0, nx, ny, nz, r, g, b)
        vertex(x3, y3, z3, u0, v0, nx, ny, nz, r, g, b)
    }

    /** Axis-aligned box with outward normals and tiled UV. */
    fun box(
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        uScale: Float = 1f, vScale: Float = 1f,
        r: Float = 1f, g: Float = 1f, b: Float = 1f
    ) {
        val sx = (maxX - minX) * uScale
        val sy = (maxY - minY) * vScale
        val sz = (maxZ - minZ) * uScale
        // Front (+Z)
        quad(minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0f, 0f, sx, sy, 0f, 0f, 1f, r, g, b)
        // Back (-Z)
        quad(maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0f, 0f, sx, sy, 0f, 0f, -1f, r, g, b)
        // Left (-X)
        quad(minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, 0f, 0f, sz, sy, -1f, 0f, 0f, r, g, b)
        // Right (+X)
        quad(maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 0f, 0f, sz, sy, 1f, 0f, 0f, r, g, b)
        // Top (+Y)
        quad(minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ, 0f, 0f, sx, sz, 0f, 1f, 0f, r, g, b)
        // Bottom (-Y)
        quad(minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, 0f, 0f, sx, sz, 0f, -1f, 0f, r, g, b)
    }

    fun build(): Ps1Mesh = Ps1Mesh(data.toFloatArray())
}

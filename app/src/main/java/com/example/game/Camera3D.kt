package com.example.game

import androidx.compose.ui.geometry.Offset
import kotlin.math.cos
import kotlin.math.sin

/**
 * True 3D perspective camera projecting world coordinates (x = east, y = south, z = up)
 * onto a 2D Compose Canvas with realistic tilted Hole.io pitch, distance fog, and frustum culling.
 */
class Camera3D {
    var targetX: Float = 1200f
    var targetY: Float = 1200f
    var distance: Float = 460f
    var pitchRad: Float = 0.86f // ~49 degrees down from horizontal — iconic Hole.io 3D angle!
    var fovFactor: Float = 1.05f
    var screenW: Float = 1080f
    var screenH: Float = 1920f
    var shakeX: Float = 0f
    var shakeY: Float = 0f

    private var camPosX = 1200f
    private var camPosY = 1500f
    private var camPosZ = 380f
    private var cosP = 1f
    private var sinP = 0f
    private var focalPx = 800f

    fun configure(
        targetX: Float,
        targetY: Float,
        distance: Float,
        pitchRad: Float,
        screenW: Float,
        screenH: Float,
        shakeX: Float = 0f,
        shakeY: Float = 0f
    ) {
        this.targetX = targetX
        this.targetY = targetY
        this.distance = distance
        this.pitchRad = pitchRad
        this.screenW = screenW
        this.screenH = screenH
        this.shakeX = shakeX
        this.shakeY = shakeY

        cosP = cos(pitchRad)
        sinP = sin(pitchRad)
        // Camera orbits behind (south = +Y) and above (+Z) looking toward target (north = -Y)
        camPosX = targetX
        camPosY = targetY + cosP * distance
        camPosZ = sinP * distance
        focalPx = screenW.coerceAtLeast(screenH * 0.56f) * fovFactor
    }

    /**
     * Projects a 3D world point (wx, wy, wz) to screen pixels.
     * Returns null if behind camera near plane.
     */
    fun project(wx: Float, wy: Float, wz: Float): ProjectedPoint? {
        val dx = wx - camPosX
        val dy = wy - camPosY
        val dz = wz - camPosZ

        // Camera forward vector is (0, -cosP, -sinP)
        val depth = -dy * cosP - dz * sinP
        if (depth < 24f) return null

        // Camera up vector is (0, -sinP, cosP)
        val up = -dy * sinP + dz * cosP
        val invD = focalPx / depth
        val sx = screenW * 0.5f + dx * invD + shakeX
        val sy = screenH * 0.52f - up * invD + shakeY
        return ProjectedPoint(sx, sy, depth, invD)
    }

    /**
     * Fast inline version writing into a reusable float array [sx, sy, depth, invD]
     * to avoid allocations inside 60fps Canvas loops.
     */
    fun projectInto(wx: Float, wy: Float, wz: Float, out: FloatArray): Boolean {
        val dx = wx - camPosX
        val dy = wy - camPosY
        val dz = wz - camPosZ
        val depth = -dy * cosP - dz * sinP
        if (depth < 24f) return false
        val up = -dy * sinP + dz * cosP
        val invD = focalPx / depth
        out[0] = screenW * 0.5f + dx * invD + shakeX
        out[1] = screenH * 0.52f - up * invD + shakeY
        out[2] = depth
        out[3] = invD
        return true
    }

    fun groundPoint(wx: Float, wy: Float): Offset? {
        val p = project(wx, wy, 0f) ?: return null
        return Offset(p.x, p.y)
    }

    fun fogFactor(depth: Float): Float {
        val start = distance * 1.15f
        val end = distance * 3.15f
        return ((depth - start) / (end - start)).coerceIn(0f, 0.72f)
    }
}

data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val depth: Float,
    val invD: Float
)

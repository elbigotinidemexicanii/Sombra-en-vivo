package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.GameSettings
import com.example.game.GameSimulation
import com.example.model.ShadowPhase
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/**
 * Retro PS1 OpenGL ES 2.0 renderer supporting:
 *  - Full-screen 1P view
 *  - True 3D side-by-side Split-Screen for 2P Local Co-op
 *  - Dynamic Performance Mode 60 FPS (scaled vertex jitter, optional dithering)
 *  - Zero per-frame heap allocations in onDrawFrame
 */
class HouseGlRenderer(
    private val simulation: GameSimulation,
    private val settingsProvider: () -> GameSettings,
    private val onFrameTick: (dt: Float, fps: Int) -> Unit
) : GLSurfaceView.Renderer {

    private var program = 0
    private val textures = Ps1Textures()

    // Shader uniform & attribute locations
    private var uMvp = 0
    private var uModel = 0
    private var uJitterScale = 0
    private var uTex = 0
    private var uCamPos = 0
    private var uAmbient = 0
    private var uEmissive = 0
    private var uAlpha = 0
    private var uPowerOn = 0
    private var uHallLightOn = 0
    private var uDitherOn = 0
    private var uFlicker = 0
    private var uHorrorTint = 0
    private var uDeskLampPos = 0
    private var uCrtLightPos = 0
    private var uHallLightPos = 0
    private var uHijaLightPos = 0
    private var uFlashPos1 = 0
    private var uFlashDir1 = 0
    private var uFlashOn1 = 0
    private var uFlashPower1 = 0
    private var uFlashPos2 = 0
    private var uFlashDir2 = 0
    private var uFlashOn2 = 0
    private var uFlashPower2 = 0

    private var aPos = 0
    private var aUv = 0
    private var aNormal = 0
    private var aColor = 0

    // Pre-built static meshes grouped by texture
    private lateinit var meshFloor: Ps1Mesh
    private lateinit var meshCeiling: Ps1Mesh
    private lateinit var meshWallEstudio: Ps1Mesh
    private lateinit var meshWallHall: Ps1Mesh
    private lateinit var meshWallHija: Ps1Mesh
    private lateinit var meshFurnitureWood: Ps1Mesh
    private lateinit var meshCrtScreen: Ps1Mesh
    private lateinit var meshRug: Ps1Mesh
    private lateinit var meshBedQuilt: Ps1Mesh
    private lateinit var meshWindows: Ps1Mesh
    private lateinit var meshBreaker: Ps1Mesh
    private lateinit var meshPaintings: Ps1Mesh
    private lateinit var meshBookshelf: Ps1Mesh
    private lateinit var meshHijaBody: Ps1Mesh
    private lateinit var meshDoor: Ps1Mesh
    private lateinit var meshUnitCube: Ps1Mesh
    private lateinit var meshAmberCube: Ps1Mesh
    private lateinit var meshCrimsonCube: Ps1Mesh
    private lateinit var meshEmeraldCube: Ps1Mesh
    private lateinit var meshWallQuad: Ps1Mesh
    private lateinit var meshArmQuad: Ps1Mesh

    // Pre-allocated matrices & scratch arrays (zero GC inside render loop)
    private val viewMat = FloatArray(16)
    private val projMat = FloatArray(16)
    private val vpMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private val dir1 = FloatArray(3)
    private val dir2 = FloatArray(3)

    private var surfaceW = 1280
    private var surfaceH = 720
    private var lastFrameNs = 0L
    private var fpsTimer = 0f
    private var fpsCount = 0
    private var currentFps = 60
    private var animTime = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.035f, 0.04f, 0.065f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = Ps1Shaders.linkProgram(Ps1Shaders.VERTEX_SHADER, Ps1Shaders.FRAGMENT_SHADER)
        GLES20.glUseProgram(program)
        bindLocations()
        textures.createAll()
        buildMeshes()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceW = width.coerceAtLeast(1)
        surfaceH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, surfaceW, surfaceH)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val rawDt = if (lastFrameNs == 0L) 0.016f else (now - lastFrameNs) / 1_000_000_000f
        lastFrameNs = now
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        animTime += dt

        fpsTimer += dt
        fpsCount++
        if (fpsTimer >= 0.5f) {
            currentFps = (fpsCount / fpsTimer).toInt().coerceIn(1, 120)
            fpsCount = 0
            fpsTimer = 0f
        }

        onFrameTick(dt, currentFps)

        val settings = settingsProvider()
        GLES20.glUseProgram(program)

        // Update shared lighting uniforms
        val flicker = if (!simulation.powerOn) 0.0f
        else if (simulation.horrorIntensity > 0.45f) {
            val f = sin(animTime * 27f) * sin(animTime * 9.3f)
            if (f > 0.72f) 0.52f else 1.0f
        } else 1.0f

        GLES20.glUniform1i(uTex, 0)
        GLES20.glUniform1f(uPowerOn, if (simulation.powerOn) 1f else 0f)
        GLES20.glUniform1f(uHallLightOn, if (simulation.hallLightOn) 1f else 0f)
        GLES20.glUniform1f(uDitherOn, if (settings.crtScanlines) 1f else 0f)
        GLES20.glUniform1f(uFlicker, flicker)
        GLES20.glUniform1f(uHorrorTint, simulation.horrorIntensity)

        val jitter = when {
            !settings.ps1VertexJitter -> 0f
            settings.performanceMode60Fps -> 110f
            else -> 150f
        }
        GLES20.glUniform1f(uJitterScale, jitter)

        val ambient = if (simulation.powerOn) 0.24f else 0.12f
        GLES20.glUniform3f(uAmbient, ambient, ambient * 1.03f, ambient * 1.22f)

        GLES20.glUniform3f(uDeskLampPos, HouseLayout.DESK_LAMP_POS.x, HouseLayout.DESK_LAMP_POS.y, HouseLayout.DESK_LAMP_POS.z)
        GLES20.glUniform3f(uCrtLightPos, HouseLayout.CRT_LIGHT_POS.x, HouseLayout.CRT_LIGHT_POS.y, HouseLayout.CRT_LIGHT_POS.z)
        GLES20.glUniform3f(uHallLightPos, HouseLayout.HALL_LIGHT_POS.x, HouseLayout.HALL_LIGHT_POS.y, HouseLayout.HALL_LIGHT_POS.z)
        GLES20.glUniform3f(uHijaLightPos, HouseLayout.HIJA_NIGHTLIGHT_POS.x, HouseLayout.HIJA_NIGHTLIGHT_POS.y, HouseLayout.HIJA_NIGHTLIGHT_POS.z)

        val p1 = simulation.player1
        val p2 = simulation.player2
        computeForward(p1.yaw, p1.pitch, dir1)
        computeForward(p2.yaw, p2.pitch, dir2)

        val flashPow1 = 1f + simulation.ringLightLevel * 0.22f
        GLES20.glUniform3f(uFlashPos1, p1.x, p1.y, p1.z)
        GLES20.glUniform3f(uFlashDir1, dir1[0], dir1[1], dir1[2])
        GLES20.glUniform1f(uFlashOn1, if (p1.flashlightOn && p1.flashlightBattery > 0.5f) 1f else 0f)
        GLES20.glUniform1f(uFlashPower1, flashPow1)

        GLES20.glUniform3f(uFlashPos2, p2.x, p2.y, p2.z)
        GLES20.glUniform3f(uFlashDir2, dir2[0], dir2[1], dir2[2])
        GLES20.glUniform1f(uFlashOn2, if (simulation.coopMode && p2.flashlightOn && p2.flashlightBattery > 0.5f) 1f else 0f)
        GLES20.glUniform1f(uFlashPower2, flashPow1 * 0.95f)

        GLES20.glEnable(GLES20.GL_SCISSOR_TEST)
        if (simulation.coopMode) {
            val halfW = surfaceW / 2
            // Player 1 (Left Half)
            renderViewport(0, 0, halfW, surfaceH, p1.x, p1.y, p1.z, p1.yaw, p1.pitch, p1.bobTime, drawP1Avatar = false, drawP2Avatar = true)
            // Player 2 (Right Half)
            renderViewport(halfW, 0, surfaceW - halfW, surfaceH, p2.x, p2.y, p2.z, p2.yaw, p2.pitch, p2.bobTime, drawP1Avatar = true, drawP2Avatar = false)
        } else {
            renderViewport(0, 0, surfaceW, surfaceH, p1.x, p1.y, p1.z, p1.yaw, p1.pitch, p1.bobTime, drawP1Avatar = false, drawP2Avatar = false)
        }
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST)
    }

    private fun renderViewport(
        vx: Int, vy: Int, vw: Int, vh: Int,
        camX: Float, camY: Float, camZ: Float,
        yaw: Float, pitch: Float, bobTime: Float,
        drawP1Avatar: Boolean, drawP2Avatar: Boolean
    ) {
        GLES20.glViewport(vx, vy, vw, vh)
        GLES20.glScissor(vx, vy, vw, vh)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val bobY = sin(bobTime) * 0.032f
        val eyeY = camY + bobY
        val aspect = vw.toFloat() / vh.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMat, 0, 68f, aspect, 0.1f, 28f)

        val fx = sin(yaw) * cos(pitch)
        val fy = sin(pitch)
        val fz = -cos(yaw) * cos(pitch)
        Matrix.setLookAtM(viewMat, 0, camX, eyeY, camZ, camX + fx, eyeY + fy, camZ + fz, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

        GLES20.glUniform3f(uCamPos, camX, eyeY, camZ)
        GLES20.glUniform1f(uAlpha, 1f)
        GLES20.glUniform1f(uEmissive, 0f)

        Matrix.setIdentityM(modelMat, 0)
        drawStatic(meshFloor, textures.floorWood)
        drawStatic(meshCeiling, textures.ceilingPlaster)
        drawStatic(meshWallEstudio, textures.wallpaperEstudio)
        drawStatic(meshWallHall, textures.wallpaperHall)
        drawStatic(meshWallHija, textures.wallpaperHija)
        drawStatic(meshFurnitureWood, textures.darkWood)
        drawStatic(meshRug, textures.hallwayRug)
        drawStatic(meshBedQuilt, textures.bedQuilt)
        drawStatic(meshBreaker, textures.breakerBox)
        drawStatic(meshPaintings, textures.painting)
        drawStatic(meshBookshelf, textures.bookshelf)

        // Glowing elements (CRT screen, moonlight windows, lamp bulbs, breaker LED)
        GLES20.glUniform1f(uEmissive, if (simulation.powerOn) 0.92f else 0.18f)
        drawStatic(meshCrtScreen, textures.crtLiveScreen)
        GLES20.glUniform1f(uEmissive, 0.72f)
        drawStatic(meshWindows, textures.windowMoon)

        // Desk lamp shade glow (warm tungsten amber)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, -2.90f, 1.07f, 3.55f)
        Matrix.scaleM(modelMat, 0, 0.22f, 0.16f, 0.22f)
        GLES20.glUniform1f(uEmissive, if (simulation.powerOn) 0.95f else 0.15f)
        drawDynamic(meshAmberCube, textures.whiteEmissive)

        // Ring light halo on PC desk
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, -2.66f, 1.38f, 4.72f)
        Matrix.scaleM(modelMat, 0, 0.08f, 0.26f, 0.26f)
        GLES20.glUniform1f(uEmissive, if (simulation.isStreaming && simulation.powerOn) 0.9f else 0.2f)
        drawDynamic(meshUnitCube, textures.crtLiveScreen)

        // Hija nightlight warm amber cube
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, -0.35f, 0.79f, -7.15f)
        Matrix.scaleM(modelMat, 0, 0.15f, 0.20f, 0.15f)
        GLES20.glUniform1f(uEmissive, if (simulation.powerOn) 0.85f else 0.45f)
        drawDynamic(meshAmberCube, textures.whiteEmissive)

        // Breaker status LED (emerald ON, flashing crimson during blackout!)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, -1.03f, 1.56f, 0.10f)
        Matrix.scaleM(modelMat, 0, 0.05f, 0.08f, 0.08f)
        GLES20.glUniform1f(uEmissive, 1.0f)
        if (!simulation.powerOn) {
            if (sin(animTime * 9f) > 0f) drawDynamic(meshCrimsonCube, textures.whiteEmissive)
        } else {
            drawDynamic(meshEmeraldCube, textures.whiteEmissive)
        }

        // Animated hinged door to Hija's room
        GLES20.glUniform1f(uEmissive, 0f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, -0.65f, 0f, -3.20f)
        val doorDeg = simulation.doorAngleRatio * 82f
        Matrix.rotateM(modelMat, 0, -doorDeg, 0f, 1f, 0f)
        drawDynamic(meshDoor, textures.doorPanel)

        // Animated low-poly Hija in bed (breathes when calm, trembles when scared!)
        Matrix.setIdentityM(modelMat, 0)
        val fear = (1f - simulation.hijaCalm / 100f).coerceIn(0f, 1f)
        val breathe = sin(animTime * (2.1f + fear * 8f)) * (0.015f + fear * 0.02f)
        val sitUp = if (fear > 0.35f) (fear - 0.35f) * 0.35f else 0f
        Matrix.translateM(modelMat, 0, -1.85f, 0.72f + breathe + sitUp, -6.55f)
        Matrix.scaleM(modelMat, 0, 0.55f, 0.55f + sitUp * 0.6f, 0.55f)
        drawDynamic(meshHijaBody, textures.plushAndPajama)

        // Co-op partner avatars
        if (drawP1Avatar) {
            drawPlayerAvatar(simulation.player1.x, simulation.player1.z, simulation.player1.yaw, textures.plushAndPajama)
        }
        if (drawP2Avatar) {
            drawPlayerAvatar(simulation.player2.x, simulation.player2.z, simulation.player2.yaw, textures.crtLiveScreen)
        }

        // Render wall-clinging Shadows (La Sombra) with alpha blending and reaching arms!
        GLES20.glDepthMask(false)
        GLES20.glUniform1f(uEmissive, 0.35f)
        for (shadow in simulation.shadows) {
            if (shadow.phase == ShadowPhase.INACTIVE || shadow.spotIndex !in HouseLayout.SHADOW_SPOTS.indices) continue
            val spot = HouseLayout.SHADOW_SPOTS[shadow.spotIndex]
            val sway = sin(animTime * 2.8f + shadow.swayPhase) * 0.06f
            val alpha = (shadow.intensity * (1f - shadow.banishProgress * 0.75f)).coerceIn(0.08f, 0.98f)
            val heightScale = 1.85f + shadow.intensity * 0.48f

            GLES20.glUniform1f(uAlpha, alpha)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, spot.x + spot.normalX * 0.03f, 0.05f + heightScale * 0.5f, spot.z + spot.normalZ * 0.03f)
            val rotY = when {
                spot.normalX > 0.5f -> 90f
                spot.normalX < -0.5f -> -90f
                spot.normalZ < -0.5f -> 180f
                else -> 0f
            }
            Matrix.rotateM(modelMat, 0, rotY, 0f, 1f, 0f)
            Matrix.translateM(modelMat, 0, sway, 0f, 0f)
            Matrix.scaleM(modelMat, 0, 1.05f + shadow.intensity * 0.25f, heightScale, 1f)
            drawDynamic(meshWallQuad, textures.shadowWall)

            // Left & right reaching shadow arms
            val armSpread = 0.52f + shadow.intensity * 0.45f
            val armLift = sin(animTime * 3.9f + shadow.swayPhase) * 14f
            // Left arm
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, spot.x + spot.normalX * 0.045f, 1.35f, spot.z + spot.normalZ * 0.045f)
            Matrix.rotateM(modelMat, 0, rotY, 0f, 1f, 0f)
            Matrix.translateM(modelMat, 0, -armSpread * 0.65f, 0f, 0f)
            Matrix.rotateM(modelMat, 0, armLift, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, armSpread, 0.42f, 1f)
            drawDynamic(meshArmQuad, textures.shadowArms)
            // Right arm (mirrored)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, spot.x + spot.normalX * 0.045f, 1.35f, spot.z + spot.normalZ * 0.045f)
            Matrix.rotateM(modelMat, 0, rotY, 0f, 1f, 0f)
            Matrix.translateM(modelMat, 0, armSpread * 0.65f, 0f, 0f)
            Matrix.rotateM(modelMat, 0, 180f - armLift, 0f, 0f, 1f)
            Matrix.scaleM(modelMat, 0, armSpread, 0.42f, 1f)
            drawDynamic(meshArmQuad, textures.shadowArms)
        }
        GLES20.glDepthMask(true)
        GLES20.glUniform1f(uAlpha, 1f)
    }

    private fun drawPlayerAvatar(x: Float, z: Float, yaw: Float, texId: Int) {
        GLES20.glUniform1f(uEmissive, 0.1f)
        // Torso
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, 0.85f, z)
        Matrix.rotateM(modelMat, 0, -Math.toDegrees(yaw.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, 0.36f, 0.85f, 0.24f)
        drawDynamic(meshUnitCube, texId)
        // Head
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, 1.48f, z)
        Matrix.rotateM(modelMat, 0, -Math.toDegrees(yaw.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, 0.26f, 0.26f, 0.26f)
        drawDynamic(meshUnitCube, textures.whiteEmissive)
    }

    private fun drawStatic(mesh: Ps1Mesh, texId: Int) {
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        drawMesh(mesh, texId)
    }

    private fun drawDynamic(mesh: Ps1Mesh, texId: Int) {
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        drawMesh(mesh, texId)
    }

    private fun drawMesh(mesh: Ps1Mesh, texId: Int) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMat, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)

        val buf = mesh.buffer
        buf.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, Ps1Mesh.STRIDE_BYTES, buf)
        GLES20.glEnableVertexAttribArray(aPos)

        buf.position(3)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, Ps1Mesh.STRIDE_BYTES, buf)
        GLES20.glEnableVertexAttribArray(aUv)

        buf.position(5)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, Ps1Mesh.STRIDE_BYTES, buf)
        GLES20.glEnableVertexAttribArray(aNormal)

        buf.position(8)
        GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, Ps1Mesh.STRIDE_BYTES, buf)
        GLES20.glEnableVertexAttribArray(aColor)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun computeForward(yaw: Float, pitch: Float, out: FloatArray) {
        val cp = cos(pitch)
        out[0] = sin(yaw) * cp
        out[1] = sin(pitch)
        out[2] = -cos(yaw) * cp
    }

    private fun bindLocations() {
        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
        uModel = GLES20.glGetUniformLocation(program, "uModel")
        uJitterScale = GLES20.glGetUniformLocation(program, "uJitterScale")
        uTex = GLES20.glGetUniformLocation(program, "uTex")
        uCamPos = GLES20.glGetUniformLocation(program, "uCamPos")
        uAmbient = GLES20.glGetUniformLocation(program, "uAmbient")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
        uPowerOn = GLES20.glGetUniformLocation(program, "uPowerOn")
        uHallLightOn = GLES20.glGetUniformLocation(program, "uHallLightOn")
        uDitherOn = GLES20.glGetUniformLocation(program, "uDitherOn")
        uFlicker = GLES20.glGetUniformLocation(program, "uFlicker")
        uHorrorTint = GLES20.glGetUniformLocation(program, "uHorrorTint")
        uDeskLampPos = GLES20.glGetUniformLocation(program, "uDeskLampPos")
        uCrtLightPos = GLES20.glGetUniformLocation(program, "uCrtLightPos")
        uHallLightPos = GLES20.glGetUniformLocation(program, "uHallLightPos")
        uHijaLightPos = GLES20.glGetUniformLocation(program, "uHijaLightPos")
        uFlashPos1 = GLES20.glGetUniformLocation(program, "uFlashPos1")
        uFlashDir1 = GLES20.glGetUniformLocation(program, "uFlashDir1")
        uFlashOn1 = GLES20.glGetUniformLocation(program, "uFlashOn1")
        uFlashPower1 = GLES20.glGetUniformLocation(program, "uFlashPower1")
        uFlashPos2 = GLES20.glGetUniformLocation(program, "uFlashPos2")
        uFlashDir2 = GLES20.glGetUniformLocation(program, "uFlashDir2")
        uFlashOn2 = GLES20.glGetUniformLocation(program, "uFlashOn2")
        uFlashPower2 = GLES20.glGetUniformLocation(program, "uFlashPower2")

        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aUv = GLES20.glGetAttribLocation(program, "aUv")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        aColor = GLES20.glGetAttribLocation(program, "aColor")
    }

    private fun buildMeshes() {
        val h = HouseLayout.CEILING_H

        // Floors
        meshFloor = Ps1MeshBuilder().apply {
            quad(-3.4f, 0f, 7.0f, 3.4f, 0f, 7.0f, 3.4f, 0f, 2.0f, -3.4f, 0f, 2.0f, 0f, 0f, 4f, 3f, 0f, 1f, 0f)
            quad(-1.15f, 0f, 2.0f, 1.15f, 0f, 2.0f, 1.15f, 0f, -3.2f, -1.15f, 0f, -3.2f, 0f, 0f, 1.5f, 3.2f, 0f, 1f, 0f)
            quad(-3.0f, 0f, -3.2f, 3.0f, 0f, -3.2f, 3.0f, 0f, -8.0f, -3.0f, 0f, -8.0f, 0f, 0f, 3.5f, 3f, 0f, 1f, 0f)
        }.build()

        // Ceilings (CCW facing -Y)
        meshCeiling = Ps1MeshBuilder().apply {
            quad(-3.4f, h, 2.0f, 3.4f, h, 2.0f, 3.4f, h, 7.0f, -3.4f, h, 7.0f, 0f, 0f, 4f, 3f, 0f, -1f, 0f)
            quad(-1.15f, h, -3.2f, 1.15f, h, -3.2f, 1.15f, h, 2.0f, -1.15f, h, 2.0f, 0f, 0f, 1.5f, 3f, 0f, -1f, 0f)
            quad(-3.0f, h, -8.0f, 3.0f, h, -8.0f, 3.0f, h, -3.2f, -3.0f, h, -3.2f, 0f, 0f, 3.5f, 3f, 0f, -1f, 0f)
        }.build()

        // Estudio walls (with doorway opening x[-0.78, 0.78] at z=2.0)
        meshWallEstudio = Ps1MeshBuilder().apply {
            // South wall (z=7.0, facing -Z)
            quad(3.4f, 0f, 7.0f, -3.4f, 0f, 7.0f, -3.4f, h, 7.0f, 3.4f, h, 7.0f, 0f, 0f, 4f, 2f, 0f, 0f, -1f)
            // West wall (x=-3.4, facing +X)
            quad(-3.4f, 0f, 2.0f, -3.4f, 0f, 7.0f, -3.4f, h, 7.0f, -3.4f, h, 2.0f, 0f, 0f, 3f, 2f, 1f, 0f, 0f)
            // East wall (x=3.4, facing -X)
            quad(3.4f, 0f, 7.0f, 3.4f, 0f, 2.0f, 3.4f, h, 2.0f, 3.4f, h, 7.0f, 0f, 0f, 3f, 2f, -1f, 0f, 0f)
            // North wall segments around doorway (z=2.0, facing +Z)
            quad(-3.4f, 0f, 2.0f, -0.78f, 0f, 2.0f, -0.78f, h, 2.0f, -3.4f, h, 2.0f, 0f, 0f, 1.8f, 2f, 0f, 0f, 1f)
            quad(0.78f, 0f, 2.0f, 3.4f, 0f, 2.0f, 3.4f, h, 2.0f, 0.78f, h, 2.0f, 0f, 0f, 1.8f, 2f, 0f, 0f, 1f)
            quad(-0.78f, 2.15f, 2.0f, 0.78f, 2.15f, 2.0f, 0.78f, h, 2.0f, -0.78f, h, 2.0f, 0f, 0f, 1f, 0.5f, 0f, 0f, 1f)
        }.build()

        // Hallway walls (x[-1.15, 1.15], z[-3.2, 2.0])
        meshWallHall = Ps1MeshBuilder().apply {
            // West wall (x=-1.15, facing +X)
            quad(-1.15f, 0f, -3.2f, -1.15f, 0f, 2.0f, -1.15f, h, 2.0f, -1.15f, h, -3.2f, 0f, 0f, 3.5f, 2f, 1f, 0f, 0f)
            // East wall (x=1.15, facing -X)
            quad(1.15f, 0f, 2.0f, 1.15f, 0f, -3.2f, 1.15f, h, -3.2f, 1.15f, h, 2.0f, 0f, 0f, 3.5f, 2f, -1f, 0f, 0f)
            // South wall cheeks around doorway
            quad(-1.15f, 0f, 2.0f, -0.78f, 0f, 2.0f, -0.78f, h, 2.0f, -1.15f, h, 2.0f, 0f, 0f, 0.3f, 2f, 0f, 0f, -1f)
            quad(0.78f, 0f, 2.0f, 1.15f, 0f, 2.0f, 1.15f, h, 2.0f, 0.78f, h, 2.0f, 0f, 0f, 0.3f, 2f, 0f, 0f, -1f)
            // North wall cheeks around Hija door (z=-3.2, x[-0.65, 0.65], facing +Z)
            quad(-1.15f, 0f, -3.2f, -0.65f, 0f, -3.2f, -0.65f, h, -3.2f, -1.15f, h, -3.2f, 0f, 0f, 0.4f, 2f, 0f, 0f, 1f)
            quad(0.65f, 0f, -3.2f, 1.15f, 0f, -3.2f, 1.15f, h, -3.2f, 0.65f, h, -3.2f, 0f, 0f, 0.4f, 2f, 0f, 0f, 1f)
            quad(-0.65f, 2.12f, -3.2f, 0.65f, 2.12f, -3.2f, 0.65f, h, -3.2f, -0.65f, h, -3.2f, 0f, 0f, 1f, 0.5f, 0f, 0f, 1f)
        }.build()

        // Hija bedroom walls (x[-3.0, 3.0], z[-8.0, -3.2])
        meshWallHija = Ps1MeshBuilder().apply {
            // North wall (z=-8.0, facing +Z)
            quad(-3.0f, 0f, -8.0f, 3.0f, 0f, -8.0f, 3.0f, h, -8.0f, -3.0f, h, -8.0f, 0f, 0f, 3.5f, 2f, 0f, 0f, 1f)
            // West wall (x=-3.0, facing +X)
            quad(-3.0f, 0f, -8.0f, -3.0f, 0f, -3.2f, -3.0f, h, -3.2f, -3.0f, h, -8.0f, 0f, 0f, 3f, 2f, 1f, 0f, 0f)
            // East wall (x=3.0, facing -X)
            quad(3.0f, 0f, -3.2f, 3.0f, 0f, -8.0f, 3.0f, h, -8.0f, 3.0f, h, -3.2f, 0f, 0f, 3f, 2f, -1f, 0f, 0f)
            // South wall around doorway (z=-3.2, facing -Z)
            quad(-0.65f, 0f, -3.2f, -3.0f, 0f, -3.2f, -3.0f, h, -3.2f, -0.65f, h, -3.2f, 0f, 0f, 1.5f, 2f, 0f, 0f, -1f)
            quad(3.0f, 0f, -3.2f, 0.65f, 0f, -3.2f, 0.65f, h, -3.2f, 3.0f, h, -3.2f, 0f, 0f, 1.5f, 2f, 0f, 0f, -1f)
            quad(-0.65f, 2.12f, -3.2f, 0.65f, 2.12f, -3.2f, 0.65f, h, -3.2f, -0.65f, h, -3.2f, 0f, 0f, 1f, 0.5f, 0f, 0f, -1f)
        }.build()

        // Furniture (desk, monitor casing, chair, nightstand, bed frame, closet, doorframes)
        meshFurnitureWood = Ps1MeshBuilder().apply {
            // PC Desk top & legs
            box(-3.32f, 0.74f, 3.22f, -2.22f, 0.80f, 5.38f)
            box(-3.26f, 0f, 3.28f, -3.14f, 0.74f, 3.40f)
            box(-2.36f, 0f, 3.28f, -2.24f, 0.74f, 3.40f)
            box(-3.26f, 0f, 5.20f, -3.14f, 0.74f, 5.32f)
            box(-2.36f, 0f, 5.20f, -2.24f, 0.74f, 5.32f)
            // CRT Monitor retro chassis
            box(-3.16f, 0.82f, 3.92f, -2.66f, 1.38f, 4.68f, r = 0.76f, g = 0.76f, b = 0.78f)
            // Keyboard
            box(-2.55f, 0.80f, 3.98f, -2.32f, 0.84f, 4.60f, r = 0.70f, g = 0.70f, b = 0.72f)
            // PC Tower
            box(-3.18f, 0.0f, 4.82f, -2.62f, 0.64f, 5.14f, r = 0.62f, g = 0.62f, b = 0.66f)
            // Desk Chair
            box(-1.95f, 0.44f, 4.02f, -1.48f, 0.50f, 4.58f, r = 0.55f, g = 0.42f, b = 0.42f)
            box(-1.54f, 0.50f, 4.04f, -1.46f, 1.02f, 4.56f, r = 0.55f, g = 0.42f, b = 0.42f)
            box(-1.76f, 0f, 4.24f, -1.66f, 0.44f, 4.36f, r = 0.45f, g = 0.45f, b = 0.48f)
            // Hallway door frames
            box(-0.84f, 0f, 1.94f, -0.76f, 2.18f, 2.06f)
            box(0.76f, 0f, 1.94f, 0.84f, 2.18f, 2.06f)
            box(-0.71f, 0f, -3.26f, -0.63f, 2.16f, -3.14f)
            box(0.63f, 0f, -3.26f, 0.71f, 2.16f, -3.14f)
            // Hija Bed frame + headboard
            box(-2.90f, 0f, -7.80f, -0.92f, 0.36f, -5.55f)
            box(-2.92f, 0f, -7.88f, -0.90f, 1.05f, -7.72f)
            // Nightstand
            box(-0.72f, 0f, -7.58f, -0.05f, 0.68f, -6.88f)
            // Closet in Hija room
            box(2.38f, 0f, -6.18f, 2.98f, 2.25f, -4.48f)
            // Plush teddy bear silhouette on nightstand edge
            box(-0.56f, 0.68f, -7.08f, -0.36f, 0.90f, -6.92f, r = 0.86f, g = 0.64f, b = 0.46f)
            box(-0.53f, 0.90f, -7.06f, -0.39f, 1.04f, -6.94f, r = 0.90f, g = 0.68f, b = 0.50f)
        }.build()

        // Glowing CRT live screen face facing +X toward Teru
        meshCrtScreen = Ps1MeshBuilder().apply {
            quad(-2.64f, 0.88f, 4.62f, -2.64f, 0.88f, 3.98f, -2.64f, 1.32f, 3.98f, -2.64f, 1.32f, 4.62f, 0f, 0f, 1f, 1f, 1f, 0f, 0f)
        }.build()

        // Rug down center of hallway
        meshRug = Ps1MeshBuilder().apply {
            quad(-0.62f, 0.015f, 1.75f, 0.62f, 0.015f, 1.75f, 0.62f, 0.015f, -2.85f, -0.62f, 0.015f, -2.85f, 0f, 0f, 1f, 3f, 0f, 1f, 0f)
        }.build()

        // Hija bed mattress & quilt
        meshBedQuilt = Ps1MeshBuilder().apply {
            box(-2.86f, 0.36f, -7.70f, -0.96f, 0.62f, -5.60f)
            // Pillow
            box(-2.55f, 0.62f, -7.62f, -1.25f, 0.78f, -7.12f, r = 1.0f, g = 0.96f, b = 0.96f)
        }.build()

        // Moonlight windows
        meshWindows = Ps1MeshBuilder().apply {
            // Estudio south window
            quad(1.1f, 0.95f, 6.96f, -0.5f, 0.95f, 6.96f, -0.5f, 2.25f, 6.96f, 1.1f, 2.25f, 6.96f, 0f, 0f, 1f, 1f, 0f, 0f, -1f)
            // Hija north window
            quad(0.05f, 0.95f, -7.96f, 1.85f, 0.95f, -7.96f, 1.85f, 2.25f, -7.96f, 0.05f, 2.25f, -7.96f, 0f, 0f, 1f, 1f, 0f, 0f, 1f)
        }.build()

        // Breaker box on West hallway wall
        meshBreaker = Ps1MeshBuilder().apply {
            quad(-1.12f, 1.02f, -0.18f, -1.12f, 1.02f, 0.38f, -1.12f, 1.62f, 0.38f, -1.12f, 1.62f, -0.18f, 0f, 0f, 1f, 1f, 1f, 0f, 0f)
        }.build()

        // Crooked creepy paintings on hallway walls
        meshPaintings = Ps1MeshBuilder().apply {
            quad(1.13f, 1.25f, 0.5f, 1.13f, 1.25f, -0.35f, 1.13f, 2.02f, -0.35f, 1.13f, 2.02f, 0.5f, 0f, 0f, 1f, 1f, -1f, 0f, 0f)
            quad(-1.13f, 1.32f, -1.35f, -1.13f, 1.32f, -0.65f, -1.13f, 1.98f, -0.65f, -1.13f, 1.98f, -1.35f, 0f, 0f, 1f, 1f, 1f, 0f, 0f)
        }.build()

        // Bookshelf in Estudio
        meshBookshelf = Ps1MeshBuilder().apply {
            box(2.88f, 0f, 4.38f, 3.38f, 2.15f, 6.22f)
        }.build()

        // Low-poly Hija resting silhouette
        meshHijaBody = Ps1MeshBuilder().apply {
            // Body under blanket
            box(-0.34f, -0.18f, -0.58f, 0.34f, 0.22f, 0.45f)
            // Head
            box(-0.24f, 0.08f, -0.82f, 0.24f, 0.54f, -0.36f, r = 0.96f, g = 0.84f, b = 0.78f)
            // Dark hair cap
            box(-0.26f, 0.26f, -0.86f, 0.26f, 0.58f, -0.38f, r = 0.16f, g = 0.12f, b = 0.14f)
        }.build()

        // Door anchored at hinge (x=0, z=0) extending +X width 1.3m
        meshDoor = Ps1MeshBuilder().apply {
            box(0f, 0f, -0.05f, 1.30f, 2.12f, 0.05f)
        }.build()

        // Reusable unit cube centered at origin + tinted emissive variants
        meshUnitCube = Ps1MeshBuilder().apply {
            box(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f)
        }.build()
        meshAmberCube = Ps1MeshBuilder().apply {
            box(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, r = 1.0f, g = 0.72f, b = 0.30f)
        }.build()
        meshCrimsonCube = Ps1MeshBuilder().apply {
            box(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, r = 0.96f, g = 0.22f, b = 0.26f)
        }.build()
        meshEmeraldCube = Ps1MeshBuilder().apply {
            box(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, r = 0.32f, g = 0.92f, b = 0.45f)
        }.build()

        // Wall shadow quad facing +Z (single-sided or front)
        meshWallQuad = Ps1MeshBuilder().apply {
            quad(-0.5f, -0.5f, 0f, 0.5f, -0.5f, 0f, 0.5f, 0.5f, 0f, -0.5f, 0.5f, 0f, 0f, 0f, 1f, 1f, 0f, 0f, 1f)
            quad(0.5f, -0.5f, 0f, -0.5f, -0.5f, 0f, -0.5f, 0.5f, 0f, 0.5f, 0.5f, 0f, 0f, 0f, 1f, 1f, 0f, 0f, -1f)
        }.build()

        meshArmQuad = Ps1MeshBuilder().apply {
            quad(-0.5f, -0.5f, 0f, 0.5f, -0.5f, 0f, 0.5f, 0.5f, 0f, -0.5f, 0.5f, 0f, 0f, 0f, 1f, 1f, 0f, 0f, 1f)
        }.build()
    }
}

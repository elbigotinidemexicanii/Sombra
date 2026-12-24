package com.example.engine3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.core.LuisState
import com.example.core.MonsterState
import com.example.core.SceneRenderState
import com.example.core.StoryFrame
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class SombraGLRenderer(
    private val scene: SceneRenderState,
    private val storyFrames: List<StoryFrame>,
) : GLSurfaceView.Renderer {

    private var litProgram = 0
    private var particleProgram = 0
    private val textures = ProceduralTextures()
    private lateinit var particles: ParticleSystem3D

    // Meshes
    private lateinit var box: GpuMesh
    private lateinit var floorBox: GpuMesh
    private lateinit var wallQuad: GpuMesh
    private lateinit var sphere: GpuMesh
    private lateinit var lampShade: GpuMesh
    private lateinit var cylinder: GpuMesh
    private lateinit var rippleRing: GpuMesh

    // Uniform/Attrib locations
    private var uMVP = 0
    private var uModel = 0
    private var uNormal = 0
    private var uTex = 0
    private var uBaseColor = 0
    private var uEmissive = 0
    private var uAmbient = 0
    private var uSky = 0
    private var uSunDir = 0
    private var uSunColor = 0
    private var uLampPos = 0
    private var uLampColor = 0
    private var uLampInt = 0
    private var uHallPos = 0
    private var uHallColor = 0
    private var uHallInt = 0
    private var uShPos = 0
    private var uShColor = 0
    private var uShInt = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uCamPos = 0
    private var uRim = 0
    private var uAlpha = 0
    private var uHighQ = 0
    private var aPos = 0
    private var aNorm = 0
    private var aUv = 0

    // Matrices & scratch buffers (zero allocation per frame)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(9)

    private val tmpAmbient = FloatArray(3)
    private val tmpSky = FloatArray(3)
    private val tmpSun = FloatArray(3)
    private val tmpFog = FloatArray(3)

    private var surfaceWidth = 1280
    private var surfaceHeight = 720
    private var lastFrameNs = 0L
    private var animTime = 0f

    // Color ramp anchors (10 PM night -> 3 AM eclipse -> 6 AM dawn -> 12 PM day -> 8 PM golden dusk)
    private val ambNight = floatArrayOf(0.11f, 0.14f, 0.24f)
    private val ambMid = floatArrayOf(0.07f, 0.08f, 0.16f)
    private val ambDawn = floatArrayOf(0.32f, 0.23f, 0.24f)
    private val ambDay = floatArrayOf(0.54f, 0.56f, 0.58f)
    private val ambDusk = floatArrayOf(0.38f, 0.24f, 0.18f)

    private val skyNight = floatArrayOf(0.18f, 0.24f, 0.42f)
    private val skyMid = floatArrayOf(0.10f, 0.13f, 0.28f)
    private val skyDawn = floatArrayOf(0.55f, 0.36f, 0.32f)
    private val skyDay = floatArrayOf(0.76f, 0.82f, 0.90f)
    private val skyDusk = floatArrayOf(0.72f, 0.40f, 0.24f)

    private val sunNight = floatArrayOf(0.24f, 0.34f, 0.62f)
    private val sunDay = floatArrayOf(1.10f, 0.98f, 0.80f)
    private val sunDusk = floatArrayOf(1.15f, 0.62f, 0.32f)

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.04f, 0.045f, 0.075f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        litProgram = SombraShaders.buildProgram(SombraShaders.LIT_VERTEX_SHADER, SombraShaders.LIT_FRAGMENT_SHADER)
        particleProgram = SombraShaders.buildProgram(SombraShaders.PARTICLE_VERTEX_SHADER, SombraShaders.PARTICLE_FRAGMENT_SHADER)
        cacheLocations()

        textures.generateAll()
        box = MeshBuilder.unitBox(1f, 1f)
        floorBox = MeshBuilder.unitBox(3f, 3f)
        wallQuad = MeshBuilder.quadXY(2f, 1f)
        sphere = MeshBuilder.sphere(12, 16)
        lampShade = MeshBuilder.taperedCylinder(0.14f, 0.26f, 20)
        cylinder = MeshBuilder.taperedCylinder(0.45f, 0.45f, 14)
        rippleRing = MeshBuilder.ringXY(0.38f, 0.5f, 28)
        particles = ParticleSystem3D(260)
        lastFrameNs = System.nanoTime()
    }

    private fun cacheLocations() {
        uMVP = GLES20.glGetUniformLocation(litProgram, "uMVPMatrix")
        uModel = GLES20.glGetUniformLocation(litProgram, "uModelMatrix")
        uNormal = GLES20.glGetUniformLocation(litProgram, "uNormalMatrix")
        uTex = GLES20.glGetUniformLocation(litProgram, "uTexture")
        uBaseColor = GLES20.glGetUniformLocation(litProgram, "uBaseColor")
        uEmissive = GLES20.glGetUniformLocation(litProgram, "uEmissive")
        uAmbient = GLES20.glGetUniformLocation(litProgram, "uAmbientColor")
        uSky = GLES20.glGetUniformLocation(litProgram, "uSkyColor")
        uSunDir = GLES20.glGetUniformLocation(litProgram, "uSunDir")
        uSunColor = GLES20.glGetUniformLocation(litProgram, "uSunColor")
        uLampPos = GLES20.glGetUniformLocation(litProgram, "uLampPos")
        uLampColor = GLES20.glGetUniformLocation(litProgram, "uLampColor")
        uLampInt = GLES20.glGetUniformLocation(litProgram, "uLampIntensity")
        uHallPos = GLES20.glGetUniformLocation(litProgram, "uHallPos")
        uHallColor = GLES20.glGetUniformLocation(litProgram, "uHallColor")
        uHallInt = GLES20.glGetUniformLocation(litProgram, "uHallIntensity")
        uShPos = GLES20.glGetUniformLocation(litProgram, "uShadowLightPos")
        uShColor = GLES20.glGetUniformLocation(litProgram, "uShadowLightColor")
        uShInt = GLES20.glGetUniformLocation(litProgram, "uShadowLightIntensity")
        uFogColor = GLES20.glGetUniformLocation(litProgram, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(litProgram, "uFogDensity")
        uCamPos = GLES20.glGetUniformLocation(litProgram, "uCameraPos")
        uRim = GLES20.glGetUniformLocation(litProgram, "uRimStrength")
        uAlpha = GLES20.glGetUniformLocation(litProgram, "uAlpha")
        uHighQ = GLES20.glGetUniformLocation(litProgram, "uHighQuality")
        aPos = GLES20.glGetAttribLocation(litProgram, "aPosition")
        aNorm = GLES20.glGetAttribLocation(litProgram, "aNormal")
        aUv = GLES20.glGetAttribLocation(litProgram, "aTexCoord")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
        val aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 52f, aspect, 0.15f, 32f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        animTime += dt

        val q = scene.graphicsQuality
        val isStory = scene.inStoryMode && storyFrames.isNotEmpty()
        val frame = if (isStory) storyFrames[scene.storyFrameIndex.coerceIn(0, storyFrames.lastIndex)] else null

        val elapsed = if (frame != null) frame.timeOfNight * 22f else scene.elapsedHours
        val dayFactor = computeDayFactor(elapsed)
        updateTimeLighting(elapsed)

        // Camera setup
        var camX: Float; var camY: Float; var camZ: Float
        var lookX: Float; var lookY: Float; var lookZ: Float
        if (frame != null) {
            val bob = sin(animTime * 0.7f) * 0.04f
            camX = frame.camPosX + bob
            camY = frame.camPosY + sin(animTime * 0.5f) * 0.02f
            camZ = frame.camPosZ
            lookX = frame.lookAtX
            lookY = frame.lookAtY
            lookZ = frame.lookAtZ
        } else if (scene.inMenuPreview) {
            camX = sin(animTime * 0.16f) * 0.9f
            camY = 1.62f + sin(animTime * 0.28f) * 0.05f
            camZ = 2.65f + cos(animTime * 0.16f) * 0.15f
            lookX = 0.25f + sin(animTime * 0.16f) * 0.25f
            lookY = 1.05f
            lookZ = -1.6f
        } else {
            val autoLookX = if (scene.autoCamera) {
                Math3D.lerp(-0.45f, 0.85f, scene.sombraWallPos) - scene.monsterDoorOpen * 0.28f
            } else 0.15f
            camX = -0.35f + scene.cameraYawOffset * 0.85f + sin(animTime * 0.55f) * 0.02f
            camY = 1.64f + scene.cameraPitchOffset * 0.35f + sin(animTime * 0.8f) * 0.015f
            camZ = 2.55f
            lookX = autoLookX + scene.cameraYawOffset * 1.65f
            lookY = 1.02f + scene.cameraPitchOffset * 0.75f
            lookZ = -1.45f
        }

        val shake = scene.screenShake
        if (shake > 0.005f) {
            camX += sin(animTime * 67f) * shake * 0.14f
            camY += cos(animTime * 59f) * shake * 0.10f
            lookX += sin(animTime * 73f) * shake * 0.22f
        }

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glClearColor(tmpFog[0], tmpFog[1], tmpFog[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glUseProgram(litProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(uTex, 0)

        // Effective dynamic entities
        val doorOpen = frame?.doorOpen ?: scene.monsterDoorOpen
        val monsterVis = frame?.monsterVisible ?: if (scene.monsterState != MonsterState.HIDDEN_HALL) 1f else 0f
        val monsterProg = if (frame != null) 0.18f else scene.monsterProgress
        val lampLvl = frame?.lampLevel ?: (scene.lampPower + scene.lampFlicker * 0.15f).coerceIn(0f, 1.1f)
        val sombraTrack = frame?.shadowWallPos ?: scene.sombraWallPos
        val sombraEmerge = frame?.shadowEmerge ?: scene.sombraEmerge
        val sombraX = Math3D.lerp(-0.25f, 2.75f, sombraTrack)
        val sombraY = Math3D.lerp(0.95f, 1.72f, scene.sombraWallHeight)

        // Bind frame-level lighting uniforms
        GLES20.glUniform3fv(uAmbient, 1, tmpAmbient, 0)
        GLES20.glUniform3fv(uSky, 1, tmpSky, 0)
        GLES20.glUniform3f(uSunDir, -0.78f, Math3D.lerp(0.32f, 0.72f, dayFactor), 0.35f)
        GLES20.glUniform3fv(uSunColor, 1, tmpSun, 0)

        // Bedside Lamp on nightstand (2.52, 0.98, -2.28)
        GLES20.glUniform3f(uLampPos, 2.52f, 1.02f, -2.28f)
        GLES20.glUniform3f(uLampColor, 1.0f, 0.72f, 0.32f)
        GLES20.glUniform1f(uLampInt, 0.14f + lampLvl * 2.55f)

        // Hallway Dread light spilling out the door
        val dreadPulse = 0.75f + 0.25f * sin(animTime * 4.5f)
        GLES20.glUniform3f(uHallPos, -1.25f, 1.35f, -4.35f)
        GLES20.glUniform3f(uHallColor, 0.92f, 0.22f, 0.24f)
        GLES20.glUniform1f(uHallInt, doorOpen * (0.45f + monsterVis * 0.95f) * dreadPulse)

        // Sombra spectral glow on the wall
        GLES20.glUniform3f(uShPos, sombraX, sombraY, -3.35f)
        GLES20.glUniform3f(uShColor, 0.36f, 0.84f, 1.0f)
        GLES20.glUniform1f(uShInt, 0.16f + sombraEmerge * 1.15f)

        GLES20.glUniform3fv(uFogColor, 1, tmpFog, 0)
        GLES20.glUniform1f(uFogDensity, if (q.enableFog) (0.095f - dayFactor * 0.04f) else 0f)
        GLES20.glUniform3f(uCamPos, camX, camY, camZ)
        GLES20.glUniform1f(uHighQ, if (q.highDetailLighting) 1f else 0f)
        GLES20.glUniform1f(uAlpha, 1f)

        // Draw world
        drawRoomShell(dayFactor, doorOpen)
        drawHallway()
        drawBedroomFurniture(elapsed, lampLvl)
        drawLuis(lampLvl)
        if (monsterVis > 0.02f || doorOpen > 0.05f) {
            drawMonster(monsterProg, monsterVis, lampLvl)
        }
        drawSombra(sombraX, sombraY, sombraEmerge, scene.sombraStealth, scene.alertRipple)

        // Particles (dust, rain, wisps, dread sparks, lamp glow)
        val pCount = (q.particleCount * scene.particleMultiplier).toInt().coerceIn(0, 260)
        particles.updateAndDraw(
            program = particleProgram,
            vpMatrix = vpMatrix,
            dt = dt,
            time = animTime,
            activeCount = pCount,
            dayFactor = dayFactor,
            sombraX = sombraX,
            sombraY = sombraY,
            sombraAlert = sombraEmerge,
            monsterDanger = scene.monsterProgress.coerceAtLeast(scene.monsterDoorOpen * 0.4f),
            lampPower = lampLvl,
            enableRain = q.enableRain,
            pointScale = surfaceHeight * 0.42f,
        )
    }

    private fun computeDayFactor(elapsedHours: Float): Float {
        // 0 = 10PM, 8 = 6AM dawn, 14 = 12PM peak day, 20 = 6PM sunset, 22 = 8PM dusk
        return when {
            elapsedHours < 6.5f -> 0f
            elapsedHours < 9.5f -> Math3D.smoothStep(6.5f, 9.5f, elapsedHours)
            elapsedHours < 17.5f -> 1f
            elapsedHours < 22f -> 1f - Math3D.smoothStep(17.5f, 22f, elapsedHours) * 0.72f
            else -> 0.28f
        }
    }

    private fun updateTimeLighting(elapsed: Float) {
        when {
            elapsed < 5f -> { // 10 PM -> 3 AM
                val t = elapsed / 5f
                Math3D.lerpColor(tmpAmbient, ambNight, ambMid, t)
                Math3D.lerpColor(tmpSky, skyNight, skyMid, t)
                Math3D.lerpColor(tmpSun, sunNight, sunNight, t)
            }
            elapsed < 9f -> { // 3 AM -> 7 AM dawn
                val t = (elapsed - 5f) / 4f
                Math3D.lerpColor(tmpAmbient, ambMid, ambDawn, t)
                Math3D.lerpColor(tmpSky, skyMid, skyDawn, t)
                Math3D.lerpColor(tmpSun, sunNight, sunDusk, t)
            }
            elapsed < 13f -> { // 7 AM -> 11 AM morning
                val t = (elapsed - 9f) / 4f
                Math3D.lerpColor(tmpAmbient, ambDawn, ambDay, t)
                Math3D.lerpColor(tmpSky, skyDawn, skyDay, t)
                Math3D.lerpColor(tmpSun, sunDusk, sunDay, t)
            }
            elapsed < 18f -> { // 11 AM -> 4 PM bright day
                Math3D.lerpColor(tmpAmbient, ambDay, ambDay, 0f)
                Math3D.lerpColor(tmpSky, skyDay, skyDay, 0f)
                Math3D.lerpColor(tmpSun, sunDay, sunDay, 0f)
            }
            else -> { // 4 PM -> 8 PM golden dusk
                val t = ((elapsed - 18f) / 4f).coerceIn(0f, 1f)
                Math3D.lerpColor(tmpAmbient, ambDay, ambDusk, t)
                Math3D.lerpColor(tmpSky, skyDay, skyDusk, t)
                Math3D.lerpColor(tmpSun, sunDay, sunDusk, t)
            }
        }
        tmpFog[0] = tmpAmbient[0] * 0.42f
        tmpFog[1] = tmpAmbient[1] * 0.42f
        tmpFog[2] = tmpAmbient[2] * 0.46f
    }

    private fun drawMesh(
        mesh: GpuMesh,
        textureId: Int,
        tx: Float, ty: Float, tz: Float,
        rx: Float = 0f, ry: Float = 0f, rz: Float = 0f,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
        r: Float = 1f, g: Float = 1f, b: Float = 1f, a: Float = 1f,
        er: Float = 0f, eg: Float = 0f, eb: Float = 0f,
        rim: Float = 0f,
        alpha: Float = 1f,
    ) {
        Math3D.setTransform(modelMatrix, tx, ty, tz, rx, ry, rz, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        Math3D.computeNormalMatrix3(normalMatrix, modelMatrix)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix3fv(uNormal, 1, false, normalMatrix, 0)
        GLES20.glUniform4f(uBaseColor, r, g, b, a)
        GLES20.glUniform3f(uEmissive, er, eg, eb)
        GLES20.glUniform1f(uRim, rim)
        GLES20.glUniform1f(uAlpha, alpha)
        mesh.bindAndDraw(aPos, aNorm, aUv)
    }

    private fun drawRoomShell(dayFactor: Float, doorOpen: Float) {
        // Wooden plank floor
        drawMesh(floorBox, textures.woodFloorTex, 0f, -0.05f, -0.2f, sx = 6.6f, sy = 0.1f, sz = 7.2f)
        // Ceiling
        drawMesh(box, textures.ceilingTex, 0f, 3.25f, -0.2f, sx = 6.6f, sy = 0.1f, sz = 7.2f)

        // Back Wall split cleanly around the Door opening (X ∈ [-1.82, -0.68], Y ∈ [0, 2.28])
        // Left of door
        drawMesh(box, textures.wallpaperTex, -2.51f, 1.6f, -3.65f, sx = 1.38f, sy = 3.2f, sz = 0.12f)
        // Above door
        drawMesh(box, textures.wallpaperTex, -1.25f, 2.74f, -3.65f, sx = 1.14f, sy = 0.92f, sz = 0.12f)
        // Right of door (main wide wall where Sombra lives!)
        drawMesh(box, textures.wallpaperTex, 1.26f, 1.6f, -3.65f, sx = 3.88f, sy = 3.2f, sz = 0.12f)

        // Door frame molding
        drawMesh(box, textures.oakFurnitureTex, -1.85f, 1.14f, -3.56f, sx = 0.09f, sy = 2.34f, sz = 0.14f)
        drawMesh(box, textures.oakFurnitureTex, -0.65f, 1.14f, -3.56f, sx = 0.09f, sy = 2.34f, sz = 0.14f)
        drawMesh(box, textures.oakFurnitureTex, -1.25f, 2.31f, -3.56f, sx = 1.30f, sy = 0.09f, sz = 0.14f)

        // Hinged 3D Bedroom Door swinging inward (+Z)
        val hingeAngle = -doorOpen * 72f
        val doorRad = Math3D.degToRad(hingeAngle)
        val doorW = 1.12f
        val cx = -1.81f + (doorW * 0.5f) * cos(doorRad)
        val cz = -3.60f - (doorW * 0.5f) * sin(doorRad)
        drawMesh(box, textures.doorTex, cx, 1.13f, cz, ry = hingeAngle, sx = doorW, sy = 2.26f, sz = 0.06f)
        // Brass doorknob
        val knobX = -1.81f + 0.95f * cos(doorRad)
        val knobZ = -3.60f - 0.95f * sin(doorRad) + 0.06f * cos(doorRad)
        drawMesh(sphere, textures.whiteTex, knobX, 1.02f, knobZ, sx = 0.09f, sy = 0.09f, sz = 0.09f, r = 0.88f, g = 0.68f, b = 0.28f)

        // Right Wall (+X = 3.25)
        drawMesh(box, textures.wallpaperTex, 3.25f, 1.6f, -0.2f, sx = 0.12f, sy = 3.2f, sz = 7.2f)

        // Left Wall (-X = -3.25) framed around Window (Z ∈ [-1.6, 0.4], Y ∈ [0.9, 2.55])
        drawMesh(box, textures.wallpaperTex, -3.25f, 1.6f, -2.65f, sx = 0.12f, sy = 3.2f, sz = 2.1f)
        drawMesh(box, textures.wallpaperTex, -3.25f, 1.6f, 1.9f, sx = 0.12f, sy = 3.2f, sz = 3.0f)
        drawMesh(box, textures.wallpaperTex, -3.25f, 0.45f, -0.6f, sx = 0.12f, sy = 0.9f, sz = 2.0f)
        drawMesh(box, textures.wallpaperTex, -3.25f, 2.88f, -0.6f, sx = 0.12f, sy = 0.65f, sz = 2.0f)

        // Window exterior sky plane glowing according to time of day (10PM → 8PM)
        val skyGlowR = Math3D.lerp(0.22f, 0.95f, dayFactor)
        val skyGlowG = Math3D.lerp(0.32f, 0.88f, dayFactor)
        val skyGlowB = Math3D.lerp(0.62f, 0.72f, dayFactor)
        drawMesh(
            wallQuad, textures.windowGlassTex, -3.45f, 1.72f, -0.6f, ry = 90f, sx = 2.2f, sy = 1.75f, sz = 1f,
            r = 1f, g = 1f, b = 1f,
            er = skyGlowR * 0.68f, eg = skyGlowG * 0.68f, eb = skyGlowB * 0.72f,
        )
        // Window mullions & sill
        drawMesh(box, textures.oakFurnitureTex, -3.19f, 1.72f, -0.6f, sx = 0.06f, sy = 1.7f, sz = 0.05f)
        drawMesh(box, textures.oakFurnitureTex, -3.19f, 1.72f, -0.6f, sx = 0.06f, sy = 0.05f, sz = 2.05f)
        drawMesh(box, textures.oakFurnitureTex, -3.14f, 0.88f, -0.6f, sx = 0.22f, sy = 0.07f, sz = 2.22f)
        // Billowing curtains
        val breeze = sin(animTime * 1.4f) * 5.5f
        drawMesh(box, textures.curtainTex, -3.02f, 1.75f, -1.58f, rz = -breeze * 0.6f, sx = 0.08f, sy = 2.05f, sz = 0.42f)
        drawMesh(box, textures.curtainTex, -3.02f, 1.75f, 0.36f, rz = breeze * 0.8f, sx = 0.08f, sy = 2.05f, sz = 0.42f)
        drawMesh(cylinder, textures.oakFurnitureTex, -3.04f, 2.74f, -0.6f, rx = 90f, sx = 0.06f, sy = 2.6f, sz = 0.06f)

        // Baseboards grounding walls
        drawMesh(box, textures.oakFurnitureTex, 0.0f, 0.08f, -3.57f, sx = 6.4f, sy = 0.16f, sz = 0.06f)
        drawMesh(box, textures.oakFurnitureTex, 3.17f, 0.08f, -0.2f, sx = 0.06f, sy = 0.16f, sz = 7.0f)
        drawMesh(box, textures.oakFurnitureTex, -3.17f, 0.08f, -0.2f, sx = 0.06f, sy = 0.16f, sz = 7.0f)
    }

    private fun drawHallway() {
        // Dark hallway behind door so opening it reveals depth
        drawMesh(box, textures.hallwayFloorTex, -1.25f, -0.05f, -5.2f, sx = 2.6f, sy = 0.1f, sz = 3.2f)
        drawMesh(box, textures.wallpaperTex, -1.25f, 1.6f, -6.7f, sx = 2.6f, sy = 3.2f, sz = 0.12f, r = 0.35f, g = 0.30f, b = 0.35f)
        drawMesh(box, textures.wallpaperTex, -2.5f, 1.6f, -5.2f, sx = 0.12f, sy = 3.2f, sz = 3.2f, r = 0.35f, g = 0.30f, b = 0.35f)
        drawMesh(box, textures.wallpaperTex, 0.0f, 1.6f, -5.2f, sx = 0.12f, sy = 3.2f, sz = 3.2f, r = 0.35f, g = 0.30f, b = 0.35f)
        drawMesh(box, textures.ceilingTex, -1.25f, 3.25f, -5.2f, sx = 2.6f, sy = 0.1f, sz = 3.2f, r = 0.3f, g = 0.3f, b = 0.3f)
        // Moody hall portrait
        drawMesh(box, textures.posterSpaceTex, -1.25f, 1.65f, -6.62f, sx = 0.72f, sy = 0.92f, sz = 0.04f, r = 0.45f, g = 0.42f, b = 0.44f)
    }

    private fun drawBedroomFurniture(elapsedHours: Float, lampLvl: Float) {
        // Woven Rug
        drawMesh(box, textures.rugTex, 0.25f, 0.01f, -0.55f, sx = 2.75f, sy = 0.02f, sz = 1.95f)

        // Wall posters & Luis's crayon drawing on back wall
        drawMesh(box, textures.posterSpaceTex, 0.25f, 1.88f, -3.57f, sx = 0.74f, sy = 0.94f, sz = 0.03f)
        drawMesh(box, textures.drawingTex, 1.25f, 1.78f, -3.57f, rz = -4f, sx = 0.56f, sy = 0.68f, sz = 0.02f)

        // Analog Wall Clock (hands track 10 PM -> 8 PM live!)
        val clockX = 2.38f; val clockY = 2.15f; val clockZ = -3.56f
        drawMesh(cylinder, textures.clockFaceTex, clockX, clockY, clockZ, rx = 90f, sx = 0.58f, sy = 0.05f, sz = 0.58f)
        val totalHours = (22f + elapsedHours) % 12f
        val hourAngle = -totalHours * 30f
        val minAngle = -((elapsedHours * 60f) % 60f) * 6f
        drawMesh(box, textures.whiteTex, clockX, clockY, clockZ + 0.035f, rz = hourAngle, sx = 0.025f, sy = 0.14f, sz = 0.01f, r = 0.1f, g = 0.1f, b = 0.12f)
        drawMesh(box, textures.whiteTex, clockX, clockY, clockZ + 0.042f, rz = minAngle, sx = 0.016f, sy = 0.20f, sz = 0.01f, r = 0.85f, g = 0.25f, b = 0.25f)

        // Nightstand (Mueble al lado de la cama) at (2.52, 0.36, -2.28)
        drawMesh(box, textures.oakFurnitureTex, 2.52f, 0.36f, -2.28f, sx = 0.68f, sy = 0.72f, sz = 0.62f)
        // Drawer front + knob
        drawMesh(box, textures.oakFurnitureTex, 2.18f, 0.45f, -2.28f, sx = 0.04f, sy = 0.22f, sz = 0.52f, r = 1.1f, g = 1.0f, b = 0.9f)
        drawMesh(sphere, textures.whiteTex, 2.14f, 0.45f, -2.28f, sx = 0.05f, sy = 0.05f, sz = 0.05f, r = 0.9f, g = 0.7f, b = 0.28f)

        // Bedside Lamp (Hero Interactive Light!)
        drawMesh(cylinder, textures.whiteTex, 2.52f, 0.76f, -2.28f, sx = 0.22f, sy = 0.07f, sz = 0.22f, r = 0.78f, g = 0.60f, b = 0.28f)
        drawMesh(cylinder, textures.whiteTex, 2.52f, 0.91f, -2.28f, sx = 0.06f, sy = 0.28f, sz = 0.06f, r = 0.82f, g = 0.64f, b = 0.30f)
        drawMesh(
            lampShade, textures.lampShadeTex, 2.52f, 1.09f, -2.28f, sx = 1.0f, sy = 0.28f, sz = 1.0f,
            r = 1f, g = 0.95f, b = 0.85f,
            er = (0.12f + lampLvl * 0.95f), eg = (0.08f + lampLvl * 0.65f), eb = (0.02f + lampLvl * 0.22f),
        )
        // Pull chain indicator
        drawMesh(box, textures.whiteTex, 2.40f, 0.90f, -2.18f, sx = 0.015f, sy = 0.14f, sz = 0.015f, r = 0.9f, g = 0.78f, b = 0.4f)
        // Storybook beside lamp
        drawMesh(box, textures.whiteTex, 2.52f, 0.745f, -2.02f, ry = 18f, sx = 0.22f, sy = 0.04f, sz = 0.16f, r = 0.28f, g = 0.48f, b = 0.78f)

        // Luis's Bed (Headboard at X=3.02, stretches X=[1.02, 3.02], Z=[-1.68, -0.34])
        drawMesh(box, textures.oakFurnitureTex, 3.02f, 0.62f, -1.01f, sx = 0.12f, sy = 1.24f, sz = 1.42f) // headboard
        drawMesh(box, textures.oakFurnitureTex, 0.98f, 0.42f, -1.01f, sx = 0.10f, sy = 0.84f, sz = 1.42f) // footboard
        drawMesh(box, textures.oakFurnitureTex, 2.00f, 0.24f, -1.01f, sx = 2.02f, sy = 0.22f, sz = 1.38f) // frame
        drawMesh(box, textures.whiteTex, 2.00f, 0.44f, -1.01f, sx = 1.92f, sy = 0.24f, sz = 1.28f, r = 0.90f, g = 0.88f, b = 0.84f) // mattress
        // Pillow
        drawMesh(sphere, textures.whiteTex, 2.66f, 0.60f, -1.01f, sx = 0.46f, sy = 0.18f, sz = 0.92f, r = 0.92f, g = 0.91f, b = 0.88f)
        // Stuffed Teddy Bear sitting near corner of pillow
        drawMesh(sphere, textures.oakFurnitureTex, 2.68f, 0.76f, -1.44f, sx = 0.20f, sy = 0.22f, sz = 0.18f, r = 0.78f, g = 0.56f, b = 0.36f)
        drawMesh(sphere, textures.oakFurnitureTex, 2.66f, 0.92f, -1.44f, sx = 0.18f, sy = 0.17f, sz = 0.17f, r = 0.82f, g = 0.59f, b = 0.38f)

        // Bookshelf near front-right wall
        drawMesh(box, textures.oakFurnitureTex, 2.95f, 0.98f, 0.88f, sx = 0.42f, sy = 1.96f, sz = 1.15f)
        drawMesh(box, textures.bookShelfTex, 2.72f, 1.32f, 0.88f, sx = 0.04f, sy = 0.44f, sz = 0.96f)
        drawMesh(box, textures.bookShelfTex, 2.72f, 0.78f, 0.88f, sx = 0.04f, sy = 0.44f, sz = 0.96f)

        // Toy chest & colorful wooden blocks on left
        drawMesh(box, textures.oakFurnitureTex, -2.62f, 0.34f, -1.85f, sx = 0.68f, sy = 0.68f, sz = 1.05f, r = 0.86f, g = 0.70f, b = 0.52f)
        drawMesh(box, textures.whiteTex, -1.92f, 0.11f, -0.78f, ry = 22f, sx = 0.22f, sy = 0.22f, sz = 0.22f, r = 0.85f, g = 0.28f, b = 0.28f)
        drawMesh(box, textures.whiteTex, -1.66f, 0.10f, -0.62f, ry = -18f, sx = 0.20f, sy = 0.20f, sz = 0.20f, r = 0.28f, g = 0.56f, b = 0.88f)
        drawMesh(box, textures.whiteTex, -1.78f, 0.30f, -0.70f, ry = 10f, sx = 0.18f, sy = 0.18f, sz = 0.18f, r = 0.92f, g = 0.76f, b = 0.26f)
        // Soccer ball on floor
        drawMesh(sphere, textures.whiteTex, -0.65f, 0.16f, 0.52f, sx = 0.32f, sy = 0.32f, sz = 0.32f, r = 0.88f, g = 0.88f, b = 0.90f)

        // Slow rotating Ceiling Fan overhead
        drawMesh(cylinder, textures.oakFurnitureTex, 0.0f, 3.02f, -0.6f, sx = 0.12f, sy = 0.42f, sz = 0.12f)
        drawMesh(sphere, textures.whiteTex, 0.0f, 2.82f, -0.6f, sx = 0.28f, sy = 0.14f, sz = 0.28f, r = 0.75f, g = 0.62f, b = 0.42f)
        val fanRot = animTime * 48f
        for (i in 0 until 4) {
            val a = fanRot + i * 90f
            val rad = Math3D.degToRad(a)
            drawMesh(
                box, textures.oakFurnitureTex,
                sin(rad) * 0.68f, 2.84f, -0.6f + cos(rad) * 0.68f,
                ry = a, sx = 0.16f, sy = 0.025f, sz = 1.05f,
            )
        }
    }

    private fun drawLuis(lampLvl: Float) {
        val wake = scene.luisWakeProgress
        val state = scene.luisState
        val breath = sin(animTime * (1.8f + wake * 3.5f)) * 0.028f
        val shiver = if (state == LuisState.STIRRING || state == LuisState.SCARED) {
            sin(animTime * 34f) * 0.024f * (0.4f + wake)
        } else 0f

        // Articulated breathing blanket quilt covering Luis's torso/legs
        drawMesh(
            box, textures.quiltTex,
            1.76f + shiver, 0.61f + breath, -1.01f,
            sx = 1.42f, sy = 0.22f + breath * 1.4f, sz = 1.24f,
            rim = 0.15f + lampLvl * 0.25f,
        )

        // Luis's shoulders & torso in striped pajamas sitting up when waking/lamp on
        val sitLift = when (state) {
            LuisState.SAFE_LAMP_ON -> 0.22f
            LuisState.WAKING_LAMP -> 0.16f
            LuisState.STIRRING -> wake * 0.10f
            else -> 0f
        }
        drawMesh(
            sphere, textures.pajamaTex,
            2.34f + shiver, 0.68f + sitLift * 0.7f + breath, -1.01f,
            sx = 0.42f, sy = 0.24f + sitLift * 0.5f, sz = 0.54f,
            rim = 0.2f,
        )

        // Luis's head (faces left/up toward camera & door when stirring!)
        val headY = 0.78f + sitLift
        val headX = 2.52f + shiver
        drawMesh(sphere, textures.whiteTex, headX, headY, -1.00f, sx = 0.30f, sy = 0.28f, sz = 0.28f, r = 0.94f, g = 0.76f, b = 0.62f, rim = 0.28f)
        // Soft tousled dark brown hair cap + bangs
        drawMesh(sphere, textures.whiteTex, headX + 0.04f, headY + 0.08f, -1.00f, sx = 0.32f, sy = 0.22f, sz = 0.30f, r = 0.20f, g = 0.14f, b = 0.10f)
        // Eyes (open wide when waking/safe/scared!)
        val eyesOpen = wake > 0.35f || state == LuisState.SAFE_LAMP_ON || state == LuisState.SCARED
        if (eyesOpen) {
            drawMesh(sphere, textures.whiteTex, headX - 0.12f, headY + 0.02f, -1.08f, sx = 0.06f, sy = 0.06f, sz = 0.04f, r = 1f, g = 1f, b = 1f)
            drawMesh(sphere, textures.whiteTex, headX - 0.12f, headY + 0.02f, -0.92f, sx = 0.06f, sy = 0.06f, sz = 0.04f, r = 1f, g = 1f, b = 1f)
            drawMesh(sphere, textures.whiteTex, headX - 0.145f, headY + 0.02f, -1.08f, sx = 0.03f, sy = 0.03f, sz = 0.025f, r = 0.08f, g = 0.08f, b = 0.12f)
            drawMesh(sphere, textures.whiteTex, headX - 0.145f, headY + 0.02f, -0.92f, sx = 0.03f, sy = 0.03f, sz = 0.025f, r = 0.08f, g = 0.08f, b = 0.12f)
        } else {
            drawMesh(box, textures.whiteTex, headX - 0.14f, headY + 0.01f, -1.07f, sx = 0.01f, sy = 0.018f, sz = 0.055f, r = 0.18f, g = 0.12f, b = 0.10f)
            drawMesh(box, textures.whiteTex, headX - 0.14f, headY + 0.01f, -0.93f, sx = 0.01f, sy = 0.018f, sz = 0.055f, r = 0.18f, g = 0.12f, b = 0.10f)
        }

        // Right arm reaching toward nightstand lamp when waking/lamp on!
        val reach = when (state) {
            LuisState.SAFE_LAMP_ON, LuisState.WAKING_LAMP -> 1f
            LuisState.STIRRING -> wake * 0.5f
            else -> 0f
        }
        val armZ = Math3D.lerp(-1.32f, -1.96f, reach)
        val armY = Math3D.lerp(0.68f, 0.90f, reach)
        drawMesh(box, textures.pajamaTex, 2.46f, armY, armZ, rx = reach * -28f, sx = 0.12f, sy = 0.12f, sz = 0.52f)
    }

    private fun drawMonster(progress: Float, visibility: Float, lampLvl: Float) {
        // Moves smoothly from dark hallway (-4.5) through doorway (-3.6) toward bed (+0.8, -1.2)
        val sway = sin(animTime * 3.1f) * 0.08f * visibility
        val recoil = if (scene.monsterState == MonsterState.RECOILING) -0.55f else 0f
        val z = Math3D.lerp(-4.65f, -1.35f, progress) + recoil
        val x = Math3D.lerp(-1.25f, 0.55f, Math3D.smoothStep(0.32f, 1.0f, progress)) + sway + scene.monsterLateral * 0.25f
        val stride = sin(animTime * (4.2f + progress * 4f)) * progress * 0.14f
        val crouch = Math3D.lerp(0.0f, 0.18f, progress)
        val baseY = abs(stride) * 0.35f

        val eyeBright = (0.55f + 0.45f * sin(animTime * 7f)) * visibility * (1.2f - lampLvl * 0.3f)

        // Articulated Legs
        drawMesh(cylinder, textures.monsterHideTex, x - 0.18f, 0.48f, z + stride, rx = stride * 60f, sx = 0.18f, sy = 0.96f, sz = 0.18f, rim = 0.4f)
        drawMesh(cylinder, textures.monsterHideTex, x + 0.18f, 0.48f, z - stride, rx = -stride * 60f, sx = 0.18f, sy = 0.96f, sz = 0.18f, rim = 0.4f)

        // Tall hunched eerie Torso
        val torsoY = 1.24f + baseY - crouch
        drawMesh(sphere, textures.monsterHideTex, x, torsoY, z, rx = 16f, sx = 0.68f, sy = 0.92f, sz = 0.48f, rim = 0.65f)
        // Curved shoulder spine plates
        drawMesh(sphere, textures.monsterHideTex, x - 0.26f, torsoY + 0.28f, z, sx = 0.36f, sy = 0.30f, sz = 0.32f, rim = 0.5f)
        drawMesh(sphere, textures.monsterHideTex, x + 0.26f, torsoY + 0.28f, z, sx = 0.36f, sy = 0.30f, sz = 0.32f, rim = 0.5f)

        // Long clawed Arms reaching forward / gripping door frame
        val armReach = 25f + progress * 48f
        drawMesh(cylinder, textures.monsterHideTex, x - 0.40f, torsoY + 0.05f, z + 0.28f, rx = armReach, rz = -12f, sx = 0.14f, sy = 0.95f, sz = 0.14f, rim = 0.55f)
        drawMesh(cylinder, textures.monsterHideTex, x + 0.40f, torsoY + 0.05f, z + 0.28f, rx = armReach, rz = 12f, sx = 0.14f, sy = 0.95f, sz = 0.14f, rim = 0.55f)

        // Elongated horned Head with glowing amber-crimson eyes!
        val headY = torsoY + 0.60f
        val headZ = z + 0.18f
        drawMesh(sphere, textures.monsterHideTex, x, headY, headZ, sx = 0.44f, sy = 0.52f, sz = 0.42f, rim = 0.72f)
        // Curved twin horns
        drawMesh(cylinder, textures.whiteTex, x - 0.20f, headY + 0.28f, headZ - 0.04f, rz = 28f, sx = 0.06f, sy = 0.36f, sz = 0.06f, r = 0.18f, g = 0.12f, b = 0.16f)
        drawMesh(cylinder, textures.whiteTex, x + 0.20f, headY + 0.28f, headZ - 0.04f, rz = -28f, sx = 0.06f, sy = 0.36f, sz = 0.06f, r = 0.18f, g = 0.12f, b = 0.16f)
        // Glowing Eyes
        drawMesh(
            sphere, textures.whiteTex, x - 0.10f, headY + 0.04f, headZ + 0.19f,
            sx = 0.09f, sy = 0.055f, sz = 0.05f,
            r = 1f, g = 0.4f, b = 0.2f,
            er = 1.4f * eyeBright, eg = 0.38f * eyeBright, eb = 0.16f * eyeBright,
        )
        drawMesh(
            sphere, textures.whiteTex, x + 0.10f, headY + 0.04f, headZ + 0.19f,
            sx = 0.09f, sy = 0.055f, sz = 0.05f,
            r = 1f, g = 0.4f, b = 0.2f,
            er = 1.4f * eyeBright, eg = 0.38f * eyeBright, eb = 0.16f * eyeBright,
        )
    }

    private fun drawSombra(x: Float, y: Float, emerge: Float, stealth: Float, ripple: Float) {
        // Player character Sombra: lives glued flat on the back wall (Z = -3.55),
        // peels outward (+Z) with glowing cyan spectral aura when alerting Luis!
        val peelZ = -3.54f + emerge * 0.42f - stealth * 0.04f
        val floatBob = sin(animTime * 2.8f) * 0.045f
        val sy = Math3D.lerp(1.0f, 0.72f, stealth) * (1f + emerge * 0.14f)
        val sx = Math3D.lerp(1.0f, 1.38f, stealth) * (1f + emerge * 0.10f)
        val sz = Math3D.lerp(0.08f, 0.42f, emerge)
        val glow = Math3D.lerp(0.32f, 1.35f, emerge) * (1f - stealth * 0.6f)

        // Outer soft cyan wall-halo behind silhouette
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        drawMesh(
            sphere, textures.whiteTex, x, y + floatBob, -3.56f,
            sx = 0.88f * sx, sy = 1.42f * sy, sz = 0.06f,
            r = 0.22f, g = 0.78f, b = 1.0f,
            er = 0.12f * glow, eg = 0.56f * glow, eb = 0.85f * glow,
            alpha = (0.28f + emerge * 0.35f) * (1f - stealth * 0.5f),
        )

        // Sombra sculpted ghostly shadow body + flowing tendrils
        drawMesh(
            sphere, textures.whiteTex, x, y + floatBob, peelZ,
            sx = 0.62f * sx, sy = 1.08f * sy, sz = sz,
            r = 0.04f, g = 0.05f, b = 0.09f,
            er = 0.02f * glow, eg = 0.08f * glow, eb = 0.14f * glow,
            rim = 1.15f * glow,
            alpha = 0.94f - stealth * 0.35f,
        )
        // Lower wispy tail tendril trailing smoothly
        val tailSway = sin(animTime * 4.5f) * 0.08f
        drawMesh(
            cylinder, textures.whiteTex, x + tailSway, y - 0.52f + floatBob, peelZ,
            rz = tailSway * 160f, sx = 0.36f * sx, sy = 0.62f, sz = sz * 0.7f,
            r = 0.04f, g = 0.05f, b = 0.09f,
            alpha = 0.82f - stealth * 0.35f,
        )
        // Reach-out shadowy warning arms when emerging!
        if (emerge > 0.05f) {
            drawMesh(
                cylinder, textures.whiteTex, x + 0.34f, y + 0.12f + floatBob, peelZ + 0.24f,
                rx = 65f, rz = -22f, sx = 0.11f, sy = 0.58f * emerge, sz = 0.11f,
                r = 0.05f, g = 0.08f, b = 0.14f,
                er = 0.08f * glow, eg = 0.35f * glow, eb = 0.55f * glow,
            )
            drawMesh(
                cylinder, textures.whiteTex, x - 0.34f, y + 0.12f + floatBob, peelZ + 0.24f,
                rx = 65f, rz = 22f, sx = 0.11f, sy = 0.58f * emerge, sz = 0.11f,
                r = 0.05f, g = 0.08f, b = 0.14f,
                er = 0.08f * glow, eg = 0.35f * glow, eb = 0.55f * glow,
            )
        }
        // Sombra glowing cyan eyes
        val eyeY = y + 0.24f + floatBob
        val eyeZ = peelZ + sz * 0.48f + 0.04f
        drawMesh(
            sphere, textures.whiteTex, x - 0.10f, eyeY, eyeZ,
            sx = 0.085f, sy = 0.06f, sz = 0.03f,
            r = 0.55f, g = 0.94f, b = 1f,
            er = 0.65f * glow + 0.35f, eg = 1.15f * glow + 0.55f, eb = 1.35f * glow + 0.65f,
        )
        drawMesh(
            sphere, textures.whiteTex, x + 0.10f, eyeY, eyeZ,
            sx = 0.085f, sy = 0.06f, sz = 0.03f,
            r = 0.55f, g = 0.94f, b = 1f,
            er = 0.65f * glow + 0.35f, eg = 1.15f * glow + 0.55f, eb = 1.35f * glow + 0.65f,
        )

        // Expanding spectral alert ring sweeping toward Luis
        if (ripple > 0.02f) {
            val scale = 0.55f + ripple * 2.8f
            val rAlpha = (1f - ripple).coerceIn(0f, 1f) * 0.72f
            drawMesh(
                rippleRing, textures.whiteTex, x, y + floatBob, peelZ + 0.18f + ripple * 1.1f,
                sx = scale, sy = scale, sz = 1f,
                r = 0.48f, g = 0.92f, b = 1f,
                er = 0.5f, eg = 0.95f, eb = 1.2f,
                alpha = rAlpha,
            )
        }
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    fun release() {
        textures.release()
    }
}

package com.example.game3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.WorldTheme
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class GameRenderer(private val engine: Game3DEngine) : GLSurfaceView.Renderer {

    private var program = 0
    private var aPosition = 0
    private var aNormal = 0
    private var uMvpMatrix = 0
    private var uModelMatrix = 0
    private var uLightDir = 0
    private var uColor = 0
    private var uFogColor = 0
    private var uCameraPos = 0
    private var uSpecPower = 0

    private lateinit var cubeMesh: MeshData
    private lateinit var cylinderMesh: MeshData
    private lateinit var coneMesh: MeshData
    private lateinit var sphereMesh: MeshData
    private lateinit var gemMesh: MeshData

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs = System.nanoTime()

    private var camX = 0f
    private var camY = 5f
    private var camZ = 9f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
        }

        aPosition = GLES20.glGetAttribLocation(program, "aPosition")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        uMvpMatrix = GLES20.glGetUniformLocation(program, "uMvpMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        uSpecPower = GLES20.glGetUniformLocation(program, "uSpecPower")

        cubeMesh = MeshBuilder.createUnitCube()
        cylinderMesh = MeshBuilder.createCylinder()
        coneMesh = MeshBuilder.createCone()
        sphereMesh = MeshBuilder.createSphere()
        gemMesh = MeshBuilder.createOctahedron()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / height.coerceAtLeast(1)
        Matrix.perspectiveM(projMatrix, 0, 52f, ratio, 0.3f, 140f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        engine.step(dt)

        val palette = worldPalette(engine.currentLevel.world)
        GLES20.glClearColor(palette.skyR, palette.skyG, palette.skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uLightDir, 0.45f, 0.82f, 0.35f)
        GLES20.glUniform3f(uFogColor, palette.skyR, palette.skyG, palette.skyB)

        if (engine.isIntroMode) {
            drawIntroScene(palette)
            return
        }

        // Smooth camera follow (with victory orbit!)
        val t = engine.worldTime
        val targetCamX: Float
        val targetCamY: Float
        val targetCamZ: Float
        val lookX: Float
        val lookY: Float
        val lookZ: Float

        val winT = engine.winAnimTime
        if (winT > 0f) {
            val angle = winT * 1.1f
            targetCamX = engine.playerX + sin(angle) * 6.5f
            targetCamY = engine.playerY + 3.4f
            targetCamZ = engine.playerZ + cos(angle) * 6.5f
            lookX = engine.playerX
            lookY = engine.playerY + 1.0f
            lookZ = engine.playerZ
        } else {
            val yaw = engine.cameraYawOffset
            targetCamX = engine.playerX - sin(yaw) * 8.2f
            targetCamY = engine.playerY + 5.1f
            targetCamZ = engine.playerZ + cos(yaw) * 8.2f
            lookX = engine.playerX
            lookY = engine.playerY + 1.1f
            lookZ = engine.playerZ - 2.6f
        }

        camX += (targetCamX - camX) * 0.14f
        camY += (targetCamY - camY) * 0.14f
        camZ += (targetCamZ - camZ) * 0.14f

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES20.glUniform3f(uCameraPos, camX, camY, camZ)

        // Sea / horizon plane
        drawTransformed(
            mesh = cubeMesh,
            x = engine.playerX, y = -8.5f, z = engine.playerZ - 20f,
            sx = 140f, sy = 0.4f, sz = 140f,
            r = palette.seaR, g = palette.seaG, b = palette.seaB,
            specPower = 24f
        )

        // Platforms (top grass/snow/sand layer + cliff body)
        for (plat in engine.platforms) {
            drawTransformed(
                mesh = cubeMesh,
                x = plat.curX, y = plat.y - 0.12f, z = plat.z,
                sx = plat.width, sy = plat.height * 0.78f, sz = plat.depth,
                r = palette.cliffR, g = palette.cliffG, b = palette.cliffB,
                specPower = 4f
            )
            drawTransformed(
                mesh = cubeMesh,
                x = plat.curX, y = plat.y + plat.height * 0.38f, z = plat.z,
                sx = plat.width + 0.08f, sy = plat.height * 0.24f, sz = plat.depth + 0.08f,
                r = palette.topR, g = palette.topG, b = palette.topB,
                specPower = 8f
            )
        }

        // Scenery props
        for (prop in engine.scenery) {
            drawSceneryProp(prop, palette)
        }

        // Spinning 3D Gold Coins
        for ((idx, coin) in engine.coins.withIndex()) {
            if (!coin.collected || coin.collectAnim < 1f) {
                val lift = if (coin.collected) coin.collectAnim * 1.4f else sin((t * 3.5f + idx).toDouble()).toFloat() * 0.12f
                val scale = if (coin.collected) (1f - coin.collectAnim) * 0.75f else 0.75f
                drawTransformed(
                    mesh = cylinderMesh,
                    x = coin.x, y = coin.y + lift, z = coin.z,
                    sx = scale, sy = scale * 0.2f, sz = scale,
                    rotX = 90f, rotY = (t * 150f + idx * 35f) % 360f,
                    r = 1.0f, g = 0.82f, b = 0.16f,
                    specPower = 48f
                )
            }
        }

        // 3D Treasure Chests with hinged lid
        for (chest in engine.chests) {
            drawChest(chest.x, chest.y, chest.z, chest.lidAngle, chest.opened)
        }

        // Obstacles
        for ((idx, obs) in engine.obstacles.withIndex()) {
            drawObstacle(obs, t, idx)
        }

        // Finish Shrine Portal
        drawFinishPortal(engine.finishX, engine.finishY, engine.finishZ, t)

        // Articulated 3D Explorer Character
        if (engine.hurtCooldown <= 0f || ((t * 14f).toInt() % 2 == 0)) {
            drawExplorer(
                x = engine.playerX,
                y = engine.playerY,
                z = engine.playerZ,
                yawRad = engine.playerYaw,
                runPhase = engine.runCycle,
                isGrounded = engine.isGrounded,
                winTime = engine.winAnimTime
            )
        }

        // 3D Particles
        for (p in engine.particles) {
            val s = (p.life * 0.35f).coerceAtLeast(0.06f)
            drawTransformed(
                mesh = gemMesh,
                x = p.x, y = p.y, z = p.z,
                sx = s, sy = s, sz = s,
                rotY = t * 240f,
                r = p.r, g = p.g, b = p.b,
                specPower = 32f
            )
        }
    }

    private fun drawIntroScene(palette: WorldPalette) {
        val t = engine.worldTime
        val camAngle = t * 0.32f
        camX = sin(camAngle) * 7.8f
        camY = 3.4f + sin(t * 0.6f) * 0.35f
        camZ = cos(camAngle) * 7.8f

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 1.0f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES20.glUniform3f(uCameraPos, camX, camY, camZ)

        // Ocean
        drawTransformed(cubeMesh, 0f, -6f, 0f, 100f, 0.4f, 100f, r = 0.04f, g = 0.14f, b = 0.30f, specPower = 30f)

        // Floating hero island
        drawTransformed(cubeMesh, 0f, -0.5f, 0f, 5.8f, 1.1f, 5.8f, r = palette.cliffR, g = palette.cliffG, b = palette.cliffB, specPower = 4f)
        drawTransformed(cubeMesh, 0f, 0.15f, 0f, 6.0f, 0.35f, 6.0f, r = palette.topR, g = palette.topG, b = palette.topB, specPower = 8f)

        // Palms & gems
        drawSceneryProp(SceneryProp3D(-2.1f, 0.3f, -1.8f, 1.15f, 0), palette)
        drawSceneryProp(SceneryProp3D(2.1f, 0.3f, -1.6f, 1.1f, 1), palette)

        // Animated opening treasure chest in center
        val lid = ((sin(t * 1.4f) + 1f) * 0.5f) * 1.1f
        drawChest(0f, 0.68f, 0.2f, lid, opened = lid > 0.4f)

        // Orbiting coins
        for (i in 0 until 8) {
            val a = t * 1.2f + i * (Math.PI.toFloat() * 2f / 8f)
            val cx = cos(a) * 2.45f
            val cz = sin(a) * 2.45f
            val cy = 1.25f + sin(t * 3f + i) * 0.22f
            drawTransformed(
                cylinderMesh, cx, cy, cz,
                sx = 0.65f, sy = 0.14f, sz = 0.65f,
                rotX = 90f, rotY = (t * 180f + i * 45f) % 360f,
                r = 1f, g = 0.84f, b = 0.18f, specPower = 48f
            )
        }

        // Explorer cheering beside chest
        drawExplorer(-1.45f, 0.32f, 1.15f, yawRad = 0.5f, runPhase = 0f, isGrounded = true, winTime = t)
    }

    private fun drawChest(x: Float, y: Float, z: Float, lidAngleRad: Float, opened: Boolean) {
        // Chest base (gold-trimmed mahogany)
        drawTransformed(cubeMesh, x, y, z, 1.05f, 0.6f, 0.78f, r = 0.56f, g = 0.31f, b = 0.12f, specPower = 12f)
        // Gold lock buckle
        drawTransformed(cubeMesh, x, y + 0.15f, z + 0.41f, 0.22f, 0.24f, 0.08f, r = 1.0f, g = 0.82f, b = 0.2f, specPower = 40f)
        // Lid (tilts back as it opens)
        val lidOffsetY = 0.36f + sin(lidAngleRad) * 0.15f
        val lidOffsetZ = -sin(lidAngleRad) * 0.28f
        drawTransformed(
            cubeMesh, x, y + lidOffsetY, z + lidOffsetZ,
            sx = 1.08f, sy = 0.24f, sz = 0.80f,
            rotX = Math.toDegrees(-lidAngleRad.toDouble()).toFloat(),
            r = 0.96f, g = 0.74f, b = 0.18f, specPower = 36f
        )
        // Glowing emerald gem inside when open
        if (opened) {
            drawTransformed(
                gemMesh, x, y + 0.42f, z,
                sx = 0.42f, sy = 0.48f, sz = 0.42f,
                rotY = (engine.worldTime * 120f) % 360f,
                r = 0.12f, g = 0.95f, b = 0.62f, specPower = 60f
            )
        }
    }

    private fun drawObstacle(obs: Obstacle3D, t: Float, idx: Int) {
        when (engine.currentLevel.world) {
            WorldTheme.GREEN_ISLAND -> {
                // Spiked wooden barrel
                drawTransformed(cylinderMesh, obs.x, obs.y, obs.z, 1.05f, 1.0f, 1.05f, rotZ = (t * 160f) % 360f, r = 0.62f, g = 0.28f, b = 0.16f, specPower = 10f)
                drawTransformed(coneMesh, obs.x, obs.y + 0.55f, obs.z, 0.6f, 0.6f, 0.6f, r = 0.95f, g = 0.25f, b = 0.30f, specPower = 20f)
            }
            WorldTheme.DESERT_ADVENTURE -> {
                // Rolling canyon boulder
                drawTransformed(sphereMesh, obs.x, obs.y, obs.z, 1.15f, 1.15f, 1.15f, rotZ = (t * 200f) % 360f, r = 0.78f, g = 0.38f, b = 0.22f, specPower = 8f)
            }
            WorldTheme.SNOW_MOUNTAINS -> {
                // Ice spike crystal
                drawTransformed(coneMesh, obs.x, obs.y, obs.z, 1.0f, 1.35f, 1.0f, rotY = (t * 90f) % 360f, r = 0.42f, g = 0.85f, b = 1.0f, specPower = 50f)
            }
            WorldTheme.JUNGLE_ADVENTURE -> {
                // Ancient totem block
                drawTransformed(cubeMesh, obs.x, obs.y + 0.1f, obs.z, 0.95f, 1.35f, 0.95f, rotY = (t * 70f + idx * 20f) % 360f, r = 0.88f, g = 0.28f, b = 0.22f, specPower = 16f)
            }
            WorldTheme.SPACE_ADVENTURE -> {
                // Plasma orb
                drawTransformed(gemMesh, obs.x, obs.y + 0.1f, obs.z, 1.15f, 1.15f, 1.15f, rotY = (t * 220f) % 360f, r = 1.0f, g = 0.22f, b = 0.58f, specPower = 60f)
            }
        }
    }

    private fun drawSceneryProp(prop: SceneryProp3D, palette: WorldPalette) {
        val s = prop.scale
        when (engine.currentLevel.world) {
            WorldTheme.GREEN_ISLAND -> {
                drawTransformed(cylinderMesh, prop.x, prop.y + 0.7f * s, prop.z, 0.28f * s, 1.4f * s, 0.28f * s, r = 0.48f, g = 0.30f, b = 0.16f, specPower = 4f)
                drawTransformed(sphereMesh, prop.x, prop.y + 1.5f * s, prop.z, 1.25f * s, 0.9f * s, 1.25f * s, r = 0.12f, g = 0.72f, b = 0.32f, specPower = 10f)
            }
            WorldTheme.DESERT_ADVENTURE -> {
                if (prop.kind == 0) {
                    drawTransformed(cylinderMesh, prop.x, prop.y + 0.65f * s, prop.z, 0.36f * s, 1.3f * s, 0.36f * s, r = 0.18f, g = 0.68f, b = 0.34f, specPower = 8f)
                } else {
                    drawTransformed(coneMesh, prop.x, prop.y + 0.75f * s, prop.z, 1.2f * s, 1.5f * s, 1.2f * s, r = 0.88f, g = 0.66f, b = 0.32f, specPower = 10f)
                }
            }
            WorldTheme.SNOW_MOUNTAINS -> {
                drawTransformed(coneMesh, prop.x, prop.y + 0.8f * s, prop.z, 1.1f * s, 1.6f * s, 1.1f * s, r = 0.14f, g = 0.44f, b = 0.48f, specPower = 8f)
                drawTransformed(coneMesh, prop.x, prop.y + 1.25f * s, prop.z, 0.75f * s, 0.9f * s, 0.75f * s, r = 0.92f, g = 0.96f, b = 1.0f, specPower = 20f)
            }
            WorldTheme.JUNGLE_ADVENTURE -> {
                drawTransformed(cubeMesh, prop.x, prop.y + 0.75f * s, prop.z, 0.5f * s, 1.5f * s, 0.5f * s, r = 0.34f, g = 0.46f, b = 0.38f, specPower = 6f)
                drawTransformed(sphereMesh, prop.x, prop.y + 1.55f * s, prop.z, 1.1f * s, 0.75f * s, 1.1f * s, r = 0.08f, g = 0.64f, b = 0.36f, specPower = 10f)
            }
            WorldTheme.SPACE_ADVENTURE -> {
                drawTransformed(gemMesh, prop.x, prop.y + 0.9f * s, prop.z, 0.75f * s, 1.4f * s, 0.75f * s, rotY = (engine.worldTime * 40f) % 360f, r = 0.68f, g = 0.32f, b = 0.98f, specPower = 48f)
            }
        }
    }

    private fun drawFinishPortal(x: Float, y: Float, z: Float, t: Float) {
        // Left & Right Golden Arch Pillars
        drawTransformed(cubeMesh, x - 1.25f, y + 1.25f, z, 0.42f, 2.5f, 0.42f, r = 0.96f, g = 0.75f, b = 0.2f, specPower = 40f)
        drawTransformed(cubeMesh, x + 1.25f, y + 1.25f, z, 0.42f, 2.5f, 0.42f, r = 0.96f, g = 0.75f, b = 0.2f, specPower = 40f)
        // Top Arch Crossbar
        drawTransformed(cubeMesh, x, y + 2.65f, z, 3.0f, 0.46f, 0.5f, r = 1.0f, g = 0.84f, b = 0.26f, specPower = 44f)
        // Spinning Portal Energy Crystal inside
        drawTransformed(
            gemMesh, x, y + 1.35f, z,
            sx = 1.15f, sy = 1.55f, sz = 0.35f,
            rotY = (t * 140f) % 360f,
            r = 0.14f, g = 0.94f, b = 0.66f, specPower = 64f
        )
    }

    private fun drawExplorer(
        x: Float,
        y: Float,
        z: Float,
        yawRad: Float,
        runPhase: Float,
        isGrounded: Boolean,
        winTime: Float
    ) {
        val yawDeg = Math.toDegrees(yawRad.toDouble()).toFloat()
        val bob = if (winTime > 0f) abs(sin(winTime * 6f)) * 0.45f else if (isGrounded) abs(sin(runPhase * 2f)) * 0.08f else 0f
        val armSwing = if (winTime > 0f) 140f else if (!isGrounded) 50f else sin(runPhase) * 38f
        val legSwing = if (winTime > 0f) sin(winTime * 8f) * 20f else if (!isGrounded) 25f else sin(runPhase) * 42f

        val baseY = y + bob
        val sinY = sin(yawRad)
        val cosY = cos(yawRad)

        // Torso (Royal Sapphire Tunic)
        drawTransformed(cubeMesh, x, baseY + 0.76f, z, 0.56f, 0.66f, 0.34f, rotY = yawDeg, r = 0.16f, g = 0.42f, b = 0.94f, specPower = 18f)
        // Gold Compass Belt/Badge
        drawTransformed(
            cubeMesh,
            x + sinY * 0.19f, baseY + 0.72f, z + cosY * 0.19f,
            0.22f, 0.22f, 0.08f, rotY = yawDeg, r = 1.0f, g = 0.82f, b = 0.2f, specPower = 42f
        )
        // Explorer Backpack
        drawTransformed(
            cubeMesh,
            x - sinY * 0.24f, baseY + 0.78f, z - cosY * 0.24f,
            0.40f, 0.44f, 0.20f, rotY = yawDeg, r = 0.55f, g = 0.32f, b = 0.14f, specPower = 8f
        )
        // Head
        drawTransformed(sphereMesh, x, baseY + 1.32f, z, 0.48f, 0.48f, 0.48f, rotY = yawDeg, r = 0.98f, g = 0.80f, b = 0.66f, specPower = 12f)
        // Explorer Cap / Crown Band
        drawTransformed(cylinderMesh, x, baseY + 1.52f, z, 0.54f, 0.16f, 0.54f, rotY = yawDeg, r = 0.95f, g = 0.74f, b = 0.16f, specPower = 32f)

        // Left & Right Arms
        val sideX = cosY * 0.38f
        val sideZ = -sinY * 0.38f
        drawTransformed(cubeMesh, x - sideX, baseY + 0.76f, z - sideZ, 0.18f, 0.52f, 0.18f, rotY = yawDeg, rotX = armSwing, r = 0.22f, g = 0.50f, b = 0.98f, specPower = 12f)
        drawTransformed(cubeMesh, x + sideX, baseY + 0.76f, z + sideZ, 0.18f, 0.52f, 0.18f, rotY = yawDeg, rotX = -armSwing, r = 0.22f, g = 0.50f, b = 0.98f, specPower = 12f)

        // Left & Right Legs
        val legSideX = cosY * 0.15f
        val legSideZ = -sinY * 0.15f
        drawTransformed(cubeMesh, x - legSideX, baseY + 0.24f, z - legSideZ, 0.20f, 0.48f, 0.22f, rotY = yawDeg, rotX = -legSwing, r = 0.22f, g = 0.26f, b = 0.38f, specPower = 8f)
        drawTransformed(cubeMesh, x + legSideX, baseY + 0.24f, z + legSideZ, 0.20f, 0.48f, 0.22f, rotY = yawDeg, rotX = legSwing, r = 0.22f, g = 0.26f, b = 0.38f, specPower = 8f)
    }

    private fun drawTransformed(
        mesh: MeshData,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        r: Float, g: Float, b: Float,
        specPower: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)

        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(uColor, r, g, b)
        GLES20.glUniform1f(uSpecPower, specPower)

        val buf = mesh.buffer
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, 24, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 24, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    private data class WorldPalette(
        val skyR: Float, val skyG: Float, val skyB: Float,
        val seaR: Float, val seaG: Float, val seaB: Float,
        val topR: Float, val topG: Float, val topB: Float,
        val cliffR: Float, val cliffG: Float, val cliffB: Float
    )

    private fun worldPalette(world: WorldTheme): WorldPalette = when (world) {
        WorldTheme.GREEN_ISLAND -> WorldPalette(
            skyR = 0.08f, skyG = 0.24f, skyB = 0.44f,
            seaR = 0.05f, seaG = 0.46f, seaB = 0.56f,
            topR = 0.16f, topG = 0.78f, topB = 0.38f,
            cliffR = 0.48f, cliffG = 0.34f, cliffB = 0.22f
        )
        WorldTheme.DESERT_ADVENTURE -> WorldPalette(
            skyR = 0.34f, skyG = 0.18f, skyB = 0.26f,
            seaR = 0.76f, seaG = 0.54f, seaB = 0.24f,
            topR = 0.96f, topG = 0.78f, topB = 0.38f,
            cliffR = 0.68f, cliffG = 0.42f, cliffB = 0.22f
        )
        WorldTheme.SNOW_MOUNTAINS -> WorldPalette(
            skyR = 0.09f, skyG = 0.17f, skyB = 0.36f,
            seaR = 0.16f, seaG = 0.32f, seaB = 0.50f,
            topR = 0.92f, topG = 0.97f, topB = 1.0f,
            cliffR = 0.34f, cliffG = 0.46f, cliffB = 0.62f
        )
        WorldTheme.JUNGLE_ADVENTURE -> WorldPalette(
            skyR = 0.05f, skyG = 0.22f, skyB = 0.20f,
            seaR = 0.04f, seaG = 0.26f, seaB = 0.18f,
            topR = 0.10f, topG = 0.66f, topB = 0.42f,
            cliffR = 0.26f, cliffG = 0.32f, cliffB = 0.28f
        )
        WorldTheme.SPACE_ADVENTURE -> WorldPalette(
            skyR = 0.05f, skyG = 0.04f, skyB = 0.14f,
            seaR = 0.03f, seaG = 0.02f, seaB = 0.08f,
            topR = 0.36f, topG = 0.24f, topB = 0.68f,
            cliffR = 0.14f, cliffG = 0.16f, cliffB = 0.30f
        )
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uColor;
            uniform vec3 uFogColor;
            uniform vec3 uCameraPos;
            uniform float uSpecPower;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            void main() {
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uLightDir);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 H = normalize(L + V);

                float diff = max(dot(N, L), 0.0);
                float hemi = 0.36 + 0.18 * N.y;
                float spec = pow(max(dot(N, H), 0.0), max(uSpecPower, 1.0)) * 0.45;

                vec3 litColor = uColor * (hemi + diff * 0.72) + vec3(1.0, 0.96, 0.85) * spec;
                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp((dist - 24.0) / 72.0, 0.0, 0.88);
                vec3 finalColor = mix(litColor, uFogColor, fogFactor);
                gl_FragColor = vec4(finalColor, 1.0);
            }
        """
    }
}

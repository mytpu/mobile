package com.example.mytpu

import android.content.Context
import android.content.res.AssetManager
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Нативная 3D-сцена кампуса на OpenGL ES 2.0: геометрия и материалы взяты из
 * campus.glb (уменьшенная копия лежит в assets/campus.bin), камера, свет и подсветка
 * повторяют src/map/scene.ts и campus.ts сайта.
 */
internal class CampusGLView(context: Context) : GLSurfaceView(context) {
    private val renderer = CampusGLRenderer(context.assets) { requestRender() }
    var onPick: ((String?) -> Unit)? = null
    var onLongPick: ((String?) -> Unit)? = null

    private val scale = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            renderer.zoomBy(detector.scaleFactor)
            requestRender()
            return true
        }
    })
    private val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true
        override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
            if (!scale.isInProgress) {
                renderer.orbit(dx, dy)
                requestRender()
            }
            return true
        }
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            val id = renderer.pick(e.x, e.y)
            post { onPick?.invoke(id) }
            return true
        }
        override fun onLongPress(e: MotionEvent) {
            val id = renderer.pick(e.x, e.y)
            post { onLongPick?.invoke(id) }
        }
    })

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(MsaaConfigChooser())
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    fun setDark(dark: Boolean) {
        if (renderer.dark == dark) return
        renderer.dark = dark
        requestRender()
    }

    fun setSelected(id: String?) {
        renderer.setSelected(id)
        requestRender()
    }

    /** Дуга маршрута между корпусами; null/null или неизвестный корпус — дуги нет. */
    fun setRoute(from: String?, to: String?) {
        renderer.setRoute(from, to)
        requestRender()
    }

    fun resetView() {
        renderer.resetView()
        requestRender()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        scale.onTouchEvent(event)
        gestures.onTouchEvent(event)
        return true
    }
}

/** RGBA8888 + depth 24 + MSAA ×4 (если устройство не умеет — честный откат без MSAA). */
private class MsaaConfigChooser : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        fun find(samples: Int, depth: Int): EGLConfig? {
            val extra = if (samples > 0) {
                intArrayOf(EGL10.EGL_SAMPLE_BUFFERS, 1, EGL10.EGL_SAMPLES, samples)
            } else intArrayOf()
            val attrs = intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_SURFACE_TYPE, EGL10.EGL_WINDOW_BIT,
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8,
                EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, depth, EGL10.EGL_STENCIL_SIZE, 0,
                *extra,
                EGL10.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val count = IntArray(1)
            return if (egl.eglChooseConfig(display, attrs, configs, 1, count) && count[0] > 0) {
                configs[0]
            } else null
        }
        find(4, 24)?.let { return it }
        find(0, 24)?.let { return it }
        find(0, 16)?.let { return it }
        throw IllegalArgumentException("Подходящий EGLConfig не найден")
    }
}

private data class DrawCall(val startIndex: Int, val indexCount: Int, val material: Int, val node: Int)

private class CampusGLRenderer(
    private val assets: AssetManager,
    private val requestFrame: () -> Unit
) : GLSurfaceView.Renderer {
    @Volatile var dark = true
    @Volatile var selectedId: String? = null
    @Volatile private var routeArray: FloatArray? = null

    private var width = 1
    private var height = 1
    private val lock = Any()

    // Камера как в scene.ts: стартовый обзор OVERVIEW_POS × 0.74 для узкого экрана.
    private var camX = 666f
    private var camY = 828.8f
    private var camZ = 799.2f
    private var targetX = 0f
    private var targetY = 20f
    private var targetZ = -20f
    private var flying = false
    private var flyToCamX = camX
    private var flyToCamY = camY
    private var flyToCamZ = camZ
    private var flyToTargetX = targetX
    private var flyToTargetY = targetY
    private var flyToTargetZ = targetZ
    private var lastFrameNanos = 0L
    private val fov = 46f

    private val view = FloatArray(16)
    private val projection = FloatArray(16)
    private val mvp = FloatArray(16)

    private var program = 0
    private var aPosition = 0
    private var aNormal = 0
    private var uMvp = 0
    private var uColor = 0
    private var uLightDir = 0
    private var uHemi = 0
    private var uSun = 0

    private var vertexBuffer = 0
    private var indexBuffer = 0
    private var groundBuffer = 0
    private var routeBuffer = 0
    private var uploadedRoute: FloatArray? = null

    private var routeProgram = 0
    private var routePosition = 0
    private var routeMvp = 0
    private var routeColor = 0

    private var vertices: FloatArray = FloatArray(0)
    private var indices: ShortArray = ShortArray(0)
    private var materials: FloatArray = FloatArray(0)
    private var draws: List<DrawCall> = emptyList()

    private val colorScratch = FloatArray(3)
    private val pbrPaleTintLight = linearColor(0x7FD49C)
    private val pbrPaleTintDark = linearColor(0x62CF84)
    private val pbrDarkTintLight = linearColor(0x075425)
    private val pbrDarkTintDark = linearColor(0x0A6E32)
    private val pbrPaleEmLight = linearColor(0x8AE0A6)
    private val pbrPaleEmDark = linearColor(0x45B869)
    private val pbrDarkEmLight = linearColor(0x043617)
    private val pbrDarkEmDark = linearColor(0x064D21)

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosition = GLES20.glGetAttribLocation(program, "aPosition")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uHemi = GLES20.glGetUniformLocation(program, "uHemi")
        uSun = GLES20.glGetUniformLocation(program, "uSun")
        routeProgram = createProgram(ROUTE_VERTEX_SHADER, ROUTE_FRAGMENT_SHADER)
        routePosition = GLES20.glGetAttribLocation(routeProgram, "aPosition")
        routeMvp = GLES20.glGetUniformLocation(routeProgram, "uMvp")
        routeColor = GLES20.glGetUniformLocation(routeProgram, "uColor")
        loadMesh()
        val ids = IntArray(4)
        GLES20.glGenBuffers(3, ids, 0)
        vertexBuffer = ids[0]
        indexBuffer = ids[1]
        groundBuffer = ids[2]
        GLES20.glGenBuffers(1, ids, 3)
        routeBuffer = ids[3]
        uploadedRoute = null

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vertexBuffer)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER, vertices.size * 4,
            floatBuffer(vertices), GLES20.GL_STATIC_DRAW
        )
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, indexBuffer)
        GLES20.glBufferData(
            GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2,
            shortBuffer(indices), GLES20.GL_STATIC_DRAW
        )
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, groundBuffer)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER, GROUND.size * 4,
            floatBuffer(GROUND), GLES20.GL_STATIC_DRAW
        )
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        width = w.coerceAtLeast(1)
        height = h.coerceAtLeast(1)
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val sky = if (dark) SKY_DARK else SKY_LIGHT
        GLES20.glClearColor(sky[0] / 255f, sky[1] / 255f, sky[2] / 255f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val keepFlying = synchronized(lock) {
            advanceFlight()
            rebuildMvp()
            flying
        }
        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0)
        GLES20.glUniform3f(uLightDir, 0.465f, 0.690f, 0.555f)
        GLES20.glUniform1f(uHemi, if (dark) 0.5f else 1.15f)
        GLES20.glUniform1f(uSun, if (dark) 0.75f else 2.1f)

        // Земля (как plane 3400×3400 в сцене сайта).
        val ground = if (dark) GROUND_DARK else GROUND_LIGHT
        GLES20.glUniform3f(
            uColor,
            srgbToLinear(ground[0]), srgbToLinear(ground[1]), srgbToLinear(ground[2])
        )
        bindAttribs(groundBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)

        bindAttribs(vertexBuffer)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, indexBuffer)
        for (draw in draws) {
            val nodeId = CAMPUS_MODEL_NODE_IDS.getOrNull(draw.node) ?: ""
            fillColor(draw.material, nodeId)
            GLES20.glUniform3f(uColor, colorScratch[0], colorScratch[1], colorScratch[2])
            GLES20.glDrawElements(
                GLES20.GL_TRIANGLES, draw.indexCount, GLES20.GL_UNSIGNED_SHORT,
                draw.startIndex * 2
            )
        }
        drawRoute()
        if (keepFlying) requestFrame()
    }

    /** Линия маршрута в экранном пространстве GL: цвет как ACCENT на сайте, прозрачность 0.85. */
    private fun drawRoute() {
        val route = routeArray ?: return
        if (route !== uploadedRoute) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, routeBuffer)
            GLES20.glBufferData(
                GLES20.GL_ARRAY_BUFFER, route.size * 4,
                floatBuffer(route), GLES20.GL_DYNAMIC_DRAW
            )
            uploadedRoute = route
        }
        val accent = if (dark) ROUTE_ACCENT_DARK else ROUTE_ACCENT_LIGHT
        GLES20.glUseProgram(routeProgram)
        GLES20.glUniformMatrix4fv(routeMvp, 1, false, mvp, 0)
        GLES20.glUniform4f(
            routeColor,
            accent[0] / 255f, accent[1] / 255f, accent[2] / 255f, 0.85f
        )
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, routeBuffer)
        GLES20.glEnableVertexAttribArray(routePosition)
        GLES20.glVertexAttribPointer(routePosition, 3, GLES20.GL_FLOAT, false, 12, 0)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glLineWidth(3f)
        GLES20.glDrawArrays(GLES20.GL_LINE_STRIP, 0, route.size / 3)
        GLES20.glLineWidth(1f)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDisableVertexAttribArray(routePosition)
    }

    fun setRoute(from: String?, to: String?) {
        routeArray = routePoints(from, to)
    }

    fun orbit(dx: Float, dy: Float) {
        synchronized(lock) {
            flying = false
            val ox = camX - targetX
            val oy = camY - targetY
            val oz = camZ - targetZ
            val radius = sqrt(ox * ox + oy * oy + oz * oz).coerceAtLeast(1f)
            var yaw = atan2(ox, oz)
            var elevation = asin((oy / radius).coerceIn(-1f, 1f))
            yaw += dx * 0.0055f
            elevation = (elevation - dy * 0.005f).coerceIn(0.18f, 1.32f)
            camX = targetX + radius * cos(elevation) * sin(yaw)
            camY = targetY + radius * sin(elevation)
            camZ = targetZ + radius * cos(elevation) * cos(yaw)
        }
    }

    fun zoomBy(factor: Float) {
        synchronized(lock) {
            flying = false
            val ox = camX - targetX
            val oy = camY - targetY
            val oz = camZ - targetZ
            val current = sqrt(ox * ox + oy * oy + oz * oz).coerceAtLeast(1f)
            val next = (current / factor).coerceIn(50f, 1600f)
            val k = next / current
            camX = targetX + ox * k
            camY = targetY + oy * k
            camZ = targetZ + oz * k
        }
    }

    fun resetView() {
        synchronized(lock) {
            flyTo(666f, 828.8f, 799.2f, 0f, 20f, -20f)
        }
    }

    fun setSelected(id: String?) {
        if (selectedId == id) return
        selectedId = id
        synchronized(lock) {
            val building = id?.let { CAMPUS_BUILDINGS_3D.firstOrNull { b -> b.id == it } }
            if (building == null) {
                flyTo(666f, 828.8f, 799.2f, 0f, 20f, -20f)
            } else {
                val radius = maxOf(building.w, building.d, 36f)
                val distance = (radius * 2.6f).coerceIn(120f, 720f)
                val px = building.x + 0.465f * distance
                val py = maxOf(building.y + 0.690f * distance, building.y + building.h + 60f)
                val pz = building.z + 0.555f * distance
                flyTo(px, py, pz, building.x, building.y, building.z)
            }
        }
    }

    private fun flyTo(cx: Float, cy: Float, cz: Float, tx: Float, ty: Float, tz: Float) {
        flyToCamX = cx
        flyToCamY = cy
        flyToCamZ = cz
        flyToTargetX = tx
        flyToTargetY = ty
        flyToTargetZ = tz
        lastFrameNanos = System.nanoTime()
        flying = true
    }

    private fun advanceFlight() {
        if (!flying) return
        val now = System.nanoTime()
        val delta = ((now - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.1f)
        lastFrameNanos = now
        val factor = 1f - exp(-delta * 3.2f)
        camX += (flyToCamX - camX) * factor
        camY += (flyToCamY - camY) * factor
        camZ += (flyToCamZ - camZ) * factor
        targetX += (flyToTargetX - targetX) * factor
        targetY += (flyToTargetY - targetY) * factor
        targetZ += (flyToTargetZ - targetZ) * factor
        val dx = camX - flyToCamX
        val dy = camY - flyToCamY
        val dz = camZ - flyToCamZ
        if (dx * dx + dy * dy + dz * dz < 4f) {
            camX = flyToCamX
            camY = flyToCamY
            camZ = flyToCamZ
            targetX = flyToTargetX
            targetY = flyToTargetY
            targetZ = flyToTargetZ
            flying = false
        }
    }

    /** Ближайший корпус под точкой касания: проекция его габарита на экран. */
    fun pick(sx: Float, sy: Float): String? {
        val localMvp = synchronized(lock) {
            rebuildMvp()
            mvp.copyOf()
        }
        var bestId: String? = null
        var bestScore = Float.MAX_VALUE
        val out = FloatArray(4)
        for (building in CAMPUS_BUILDINGS_3D) {
            var minX = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            for (ix in -1..1 step 2) {
                for (iy in -1..1 step 2) {
                    for (iz in -1..1 step 2) {
                        val x = building.x + ix * building.w / 2f
                        val y = building.y + iy * building.h / 2f
                        val z = building.z + iz * building.d / 2f
                        Matrix.multiplyMV(
                            out, 0, localMvp, 0,
                            floatArrayOf(x, y, z, 1f), 0
                        )
                        if (out[3] <= 0f) continue
                        val ndcX = out[0] / out[3]
                        val ndcY = out[1] / out[3]
                        val px = (ndcX * 0.5f + 0.5f) * width
                        val py = (1f - (ndcY * 0.5f + 0.5f)) * height
                        minX = minOf(minX, px)
                        maxX = maxOf(maxX, px)
                        minY = minOf(minY, py)
                        maxY = maxOf(maxY, py)
                    }
                }
            }
            if (sx < minX - 12f || sx > maxX + 12f || sy < minY - 12f || sy > maxY + 12f) continue
            val cx = (minX + maxX) / 2f
            val cy = (minY + maxY) / 2f
            val score = (sx - cx) * (sx - cx) + (sy - cy) * (sy - cy)
            if (score < bestScore) {
                bestScore = score
                bestId = building.id
            }
        }
        return bestId
    }

    private fun rebuildMvp() {
        Matrix.setLookAtM(view, 0, camX, camY, camZ, targetX, targetY, targetZ, 0f, 1f, 0f)
        Matrix.perspectiveM(projection, 0, fov, width.toFloat() / height, 2f, 6000f)
        Matrix.multiplyMM(mvp, 0, projection, 0, view, 0)
    }

    private fun bindAttribs(buffer: Int) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, 24, 0)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 24, 12)
    }

    private fun fillColor(material: Int, nodeId: String) {
        val base = materials
        val offset = material * 4
        val r = base.getOrElse(offset) { 0.8f }
        val g = base.getOrElse(offset + 1) { 0.8f }
        val b = base.getOrElse(offset + 2) { 0.8f }
        if (nodeId.startsWith("env_")) {
            val scale = if (dark) 0.3f else 0.98f
            colorScratch[0] = r * scale
            colorScratch[1] = g * scale
            colorScratch[2] = b * scale
            return
        }
        val active = nodeId == selectedId
        val baseScale = if (dark) 0.48f else 1f
        val tint = when {
            active && dark -> pbrDarkTintDark
            active -> pbrDarkTintLight
            dark -> pbrPaleTintDark
            else -> pbrPaleTintLight
        }
        val mix = if (active) 0.72f else 0.34f
        val emissive = when {
            active && dark -> pbrDarkEmDark
            active -> pbrDarkEmLight
            dark -> pbrPaleEmDark
            else -> pbrPaleEmLight
        }
        val intensity = if (active) 0.22f else 0.14f
        colorScratch[0] = r * baseScale * (1f - mix) + tint[0] * mix + emissive[0] * intensity
        colorScratch[1] = g * baseScale * (1f - mix) + tint[1] * mix + emissive[1] * intensity
        colorScratch[2] = b * baseScale * (1f - mix) + tint[2] * mix + emissive[2] * intensity
    }

    private fun loadMesh() {
        val bytes = assets.open("campus.bin").use { it.readBytes() }
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = ByteArray(8)
        buf.get(magic)
        val vertexCount = buf.int
        val indexCount = buf.int
        val drawCount = buf.int
        val materialCount = buf.int
        val nodeCount = buf.int
        materials = FloatArray(materialCount * 4) { buf.float }
        vertices = FloatArray(vertexCount * 6) { buf.float }
        indices = ShortArray(indexCount) { buf.int.toShort() }
        draws = List(drawCount) {
            DrawCall(buf.int, buf.int, buf.int, buf.int)
        }
        if (nodeCount != CAMPUS_MODEL_NODE_IDS.size) {
            throw IllegalStateException("campus.bin: nodes $nodeCount != ${CAMPUS_MODEL_NODE_IDS.size}")
        }
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vs = compile(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        return program
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw IllegalStateException("GLSL compile failed: $log")
        }
        return shader
    }

    private fun floatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
            .asFloatBuffer().apply { put(data); position(0) }

    private fun shortBuffer(data: ShortArray): ShortBuffer =
        ByteBuffer.allocateDirect(data.size * 2).order(ByteOrder.nativeOrder())
            .asShortBuffer().apply { put(data); position(0) }

    private fun srgbToLinear(c: Float): Float = (c / 255f).pow(2.2f)

    private fun linearColor(rgb: Int): FloatArray = floatArrayOf(
        srgbToLinear(((rgb shr 16) and 255).toFloat()),
        srgbToLinear(((rgb shr 8) and 255).toFloat()),
        srgbToLinear((rgb and 255).toFloat())
    )

    companion object {
        private val SKY_LIGHT = floatArrayOf(226f, 233f, 230f)
        private val SKY_DARK = floatArrayOf(11f, 11f, 13f)
        private val GROUND_LIGHT = floatArrayOf(233f, 238f, 235f)
        private val GROUND_DARK = floatArrayOf(18f, 18f, 20f)
        private val ROUTE_ACCENT_LIGHT = floatArrayOf(0f, 122f, 55f)
        private val ROUTE_ACCENT_DARK = floatArrayOf(47f, 203f, 83f)

        private val GROUND = floatArrayOf(
            -1700f, -0.5f, -1700f, 0f, 1f, 0f,
            1700f, -0.5f, -1700f, 0f, 1f, 0f,
            1700f, -0.5f, 1700f, 0f, 1f, 0f,
            -1700f, -0.5f, -1700f, 0f, 1f, 0f,
            1700f, -0.5f, 1700f, 0f, 1f, 0f,
            -1700f, -0.5f, 1700f, 0f, 1f, 0f
        )

        private val VERTEX_SHADER = """
            uniform mat4 uMvp;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vNormal;
            void main() {
                vNormal = aNormal;
                gl_Position = uMvp * vec4(aPosition, 1.0);
            }
        """.trimIndent()

        private val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec3 vNormal;
            uniform vec3 uColor;
            uniform vec3 uLightDir;
            uniform float uHemi;
            uniform float uSun;
            void main() {
                vec3 n = normalize(vNormal);
                float hemiMix = n.y * 0.5 + 0.5;
                float sun = max(dot(n, normalize(uLightDir)), 0.0);
                vec3 lit = uColor * (uHemi * hemiMix + uSun * sun) * 0.3183;
                gl_FragColor = vec4(pow(clamp(lit, 0.0, 1.0), vec3(1.0 / 2.2)), 1.0);
            }
        """.trimIndent()

        private val ROUTE_VERTEX_SHADER = """
            uniform mat4 uMvp;
            attribute vec3 aPosition;
            void main() {
                gl_Position = uMvp * vec4(aPosition, 1.0);
            }
        """.trimIndent()

        private val ROUTE_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """.trimIndent()
    }
}

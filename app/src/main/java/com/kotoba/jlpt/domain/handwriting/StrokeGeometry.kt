package com.kotoba.jlpt.domain.handwriting

import com.kotoba.jlpt.core.model.ValidationStrictness
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class StrokePoint(val x: Float, val y: Float)

data class StrokeValidationResult(
    val accepted: Boolean,
    val score: Float,
    val feedback: String,
    val isReversed: Boolean = false,
)

/**
 * Pure-Kotlin SVG path parser supporting KanjiVG's subset (M, m, L, l, H, h, V, v, C, c, S, s, Q, q, Z, z)
 * and geometric stroke validator operating in KanjiVG's 109x109 reference coordinate space.
 *
 * Note: Geometric validation checks stroke order, start/end position, path proximity, and direction.
 * It is NOT a certified handwriting recognition model.
 */
object StrokeGeometry {
    const val REF_SIZE = 109f
    private val TOKEN_RE = Regex("""[MmLlHhVvCcSsQqZz]|-?\d*\.?\d+(?:[eE][-+]?\d+)?""")

    fun sampleSvgPath(pathData: String, stepsPerCurve: Int = 10): List<StrokePoint> {
        val tokens = TOKEN_RE.findAll(pathData).map { it.value }.toList()
        val points = mutableListOf<StrokePoint>()
        var i = 0
        var cmd = ' '
        var cx = 0f
        var cy = 0f
        var startX = 0f
        var startY = 0f
        var lastCtrlX = 0f
        var lastCtrlY = 0f

        fun isCommand(tok: String): Boolean = tok.length == 1 && tok[0].isLetter()
        fun nextFloat(): Float = tokens[i++].toFloat()

        while (i < tokens.size) {
            if (isCommand(tokens[i])) {
                cmd = tokens[i++][0]
            }
            when (cmd) {
                'M', 'm' -> {
                    val x = nextFloat()
                    val y = nextFloat()
                    if (cmd == 'm') { cx += x; cy += y } else { cx = x; cy = y }
                    startX = cx; startY = cy
                    points.add(StrokePoint(cx, cy))
                    cmd = if (cmd == 'm') 'l' else 'L'
                }
                'L', 'l' -> {
                    val x = nextFloat()
                    val y = nextFloat()
                    val nx = if (cmd == 'l') cx + x else x
                    val ny = if (cmd == 'l') cy + y else y
                    appendLine(points, cx, cy, nx, ny, 4)
                    cx = nx; cy = ny
                    lastCtrlX = cx; lastCtrlY = cy
                }
                'H', 'h' -> {
                    val x = nextFloat()
                    val nx = if (cmd == 'h') cx + x else x
                    appendLine(points, cx, cy, nx, cy, 4)
                    cx = nx
                    lastCtrlX = cx; lastCtrlY = cy
                }
                'V', 'v' -> {
                    val y = nextFloat()
                    val ny = if (cmd == 'v') cy + y else y
                    appendLine(points, cx, cy, cx, ny, 4)
                    cy = ny
                    lastCtrlX = cx; lastCtrlY = cy
                }
                'C', 'c' -> {
                    val x1 = nextFloat(); val y1 = nextFloat()
                    val x2 = nextFloat(); val y2 = nextFloat()
                    val x3 = nextFloat(); val y3 = nextFloat()
                    val ax1 = if (cmd == 'c') cx + x1 else x1
                    val ay1 = if (cmd == 'c') cy + y1 else y1
                    val ax2 = if (cmd == 'c') cx + x2 else x2
                    val ay2 = if (cmd == 'c') cy + y2 else y2
                    val ax3 = if (cmd == 'c') cx + x3 else x3
                    val ay3 = if (cmd == 'c') cy + y3 else y3
                    appendCubic(points, cx, cy, ax1, ay1, ax2, ay2, ax3, ay3, stepsPerCurve)
                    lastCtrlX = ax2; lastCtrlY = ay2
                    cx = ax3; cy = ay3
                }
                'S', 's' -> {
                    val rx = 2 * cx - lastCtrlX
                    val ry = 2 * cy - lastCtrlY
                    val x2 = nextFloat(); val y2 = nextFloat()
                    val x3 = nextFloat(); val y3 = nextFloat()
                    val ax2 = if (cmd == 's') cx + x2 else x2
                    val ay2 = if (cmd == 's') cy + y2 else y2
                    val ax3 = if (cmd == 's') cx + x3 else x3
                    val ay3 = if (cmd == 's') cy + y3 else y3
                    appendCubic(points, cx, cy, rx, ry, ax2, ay2, ax3, ay3, stepsPerCurve)
                    lastCtrlX = ax2; lastCtrlY = ay2
                    cx = ax3; cy = ay3
                }
                'Q', 'q' -> {
                    val x1 = nextFloat(); val y1 = nextFloat()
                    val x2 = nextFloat(); val y2 = nextFloat()
                    val ax1 = if (cmd == 'q') cx + x1 else x1
                    val ay1 = if (cmd == 'q') cy + y1 else y1
                    val ax2 = if (cmd == 'q') cx + x2 else x2
                    val ay2 = if (cmd == 'q') cy + y2 else y2
                    appendQuadratic(points, cx, cy, ax1, ay1, ax2, ay2, stepsPerCurve)
                    lastCtrlX = ax1; lastCtrlY = ay1
                    cx = ax2; cy = ay2
                }
                'Z', 'z' -> {
                    appendLine(points, cx, cy, startX, startY, 3)
                    cx = startX; cy = startY
                }
                else -> i++
            }
        }
        return resamplePolyline(points, 24)
    }

    fun normalizeUserStroke(
        rawPoints: List<StrokePoint>,
        canvasWidth: Float,
        canvasHeight: Float,
    ): List<StrokePoint> {
        if (rawPoints.isEmpty() || canvasWidth <= 0f || canvasHeight <= 0f) return emptyList()
        return rawPoints.map { pt ->
            StrokePoint(
                x = (pt.x / canvasWidth) * REF_SIZE,
                y = (pt.y / canvasHeight) * REF_SIZE,
            )
        }
    }

    fun validateStroke(
        userPointsNormalized: List<StrokePoint>,
        referencePoints: List<StrokePoint>,
        strictness: ValidationStrictness,
    ): StrokeValidationResult {
        if (userPointsNormalized.size < 2 || referencePoints.size < 2) {
            return StrokeValidationResult(false, 0f, "Draw the full stroke smoothly.")
        }
        val userLen = polylineLength(userPointsNormalized)
        val refLen = polylineLength(referencePoints)
        if (refLen > 12f && userLen < refLen * 0.25f) {
            return StrokeValidationResult(false, 0.2f, "Stroke looks too short — extend it further.")
        }

        val user = resamplePolyline(userPointsNormalized, 16)
        val ref = resamplePolyline(referencePoints, 16)

        val startDist = dist(user.first(), ref.first())
        val endDist = dist(user.last(), ref.last())
        val revStartDist = dist(user.first(), ref.last())
        val revEndDist = dist(user.last(), ref.first())

        val userDirX = user.last().x - user.first().x
        val userDirY = user.last().y - user.first().y
        val refDirX = ref.last().x - ref.first().x
        val refDirY = ref.last().y - ref.first().y
        val magProduct = hypot(userDirX, userDirY) * hypot(refDirX, refDirY)
        val dirCos = if (magProduct > 1e-3f) (userDirX * refDirX + userDirY * refDirY) / magProduct else 1f

        val tol = strictness.distanceTolerance
        if (dirCos < -0.35f && revStartDist < tol * 1.4f && revEndDist < tol * 1.4f) {
            return StrokeValidationResult(
                accepted = false,
                score = 0.25f,
                feedback = "Stroke direction is reversed — start from the other end.",
                isReversed = true,
            )
        }

        val avgDist = user.indices.map { idx -> dist(user[idx], ref[idx]) }.average().toFloat()
        val endOk = startDist <= tol * 1.45f && endDist <= tol * 1.55f
        val pathOk = avgDist <= tol
        val dirOk = dirCos >= strictness.directionMinCos || refLen < 12f

        val score = (1f - (avgDist / (tol * 2.2f))).coerceIn(0f, 1f)
        val accepted = endOk && pathOk && dirOk

        val feedback = when {
            accepted && score >= 0.72f -> "Clean stroke!"
            accepted -> "Good — keep going."
            !dirOk -> "Check the stroke direction and flow."
            startDist > tol * 1.45f -> "Try starting slightly closer to the highlighted beginning."
            endDist > tol * 1.55f -> "Finish closer to the end of the stroke."
            else -> "Position was slightly off — try tracing closer to the guide."
        }
        return StrokeValidationResult(accepted, score, feedback)
    }

    fun resamplePolyline(points: List<StrokePoint>, targetCount: Int): List<StrokePoint> {
        if (points.size <= 1 || targetCount <= 1) return points
        val total = polylineLength(points)
        if (total <= 1e-4f) return List(targetCount) { points.first() }
        val step = total / (targetCount - 1)
        val out = mutableListOf(points.first())
        var distAccum = 0f
        var prev = points.first()
        var idx = 1
        while (idx < points.size && out.size < targetCount) {
            val curr = points[idx]
            val seg = dist(prev, curr)
            if (distAccum + seg >= step) {
                val t = if (seg > 1e-5f) (step - distAccum) / seg else 0f
                val nx = prev.x + t * (curr.x - prev.x)
                val ny = prev.y + t * (curr.y - prev.y)
                val interpolated = StrokePoint(nx, ny)
                out.add(interpolated)
                prev = interpolated
                distAccum = 0f
            } else {
                distAccum += seg
                prev = curr
                idx++
            }
        }
        while (out.size < targetCount) out.add(points.last())
        return out
    }

    private fun appendLine(out: MutableList<StrokePoint>, x0: Float, y0: Float, x1: Float, y1: Float, steps: Int) {
        for (s in 1..steps) {
            val t = s.toFloat() / steps
            out.add(StrokePoint(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t))
        }
    }

    private fun appendCubic(
        out: MutableList<StrokePoint>,
        x0: Float, y0: Float, x1: Float, y1: Float,
        x2: Float, y2: Float, x3: Float, y3: Float,
        steps: Int,
    ) {
        for (s in 1..steps) {
            val t = s.toFloat() / steps
            val u = 1f - t
            val x = u * u * u * x0 + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t * x3
            val y = u * u * u * y0 + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t * y3
            out.add(StrokePoint(x, y))
        }
    }

    private fun appendQuadratic(
        out: MutableList<StrokePoint>,
        x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float,
        steps: Int,
    ) {
        for (s in 1..steps) {
            val t = s.toFloat() / steps
            val u = 1f - t
            val x = u * u * x0 + 2 * u * t * x1 + t * t * x2
            val y = u * u * y0 + 2 * u * t * y1 + t * t * y2
            out.add(StrokePoint(x, y))
        }
    }

    private fun polylineLength(points: List<StrokePoint>): Float {
        var sum = 0f
        for (i in 1 until points.size) sum += dist(points[i - 1], points[i])
        return sum
    }

    private fun dist(a: StrokePoint, b: StrokePoint): Float = hypot(a.x - b.x, a.y - b.y)

    fun partialPath(points: List<StrokePoint>, progress: Float): List<StrokePoint> {
        if (points.size < 2) return points
        val p = progress.coerceIn(0f, 1f)
        val exact = p * (points.size - 1)
        val fullCount = min(points.size, max(2, exact.toInt() + 1))
        return points.take(fullCount)
    }
}

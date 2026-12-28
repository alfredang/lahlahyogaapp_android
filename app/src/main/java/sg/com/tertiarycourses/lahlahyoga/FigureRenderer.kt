package sg.com.tertiarycourses.lahlahyoga

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.IEEErem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Colours for the figure and its stage. */
class FigurePalette(
    val skin: Color, val skinFar: Color, val hair: Color, val top: Color, val legs: Color, val legsFar: Color,
    val gap: Color, val mat: Color, val matEdge: Color, val floor: Color, val accent: Color, val glow: Color,
) {
    companion object {
        val light = FigurePalette(
            Color(0xFFE9B08C), Color(0xFFD0946F), Color(0xFF1C1B19), Color(0xFFE8743B), Color(0xFF3B3733), Color(0xFF6E675F),
            Color.White, Color(0xFFF6D9C9), Color(0xFFE9B79C), Color(0xFFE4E0D6), Color(0xFFB24A18), Color(0xFFFFC53D))
        val dark = FigurePalette(
            Color(0xFFE9B08C), Color(0xFFBC8462), Color(0xFF7A5746), Color(0xFFE8743B), Color(0xFFCFC8BC), Color(0xFF8E877C),
            Color(0xFF2D2B28), Color(0xFF5A3420), Color(0xFF7A4A30), Color(0xFF45423D), Color(0xFFF2935F), Color(0xFFFFD257))
    }
}

private class Ball(val c: Pt, val r: Double)

/** Draws one frame of a demo. Mirrors FigureRenderer.swift in the iOS app; change both together. */
class FigureRenderer(
    private val stage: Stage,
    private val palette: FigurePalette,
    private val mirrored: Boolean = false,
    private val showsMat: Boolean = true,
    private val showsPath: Boolean = false,
    /** Where the pose is felt, and 0…1 for the strength of the glow there. */
    private val zones: List<FeelZone> = emptyList(),
    private val feel: Double = 0.0,
) {
    fun DrawScope.drawFigure(frame: MotionFrame) {
        val b = stage.box
        val width = max(b[2] - b[0], 96.0)
        val height = max(b[3] - b[1], 96.0)
        val floor = if (b[1] == 0.0) 10.0 else 0.0            // room for the mat's edge
        val scale = min(size.width / (width + 16), size.height / (height + 10 + floor)).toFloat()
        val centre = Pt((b[0] + b[2]) / 2, (b[1] - floor + max(b[3], b[1] + 96)) / 2)
        val canvas = size
        // Figure units: the floor at y = 0, y up, fitted to the demo's box.
        withTransform({
            translate(canvas.width / 2, canvas.height / 2)
            scale(if (mirrored) -scale else scale, -scale, Offset.Zero)
            translate(-centre.x.toFloat(), -centre.y.toFloat())
        }) { figure(frame) }
    }

    private fun DrawScope.figure(frame: MotionFrame) {
        val q = frame.pose
        val bones = Skeleton(q)
        if (showsMat) mat(bones, q)
        // The far side of the body is darker in a side view, and evens out as the figure turns to the viewer.
        val farLeg = max(0.0, 1 - abs(q.hipTurn) / 0.6)
        val farArm = max(0.0, 1 - abs(q.chestTurn) / 0.6)
        val legF = { leg(bones.legF, farLeg) }
        val legN = { leg(bones.legN, 0.0) }
        val armF = { arm(bones.armF, farArm) }
        val armN = { arm(bones.armN, 0.0) }
        val body = { torso(bones, q) }
        val face = { head(bones, q) }
        // Overhead arms go beside the ear, so they never hide the face.
        val overhead = bones.armN.end.y > bones.head.y + 12 && bones.head.y > bones.chest.y
        val steps = when (frame.order) {
            MotionKey.DrawOrder.SIDE ->
                if (overhead) listOf(armF, legF, body, legN, armN, face) else listOf(armF, legF, body, face, legN, armN)
            MotionKey.DrawOrder.FRONT ->
                if (overhead && abs(q.chestTurn) < 0.7) listOf(armF, legF, legN, body, armN, face)
                else listOf(legF, legN, body, face, armF, armN)
            MotionKey.DrawOrder.TWIST ->
                if (abs(q.chestTurn) > 0.4) listOf(armN, legF, body, face, legN, armF) else listOf(armF, legF, body, face, legN, armN)
            MotionKey.DrawOrder.OPEN -> listOf(legF, legN, armF, armN, body, face)
        }
        steps.forEach { it() }
        if (feel > 0) glow(bones, q)
        if (showsPath && frame.moving != null && frame.key != null) path(frame.key, frame.moving)
    }

    // Stage

    private fun DrawScope.mat(bones: Skeleton, q: FigurePose) {
        val b = stage.box
        val tilt = q.tilt
        fun mix(a: Double, b: Double, k: Double) = a + (b - a) * k
        var right = b[2] + 2
        if (stage.wall != null && q.wall > 0) {
            drawRect(palette.floor.copy(alpha = q.wall.toFloat().coerceAtMost(1f)), Offset(stage.wall.toFloat(), -8f), Size(7f, (b[3] + 10).toFloat()))
            right = mix(right, stage.wall, q.wall)
        }
        // From the side the mat is a thin slab; seen from above it opens out.
        slab(b[0] - 2, mix(-7.0, 26.0, tilt), right - b[0] + 2, mix(7.0, 84.0, tilt), mix(3.5, 9.0, tilt), (1 + 0.4 * tilt).toFloat())
        if (tilt >= 0.2) return
        // A soft shadow under the whole body grounds the figure; it is fainter the higher the hips are.
        val xs = listOf(bones.pelvis.x, bones.chest.x, bones.legN.end.x, bones.legF.end.x)
        val left = max(xs.min() - 14, b[0])
        val far = min(xs.max() + 14, right)
        drawOval(palette.matEdge.copy(alpha = (mix(0.65, 0.4, min(1.0, bones.pelvis.y / 90)) * (1 - tilt * 5)).toFloat().coerceIn(0f, 1f)),
            Offset(left.toFloat(), -4.6f), Size(max(far - left, 1.0).toFloat(), 4f))
    }

    private fun DrawScope.slab(x: Double, y: Double, w: Double, h: Double, corner: Double, edge: Float) {
        val at = Offset(x.toFloat(), y.toFloat())
        val size = Size(w.toFloat(), h.toFloat())
        val radius = CornerRadius(corner.toFloat())
        drawRoundRect(palette.mat, at, size, radius)
        drawRoundRect(palette.matEdge, at, size, radius, style = Stroke(edge))
    }

    // Body

    private fun DrawScope.leg(l: Skeleton.Limb, far: Double) {
        paint(hull(Ball(l.end, 4.2), Ball(l.tip, 2.9)), palette.skin, palette.skinFar, far)
        val path = hull(Ball(l.root, 8.8), Ball(l.joint, 6.4))
        path.addPath(hull(Ball(l.joint, 6.4), Ball(l.joint + (l.end - l.joint) * 0.32, 6.1), Ball(l.end, 3.9)))
        paint(path, palette.legs, palette.legsFar, far)
    }

    private fun DrawScope.arm(l: Skeleton.Limb, far: Double) {
        val path = hull(Ball(l.root, 4.9), Ball(l.joint, 3.9))
        path.addPath(hull(Ball(l.joint, 3.9), Ball(l.end, 2.7)))
        path.addPath(hull(Ball(l.end, 2.9), Ball(l.tip, 2.2)))
        paint(path, palette.skin, palette.skinFar, far)
    }

    private fun DrawScope.torso(b: Skeleton, q: FigurePose) {
        val hipTurn = abs(q.hipTurn)
        val chestTurn = abs(q.chestTurn)
        // Slices along the curved spine: hips, waist, ribs, shoulders.
        val radii = doubleArrayOf(8.8, 8.0, 7.2, 7.8, 8.4, 8.0 - 3.2 * chestTurn)
        // A curve through the middle of the back needs its control point pushed past it.
        val control = b.mid * 2.0 - (b.pelvis + b.chest) * 0.5
        val slices = List(6) { i ->
            val s = i / 5.0
            val u = 1 - s
            val c = b.pelvis * (u * u) + control * (2 * u * s) + b.chest * (s * s)
            val side = across(q.s1 + (q.s2 - q.s1).IEEErem(360.0) * s) * (WIDTHS[i] * (hipTurn + (chestTurn - hipTurn) * s))
            arrayOf(Ball(c + side, radii[i]), Ball(c - side, radii[i]))
        }
        // Neck first, so the top overlaps it.
        paint(hull(Ball(b.chest, 4.4), Ball(b.head, 4.2)), palette.skin)
        val hips = hull(*slices[0], *slices[1])
        val top = Path()
        for (i in 1 until 5) top.addPath(hull(*slices[i], *slices[i + 1]))
        drawPath(hips, palette.gap, style = Stroke(GAP))
        drawPath(top, palette.gap, style = Stroke(GAP))
        drawPath(top, palette.top)
        drawPath(hips, palette.legs)
    }

    private fun DrawScope.head(b: Skeleton, q: FigurePose) {
        val r = Skeleton.HEAD_RADIUS
        val yaw = q.yaw
        withTransform({
            translate(b.head.x.toFloat(), b.head.y.toFloat())
            rotate(-q.h.toFloat(), Offset.Zero)          // y up, so clockwise is negative
        }) {
            paint(circle(-yaw * r * 0.80, r * (1.18 - 0.42 * abs(yaw)), r * 0.44), palette.hair)
            paint(circle(-yaw * r * 0.10, r * 0.08, r * 1.06), palette.hair)
            // Turning to the side, the nose comes out and the far eye goes out of sight, both gradually.
            val profile = ((abs(yaw) - 0.35) / 0.3).coerceIn(0.0, 1.0)
            clipPath(circle(0.0, 0.0, r)) {
                drawPath(circle(yaw * r * 0.46, -r * 0.30, r * 0.86), palette.skin)
            }
            drawPath(circle(yaw * r * (0.80 + 0.18 * profile), -r * 0.16, r * 0.15), palette.skin.copy(alpha = profile.toFloat()))
            // Closed, calm eyes.
            clipPath(circle(0.0, 0.0, r)) {
                for (side in doubleArrayOf(-1.0, 1.0)) {
                    val seen = (if (side == (if (yaw > 0) -1.0 else 1.0)) 1 - profile else 1.0).toFloat()
                    val x = yaw * r * 0.62 + side * r * 0.36 * (1 - abs(yaw) * 0.55)
                    val eye = Path().apply {
                        moveTo((x - r * 0.17).toFloat(), (-r * 0.12).toFloat())
                        quadraticTo(x.toFloat(), (-r * 0.32).toFloat(), (x + r * 0.17).toFloat(), (-r * 0.12).toFloat())
                    }
                    drawPath(eye, palette.hair.copy(alpha = seen), style = Stroke(1.1f, cap = StrokeCap.Round))
                    drawPath(circle(x + side * r * 0.16 * (1 - profile) - yaw * r * 0.12 * profile, -r * 0.46, r * 0.14),
                        palette.top.copy(alpha = 0.45f * seen))
                }
            }
        }
    }

    // Teaching layers

    /** A pulsing glow where the pose is felt. */
    private fun DrawScope.glow(b: Skeleton, q: FigurePose) {
        for (spot in zones.flatMap { spots(it, b, q) }) {
            val r = (spot.r * (0.92 + 0.12 * feel)).toFloat()
            val c = Offset(spot.c.x.toFloat(), spot.c.y.toFloat())
            val brush = Brush.radialGradient(
                0f to palette.glow.copy(alpha = (0.95 * feel).toFloat()), 0.45f to palette.glow.copy(alpha = (0.70 * feel).toFloat()),
                1f to palette.glow.copy(alpha = 0f), center = c, radius = r)
            drawCircle(brush, r, c)
        }
    }

    private fun spots(zone: FeelZone, b: Skeleton, q: FigurePose): List<Ball> {
        val facing = 1 - abs(q.chestTurn)               // front/back offsets only show in a side view
        fun bone(a: Pt, c: Pt, t: Double, off: Double, r: Double): Ball {
            val v = c - a
            val len = max(v.length, 0.001)
            return Ball(a + v * t + Pt(-v.y / len, v.x / len) * (off * facing), r)
        }
        val legs = listOf(b.legN, b.legF)
        val back = across(q.s2) * (-5 * facing)
        val lowBack = across(q.s1) * (-5 * facing)
        return when (zone) {
            FeelZone.QUADS -> legs.map { bone(it.root, it.joint, 0.55, 3.0, 13.0) }
            FeelZone.HAMSTRINGS -> legs.map { bone(it.root, it.joint, 0.55, -4.0, 13.0) }
            FeelZone.CALVES -> legs.map { bone(it.joint, it.end, 0.35, -3.0, 11.0) }
            FeelZone.INNER_THIGH -> legs.map { bone(it.root, it.joint, 0.4, 0.0, 12.0) }
            FeelZone.GLUTES -> listOf(Ball(b.pelvis + lowBack, 14.0))
            FeelZone.HIPS -> legs.map { Ball(it.root, 12.0) }
            FeelZone.CORE -> listOf(Ball(b.mid - lowBack * 0.7 - (b.mid - b.pelvis) * 0.15, 14.0))
            FeelZone.CHEST -> listOf(Ball(b.chest - back - (b.chest - b.mid) * 0.35, 14.0))
            FeelZone.SHOULDERS -> listOf(Ball(b.armN.root, 11.0), Ball(b.armF.root, 11.0))
            FeelZone.LOWER_BACK -> listOf(Ball(b.pelvis + (b.mid - b.pelvis) * 0.55 + lowBack, 14.0))
            FeelZone.UPPER_BACK -> listOf(Ball(b.mid + (b.chest - b.mid) * 0.6 + back, 15.0))
            FeelZone.SIDE -> listOf(Ball(b.mid - across(q.s1) * (8 * q.chestTurn), 15.0))
            FeelZone.CALM -> listOf(Ball(b.chest - (b.chest - b.mid) * 0.4, 24.0), Ball(b.pelvis, 20.0), Ball(b.head, 16.0))
        }
    }

    /** A dotted arrow along the path of whichever part of the body travels furthest. */
    private fun DrawScope.path(key: MotionKey, progress: Double) {
        val parts = listOf<(Skeleton) -> Pt>(
            { it.armN.end }, { it.legN.end }, { it.armF.end }, { it.legF.end }, { it.pelvis }, { it.head })
        val a = Skeleton(key.figure(0.0))
        val z = Skeleton(key.figure)
        val part = parts.maxBy { (it(z) - it(a)).length }
        if ((part(z) - part(a)).length <= 14) return
        val points = List(17) { part(Skeleton(key.figure(it / 16.0))) }
        val fade = min(1.0, min(progress, 1 - progress) * 5)
        val color = palette.accent.copy(alpha = (0.85 * fade).toFloat())
        val line = Path().apply {
            points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x.toFloat(), p.y.toFloat()) else lineTo(p.x.toFloat(), p.y.toFloat()) }
        }
        drawPath(line, color, style = Stroke(1.9f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 5f))))
        val v = points[16] - points[12]
        val u = v * (1 / max(v.length, 0.001))
        val n = Pt(-u.y, u.x)
        drawPath(polygon(listOf(points[16] + u * 5.0, points[16] + n * 4.4 - u * 3.0, points[16] - n * 4.4 - u * 3.0)), color)
    }

    // Shapes

    /** Every part clears a thin margin around itself, like the petals in the LahLah icons. */
    private fun DrawScope.paint(path: Path, color: Color, farColor: Color = color, far: Double = 0.0) {
        drawPath(path, palette.gap, style = Stroke(GAP, join = StrokeJoin.Round))
        drawPath(path, color)
        if (far > 0) drawPath(path, farColor.copy(alpha = far.toFloat()))
    }

    private fun circle(x: Double, y: Double, r: Double) = Path().apply {
        addOval(Rect((x - r).toFloat(), (y - r).toFloat(), (x + r).toFloat(), (y + r).toFloat()))
    }

    private fun polygon(points: List<Pt>) = Path().apply {
        points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x.toFloat(), p.y.toFloat()) else lineTo(p.x.toFloat(), p.y.toFloat()) }
        close()
    }

    /** The convex outline around a few circles: a limb, or a slice of the body. */
    private fun hull(vararg balls: Ball): Path {
        val pts = ArrayList<Pt>(balls.size * 24)
        for (ball in balls) for (i in 0 until 24) pts += Pt(ball.c.x + COS[i] * ball.r, ball.c.y + SIN[i] * ball.r)
        pts.sortWith { a, b -> if (a.x != b.x) a.x.compareTo(b.x) else a.y.compareTo(b.y) }
        fun half(source: List<Pt>): List<Pt> {
            val out = ArrayList<Pt>()
            for (p in source) {
                while (out.size >= 2) {
                    val a = out[out.size - 2]
                    val b = out[out.size - 1]
                    if ((b.x - a.x) * (p.y - a.y) - (b.y - a.y) * (p.x - a.x) > 0) break
                    out.removeAt(out.size - 1)
                }
                out += p
            }
            out.removeAt(out.size - 1)
            return out
        }
        return polygon(half(pts) + half(pts.asReversed()))
    }

    private companion object {
        const val GAP = 2.2f
        val WIDTHS = doubleArrayOf(8.0, 6.2, 5.6, 7.6, 10.6, 13.2)
        val COS = DoubleArray(24) { cos(it * PI / 12) }
        val SIN = DoubleArray(24) { sin(it * PI / 12) }
    }
}

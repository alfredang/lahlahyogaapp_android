package sg.com.tertiarycourses.lahlahyoga

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min

class YogaTest {
    private fun asset(name: String) = File("src/main/assets/$name").readText()
    private val library = Library(asset("library.json"), asset("motions.json"))
    private val content = Motions(asset("motions.json"))
    private val motions = content.demos
    private val flow = library.flows.first()

    @Test fun everyPoseHasItsOwnDemo() {
        assertEquals(27, library.poses.size)
        assertEquals(library.poses.map { it.id }.toSet(), motions.map { it.id }.toSet())
        library.poses.forEach { assertTrue(it.id, it.motion.keys.size >= 2 && it.motion.feel.isNotEmpty() && it.steps.isNotEmpty()) }
        Stance.entries.forEach { stance -> library.pose(stance.example); assertTrue(library.poses.any { it.stance == stance }) }
        assertEquals(6, library.flows.size)
    }

    /** The flow on screen is the flow in the list: same poses, same sides, and time to hold every one. */
    @Test fun flowsMatchTheirMovement() = library.flows.forEach { f ->
        assertEquals(f.id, f.steps.map { it.pose.id to it.otherSide }, f.motion.steps.map { it.pose to it.other })
        f.steps.forEachIndexed { i, s -> assertTrue("${f.id} step $i has no time to hold", s.seconds > f.motion.steps[i].entryTime + 3) }
        assertTrue("the store says flows take 3 to 6 minutes", f.minutes in 3..6)
    }

    @Test fun limbsKeepTheirLength() {
        fun check(name: String, duration: Double, frame: (Double) -> MotionFrame) {
            var t = 0.0
            while (t < duration) {
                val s = Skeleton(frame(t).pose)
                for (l in listOf(s.legN, s.legF)) assertTrue("$name $t", (l.root - l.joint).length < 42.5 && (l.joint - l.end).length < 42.5)
                for (l in listOf(s.armN, s.armF)) assertTrue("$name $t", (l.root - l.joint).length < 28.5 && (l.joint - l.end).length < 28.5)
                t += 0.05
            }
        }
        motions.forEach { m -> check(m.id, m.loopTime) { m.frame(it) } }
        content.flows.forEach { f -> check(f.id, f.previewTime) { f.preview(it) } }
    }

    /** The largest distance a joint moves. A cut may rename the near and far limbs, so pairs are compared both ways round. */
    private fun step(a: Skeleton, b: Skeleton): Double {
        fun limb(p: Skeleton.Limb, q: Skeleton.Limb) = max((p.joint - q.joint).length, (p.end - q.end).length)
        return listOf((a.head - b.head).length, (a.pelvis - b.pelvis).length,
            min(max(limb(a.legN, b.legN), limb(a.legF, b.legF)), max(limb(a.legN, b.legF), limb(a.legF, b.legN))),
            min(max(limb(a.armN, b.armN), limb(a.armF, b.armF)), max(limb(a.armN, b.armF), limb(a.armF, b.armN)))).max()
    }

    @Test fun nothingJumps() = motions.forEach { m ->
        var last = Skeleton(m.frame(0.0).pose)
        var t = 0.02
        while (t < m.loopTime * 1.2) {
            val now = Skeleton(m.frame(t).pose)
            assertTrue("${m.id} jumps at $t", step(last, now) < 7)
            last = now
            t += 0.02
        }
    }

    /** A session is one unbroken movement from the first pose to the last, across every change of step. */
    @Test fun flowsNeverBreak() = library.flows.forEach { f ->
        var s = Session(f)
        var last = Skeleton(s.frame.pose)
        while (!s.finished) {
            s = s.advance(0.02)
            val now = Skeleton(s.frame.pose)
            assertTrue("${f.id} jumps in step ${s.index} at ${s.elapsed}", step(last, now) < 7)
            last = now
        }
    }

    @Test fun jumpsGlide() {
        val a = flow.motion.steps[0].finalFrame
        val b = flow.motion.steps[7].finalFrame
        val glide = Glide().apply { start(a.pose) }
        assertTrue(glide.apply(b).pose.c.contentEquals(a.pose.c))
        glide.advance(1.0)
        assertTrue(glide.apply(b).pose.c.contentEquals(b.pose.c))
    }

    @Test fun stepTimes() {
        val m = motions.first { it.id == "tree" }
        m.keys.indices.forEach { assertEquals(it, m.frame(max(0.0, m.timeOfKey(it) - 0.001)).index) }
        assertEquals("a held pose stays", m.keys.lastIndex, m.frame(500.0, loops = false).index)
    }

    @Test fun sessionRunsThroughEveryPoseInTime() {
        var s = Session(flow).advance(14.0)
        assertEquals(0, s.index); assertEquals(1, s.remaining)
        s = s.advance(1.5)
        assertEquals(1, s.index); assertEquals(0.5, s.elapsed, 0.001)
        assertTrue(s.advance(flow.totalSeconds.toDouble()).finished)
    }

    @Test fun pauseSkipAndBack() {
        assertEquals(0.0, Session(flow, running = false).advance(10.0).elapsed, 0.0)
        var s = Session(flow).skip().advance(5.0).back()
        assertEquals("first press restarts the pose", 1, s.index); assertEquals(0.0, s.elapsed, 0.0)
        s = s.back().back()
        assertEquals(0, s.index)
        repeat(flow.steps.size - 1) { s = s.skip() }
        assertFalse(s.finished)
        assertTrue(s.skip().finished)
    }

    @Test fun times() { assertEquals("45s", formatTime(45)); assertEquals("1:30", formatTime(90)) }
}

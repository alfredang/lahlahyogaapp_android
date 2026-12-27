package sg.com.tertiarycourses.lahlahyoga

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class YogaTest {
    private fun asset(name: String) = File("src/main/assets/$name").readText()
    private val library = Library(asset("library.json"), asset("motions.json"))
    private val motions = Motion.parse(asset("motions.json"))
    private val flow = library.flows.first()

    @Test fun everyPoseHasItsOwnDemo() {
        assertEquals(24, library.poses.size)
        assertEquals(library.poses.map { it.id }.toSet(), motions.map { it.id }.toSet())
        library.poses.forEach { assertTrue(it.id, it.motion.keys.size >= 2 && it.motion.feel.isNotEmpty() && it.steps.isNotEmpty()) }
        Stance.entries.forEach { stance -> library.pose(stance.example); assertTrue(library.poses.any { it.stance == stance }) }
        assertEquals(6, library.flows.size)
    }

    @Test fun limbsKeepTheirLength() = motions.forEach { m ->
        var t = 0.0
        while (t < m.loopTime) {
            val s = Skeleton(m.frame(t).pose)
            for (l in listOf(s.legN, s.legF)) assertTrue("${m.id} $t", (l.root - l.joint).length < 42.5 && (l.joint - l.end).length < 42.5)
            for (l in listOf(s.armN, s.armF)) assertTrue("${m.id} $t", (l.root - l.joint).length < 28.5 && (l.joint - l.end).length < 28.5)
            t += 0.05
        }
    }

    @Test fun nothingJumps() = motions.forEach { m ->
        var last = Skeleton(m.frame(0.0).pose)
        var t = 0.02
        while (t < m.loopTime * 1.2) {
            val now = Skeleton(m.frame(t).pose)
            listOf(last.head to now.head, last.armN.joint to now.armN.joint, last.legN.joint to now.legN.joint,
                last.armF.joint to now.armF.joint, last.legF.joint to now.legF.joint)
                .forEach { (a, b) -> assertTrue("${m.id} jumps at $t", (a - b).length < 9) }
            last = now
            t += 0.02
        }
    }

    @Test fun stepTimes() {
        val m = motions.first { it.id == "tree" }
        m.keys.indices.forEach { assertEquals(it, m.frame(m.timeOfKey(it) + 0.01).index) }
        assertEquals("a held pose stays", m.keys.lastIndex, m.frame(500.0, loops = false).index)
    }

    @Test fun sessionRunsThroughEveryPoseInTime() {
        var s = Session(flow).advance(19.0)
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

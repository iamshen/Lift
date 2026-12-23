package app.lift

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PracticeTest {
    @Test fun cycle() {
        assertEquals(Phase(1,true,3),phase(0))
        assertEquals(Phase(1,false,5),phase(3))
        assertEquals(Phase(2,true,3),phase(8))
        assertEquals(Phase(6,false,1),phase(47))
        assertNull(phase(48))
    }
    @Test fun stageFeedback() {
        val cues = (0L..48000L step 32).mapNotNull { ms ->
            stageCue(if (ms == 0L) null else ms - 32, ms)
        }
        assertEquals(List(6) { listOf(true, false) }.flatten(), cues)
        assertNull(stageCue(0, 0))
        assertNull(stageCue(2999, 2999))
        assertEquals(false, stageCue(2999, 3000))
        assertNull(stageCue(3000, 3001))
        assertEquals(true, stageCue(7999, 8000))
        assertNull(stageCue(47999, 48000))
    }

    @Test fun expressionMovesContinuouslyAtEachCue() {
        for (round in 0 until reps) {
            val start = round * 8000L
            assertEquals(0f, expressionProgress(start), .001f)
            assertEquals(.5f, expressionProgress(start + 200), .001f)
            assertEquals(1f, expressionProgress(start + 400), .001f)
            assertEquals(1f, expressionProgress(start + 3000), .001f)
            assertEquals(.5f, expressionProgress(start + 3200), .001f)
            assertEquals(0f, expressionProgress(start + 3400), .001f)
            for (ms in start + 1..start + 8000) {
                val delta = expressionProgress(ms) - expressionProgress(ms - 1)
                assertTrue(kotlin.math.abs(delta) < .004f)
                assertTrue(if (ms <= start + 3000) delta >= 0 else delta <= 0)
            }
        }
    }

    @Test fun peachMotion() {
        for (i in 0 until reps) {
            val base = i * 8000L
            assertEquals(0f,liftProgress(base),.001f)
            assertEquals(.5f,liftProgress(base+1500),.001f)
            assertEquals(1f,liftProgress(base+3000),.001f)
            assertEquals(.5f,liftProgress(base+5500),.001f)
            assertEquals(0f,liftProgress(base+8000),.001f)
        }
    }
    @Test fun grid() {
        assertEquals(LocalDate.parse("2025-10-06"),firstDay(LocalDate.parse("2026-01-01")))
    }
    @Test fun awards() {
        limits.forEachIndexed { i, n ->
            assertEquals(i,unlocked(n-1))
            assertEquals(i+1,unlocked(n))
        }
    }
}

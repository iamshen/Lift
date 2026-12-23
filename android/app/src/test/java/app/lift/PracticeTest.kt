package app.lift

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PracticeTest {
    @Test fun customRhythm() {
        val rhythm = Rhythm(2, 4)
        assertEquals(36, rhythm.duration)
        assertEquals(Phase(1, true, 1), rhythm.phase(1))
        assertEquals(Phase(1, false, 4), rhythm.phase(2))
        assertEquals(false, rhythm.stageCue(1999, 2000))
        assertEquals(true, rhythm.stageCue(5999, 6000))
        assertEquals(1f, rhythm.liftProgress(2000), .001f)
        assertEquals(0f, rhythm.expressionProgress(2400), .001f)
        assertEquals(Phase(6, false, 1), rhythm.phase(35))
        assertNull(rhythm.phase(36))
        assertNull(rhythm.stageCue(35999, 36000))
    }

    @Test fun historicalSeconds() {
        assertEquals(48L, recordedSeconds(null, 6))
        assertEquals(84L, recordedSeconds(48L + Rhythm(2, 4).duration, 12))
    }

    @Test fun rhythmLimits() {
        for (seconds in listOf(1, 10)) {
            val rhythm = Rhythm(seconds, seconds)
            assertEquals(seconds * 12, rhythm.duration)
            assertEquals(Phase(6, false, 1), rhythm.phase(rhythm.duration - 1))
            assertNull(rhythm.phase(rhythm.duration))
        }
    }

    @Test fun cycle() = with(Rhythm()) {
        assertEquals(Phase(1,true,3),phase(0))
        assertEquals(Phase(1,false,5),phase(3))
        assertEquals(Phase(2,true,3),phase(8))
        assertEquals(Phase(6,false,1),phase(47))
        assertNull(phase(48))
    }
    @Test fun stageFeedback() = with(Rhythm()) {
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

    @Test fun expressionMovesContinuouslyAtEachCue() = with(Rhythm()) {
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

    @Test fun peachMotion() = with(Rhythm()) {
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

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

package app.lift

import java.time.LocalDate

const val duration = (hold + rest) * reps
data class Phase(val round: Int, val lifting: Boolean, val left: Int)
fun phase(second: Int): Phase? {
    if (second !in 0 until duration) return null
    val cycle = hold + rest
    val step = second % cycle
    return Phase(second / cycle + 1, step < hold, (if (step < hold) hold else cycle) - step)
}

fun firstDay(today: LocalDate) = today.minusWeeks(12).minusDays(today.dayOfWeek.value - 1L)
fun unlocked(total: Int) = limits.count { total >= it }


fun liftProgress(ms: Long): Float {
    val step = ms % ((hold + rest) * 1000) / 1000.0
    val position = if (step < hold) step / hold else 1 - (step - hold) / rest
    return ((1 - kotlin.math.cos(Math.PI * position)) / 2).toFloat()
}

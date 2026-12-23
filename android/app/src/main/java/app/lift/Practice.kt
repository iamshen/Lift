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

// null 表示没有新的阶段。首次开始时 previousMs 为空，继续时沿用暂停时刻。
fun stageCue(previousMs: Long?, ms: Long): Boolean? {
    val current = phase((ms / 1000).toInt()) ?: return null
    val previous = previousMs?.let { phase((it / 1000).toInt()) }
    return current.lifting.takeIf { previous?.round != current.round || previous.lifting != it }
}

fun firstDay(today: LocalDate) = today.minusWeeks(12).minusDays(today.dayOfWeek.value - 1L)
fun unlocked(total: Int) = limits.count { total >= it }


// 每次提示后，从上一阶段的表情平滑过渡到新表情。0 为笑脸，1 为眯眼。
fun expressionProgress(ms: Long): Float {
    val step = ms % ((hold + rest) * 1000L)
    val lifting = step < hold * 1000L
    val into = if (lifting) step else step - hold * 1000L
    val t = (into / 400f).coerceAtMost(1f)
    val eased = t * t * (3 - 2 * t)
    return if (lifting) eased else 1 - eased
}

fun liftProgress(ms: Long): Float {
    val step = ms % ((hold + rest) * 1000) / 1000.0
    val position = if (step < hold) step / hold else 1 - (step - hold) / rest
    return ((1 - kotlin.math.cos(Math.PI * position)) / 2).toFloat()
}

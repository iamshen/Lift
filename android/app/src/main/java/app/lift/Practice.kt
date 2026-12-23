package app.lift

import java.time.LocalDate

data class Phase(val round: Int, val lifting: Boolean, val left: Int)
fun firstDay(today: LocalDate) = today.minusWeeks(12).minusDays(today.dayOfWeek.value - 1L)
fun unlocked(total: Int) = limits.count { total >= it }


// 旧版本只存次数，每次固定 3 + 5 秒。
fun recordedSeconds(saved: Long?, count: Int) = saved ?: count * 8L

data class Rhythm(val lift: Int = hold, val relax: Int = rest) {
    init { require(lift in 1..10 && relax in 1..10) }
    val duration = (lift + relax) * reps

    fun phase(second: Int): Phase? {
        if (second !in 0 until duration) return null
        val cycle = lift + relax
        val step = second % cycle
        return Phase(second / cycle + 1, step < lift, (if (step < lift) lift else cycle) - step)
    }

    // null 表示没有新的阶段。首次开始时 previousMs 为空，继续时沿用暂停时刻。
    fun stageCue(previousMs: Long?, ms: Long): Boolean? {
        val current = phase((ms / 1000).toInt()) ?: return null
        val previous = previousMs?.let { phase((it / 1000).toInt()) }
        return current.lifting.takeIf { previous?.round != current.round || previous.lifting != it }
    }

    // 每次提示后，从上一阶段的表情平滑过渡到新表情。0 为笑脸，1 为眯眼。
    fun expressionProgress(ms: Long): Float {
        val step = ms % ((lift + relax) * 1000L)
        val lifting = step < lift * 1000L
        val into = if (lifting) step else step - lift * 1000L
        val t = (into / 400f).coerceAtMost(1f)
        val eased = t * t * (3 - 2 * t)
        return if (lifting) eased else 1 - eased
    }

    fun liftProgress(ms: Long): Float {
        val step = ms % ((lift + relax) * 1000) / 1000.0
        val position = if (step < lift) step / lift else 1 - (step - lift) / relax
        return ((1 - kotlin.math.cos(Math.PI * position)) / 2).toFloat()
    }
}

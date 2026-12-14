package app.cijing.dict

enum class Grade { AGAIN, HARD, GOOD, EASY }

data class CardState(
    val ease: Double = 2.5,
    val intervalDays: Int = 0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val dueAt: Long = 0L,
)

object Srs {
    const val AGAIN_MS = 10L * 60L * 1000L
    private const val DAY_MS = 86_400_000L

    fun review(state: CardState, grade: Grade, now: Long): CardState {
        var ease = state.ease
        var interval = state.intervalDays
        var reps = state.reps
        var lapses = state.lapses
        when (grade) {
            Grade.AGAIN -> {
                lapses += 1
                reps = 0
                interval = 0
                ease = (ease - 0.2).coerceAtLeast(1.3)
            }
            Grade.HARD -> {
                ease = (ease - 0.15).coerceAtLeast(1.3)
                interval = if (reps == 0) 1 else (interval * 1.2).toInt().coerceAtLeast(1)
                reps += 1
            }
            Grade.GOOD -> {
                interval = when (reps) {
                    0 -> 1
                    1 -> 3
                    else -> (interval * ease).toInt().coerceAtLeast(interval + 1)
                }
                reps += 1
            }
            Grade.EASY -> {
                ease = (ease + 0.15).coerceAtMost(3.0)
                interval = when (reps) {
                    0 -> 3
                    1 -> 7
                    else -> (interval * ease * 1.3).toInt().coerceAtLeast(interval + 1)
                }
                reps += 1
            }
        }
        val due = if (grade == Grade.AGAIN) now + AGAIN_MS else now + interval * DAY_MS
        return CardState(ease, interval, reps, lapses, due)
    }
}

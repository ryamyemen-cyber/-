package com.example.domain

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure Kotlin implementation of FSRS-6 (Free Spaced Repetition Scheduler v6, 21 parameters, MIT concepts)
 * running 100% offline. Models Stability (S in days), Difficulty (D in [1, 10]), and Retrievability (R).
 */
object Fsrs6Engine {
    // Official FSRS-6 default 21 parameters
    private val w = doubleArrayOf(
        0.212, 1.2931, 2.3065, 8.2956,
        6.4133, 0.8334, 3.0194, 0.001,
        1.8722, 0.1666, 0.796, 1.4835,
        0.0614, 0.2629, 1.6483, 0.6014,
        1.8729, 0.5425, 0.0912, 0.0658,
        0.1542
    )

    private const val DESIRED_RETENTION = 0.90
    private const val MS_PER_DAY = 86_400_000.0

    enum class Rating(val value: Int, val labelEn: String, val labelAr: String) {
        AGAIN(1, "Again", "أعد"),
        HARD(2, "Hard", "صعب"),
        GOOD(3, "Good", "جيد"),
        EASY(4, "Easy", "سهل")
    }

    data class CardState(
        val stability: Double = 0.0,
        val difficulty: Double = 5.0,
        val reps: Int = 0,
        val lapses: Int = 0,
        val state: Int = 0, // 0=New, 1=Learning, 2=Review, 3=Relearning
        val lastReviewEpochMs: Long = 0L,
        val dueEpochMs: Long = 0L
    )

    data class ScheduleResult(
        val nextState: CardState,
        val scheduledDays: Double,
        val retrievabilityNow: Double
    )

    fun currentRetrievability(card: CardState, nowMs: Long = System.currentTimeMillis()): Double {
        if (card.stability <= 0.0 || card.lastReviewEpochMs <= 0L) return 0.0
        val elapsedDays = max(0.0, (nowMs - card.lastReviewEpochMs) / MS_PER_DAY)
        val decay = -w[20]
        val factor = 0.9.pow(1.0 / decay) - 1.0
        return (1.0 + factor * elapsedDays / card.stability).pow(decay).coerceIn(0.0, 1.0)
    }

    fun nextIntervalDays(stability: Double, targetExamDateEpochMs: Long? = null, nowMs: Long = System.currentTimeMillis()): Double {
        val decay = -w[20]
        val factor = 0.9.pow(1.0 / decay) - 1.0
        val rawDays = (stability / factor) * (DESIRED_RETENTION.pow(1.0 / decay) - 1.0)
        val clamped = rawDays.coerceIn(0.25, 365.0)
        if (targetExamDateEpochMs != null && targetExamDateEpochMs > nowMs) {
            val daysUntilExam = max(1.0, (targetExamDateEpochMs - nowMs) / MS_PER_DAY)
            // Gently cap long intervals before user's target exam date so review occurs prior to exam
            return min(clamped, max(1.0, daysUntilExam * 0.65))
        }
        return clamped
    }

    fun schedule(
        card: CardState,
        rating: Rating,
        nowMs: Long = System.currentTimeMillis(),
        targetExamDateEpochMs: Long? = null
    ): ScheduleResult {
        val g = rating.value
        val retrievability = if (card.reps == 0) 0.9 else currentRetrievability(card, nowMs)

        val newDifficulty: Double
        val newStability: Double
        val newLapses: Int
        val newState: Int

        if (card.reps == 0 || card.stability <= 0.0) {
            // Initial learning step
            newStability = w[g - 1].coerceAtLeast(0.1)
            val d0 = w[4] - exp(w[5] * (g - 1)) + 1.0
            newDifficulty = d0.coerceIn(1.0, 10.0)
            newLapses = if (rating == Rating.AGAIN) card.lapses + 1 else card.lapses
            newState = if (rating == Rating.AGAIN) 1 else 2
        } else {
            // Update difficulty with mean reversion toward D0(4)
            val d0Easy = (w[4] - exp(w[5] * 3.0) + 1.0).coerceIn(1.0, 10.0)
            val deltaD = -w[6] * (g - 3.0)
            val nextD = card.difficulty + deltaD * ((10.0 - card.difficulty) / 9.0)
            newDifficulty = (w[7] * d0Easy + (1.0 - w[7]) * nextD).coerceIn(1.0, 10.0)

            if (rating == Rating.AGAIN) {
                // Stability after forgetting (lapse)
                val sForget = w[11] *
                    newDifficulty.pow(-w[12]) *
                    ((card.stability + 1.0).pow(w[13]) - 1.0) *
                    exp(w[14] * (1.0 - retrievability))
                newStability = min(card.stability, sForget).coerceAtLeast(0.1)
                newLapses = card.lapses + 1
                newState = 3
            } else {
                // Stability after successful recall
                val hardPenalty = if (rating == Rating.HARD) w[15] else 1.0
                val easyBonus = if (rating == Rating.EASY) w[16] else 1.0
                val factor = exp(w[8]) *
                    (11.0 - newDifficulty) *
                    card.stability.pow(-w[9]) *
                    (exp(w[10] * (1.0 - retrievability)) - 1.0) *
                    hardPenalty * easyBonus
                newStability = (card.stability * (1.0 + factor)).coerceAtLeast(0.2)
                newLapses = card.lapses
                newState = 2
            }
        }

        val intervalDays = when (rating) {
            Rating.AGAIN -> 0.01 // ~15 minutes relearning
            Rating.HARD -> max(0.5, nextIntervalDays(newStability, targetExamDateEpochMs, nowMs) * 0.75)
            Rating.GOOD -> max(1.0, nextIntervalDays(newStability, targetExamDateEpochMs, nowMs))
            Rating.EASY -> max(2.0, nextIntervalDays(newStability, targetExamDateEpochMs, nowMs) * 1.3)
        }

        val dueMs = nowMs + (intervalDays * MS_PER_DAY).toLong()
        val updated = CardState(
            stability = (newStability * 100.0).roundToInt() / 100.0,
            difficulty = (newDifficulty * 100.0).roundToInt() / 100.0,
            reps = card.reps + 1,
            lapses = newLapses,
            state = newState,
            lastReviewEpochMs = nowMs,
            dueEpochMs = dueMs
        )
        return ScheduleResult(
            nextState = updated,
            scheduledDays = intervalDays,
            retrievabilityNow = retrievability
        )
    }

    fun formatInterval(days: Double, isArabic: Boolean): String {
        return when {
            days < 0.05 -> if (isArabic) "15 دقيقة" else "15 min"
            days < 1.0 -> {
                val hrs = max(1, (days * 24).roundToInt())
                if (isArabic) "$hrs ساعة" else "${hrs}h"
            }
            days < 30.0 -> {
                val d = days.roundToInt()
                if (isArabic) "$d يوم" else "${d}d"
            }
            else -> {
                val m = (days / 30.0)
                if (isArabic) String.format("%.1f شهر", m) else String.format("%.1f mo", m)
            }
        }
    }
}

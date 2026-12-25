package com.example

import com.example.domain.Fsrs6Engine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.exp

class Fsrs6EngineTest {

    private val baseNowMs = 1_750_000_000_000L
    private val msPerDay = 86_400_000L

    @Test
    fun `initial learning ratings map to official FSRS-6 initial stability and difficulty`() {
        val newCard = Fsrs6Engine.CardState()

        val again = Fsrs6Engine.schedule(newCard, Fsrs6Engine.Rating.AGAIN, baseNowMs)
        val hard = Fsrs6Engine.schedule(newCard, Fsrs6Engine.Rating.HARD, baseNowMs)
        val good = Fsrs6Engine.schedule(newCard, Fsrs6Engine.Rating.GOOD, baseNowMs)
        val easy = Fsrs6Engine.schedule(newCard, Fsrs6Engine.Rating.EASY, baseNowMs)

        // Official FSRS-6 w[0..3] rounded to 2 decimals: 0.21, 1.29, 2.31, 8.30
        assertEquals(0.21, again.nextState.stability, 0.01)
        assertEquals(1.29, hard.nextState.stability, 0.01)
        assertEquals(2.31, good.nextState.stability, 0.01)
        assertEquals(8.30, easy.nextState.stability, 0.01)

        // Independent D0(g) = 6.4133 - exp(0.8334 * (g - 1)) + 1.0 clamped to [1, 10]
        val expectedD0Again = (6.4133 - exp(0.0) + 1.0).coerceIn(1.0, 10.0)
        val expectedD0Good = (6.4133 - exp(0.8334 * 2.0) + 1.0).coerceIn(1.0, 10.0)
        val expectedD0Easy = (6.4133 - exp(0.8334 * 3.0) + 1.0).coerceIn(1.0, 10.0)

        assertEquals(expectedD0Again, again.nextState.difficulty, 0.02)
        assertEquals(expectedD0Good, good.nextState.difficulty, 0.02)
        assertEquals(expectedD0Easy, easy.nextState.difficulty, 0.02)

        // State transitions & lapse counter
        assertEquals(1, again.nextState.state) // Learning
        assertEquals(1, again.nextState.lapses)
        assertEquals(2, good.nextState.state) // Review
        assertEquals(0, good.nextState.lapses)
        assertEquals(1, good.nextState.reps)
    }

    @Test
    fun `forgetting curve equals 1 at t=0, equals 0_90 at t=stability, and decreases monotonically`() {
        val reviewedCard = Fsrs6Engine.CardState(
            stability = 10.0,
            difficulty = 5.0,
            reps = 2,
            state = 2,
            lastReviewEpochMs = baseNowMs
        )

        val r0 = Fsrs6Engine.currentRetrievability(reviewedCard, baseNowMs)
        val rHalf = Fsrs6Engine.currentRetrievability(reviewedCard, baseNowMs + 5L * msPerDay)
        val rAtS = Fsrs6Engine.currentRetrievability(reviewedCard, baseNowMs + 10L * msPerDay)
        val rLate = Fsrs6Engine.currentRetrievability(reviewedCard, baseNowMs + 30L * msPerDay)

        assertEquals(1.0, r0, 1e-6)
        assertEquals(0.90, rAtS, 1e-4) // Core FSRS-6 invariant: R(S, S) = 0.90
        assertTrue("Retrievability must decrease over time", r0 > rHalf && rHalf > rAtS && rAtS > rLate)
        assertTrue("Retrievability stays bounded in [0,1]", rLate in 0.0..1.0)
    }

    @Test
    fun `retrievability edge cases return 0 for unreviewed or invalid stability cards`() {
        assertEquals(0.0, Fsrs6Engine.currentRetrievability(Fsrs6Engine.CardState(), baseNowMs), 1e-9)
        assertEquals(
            0.0,
            Fsrs6Engine.currentRetrievability(
                Fsrs6Engine.CardState(stability = -2.0, lastReviewEpochMs = baseNowMs),
                baseNowMs + msPerDay
            ),
            1e-9
        )
        // Clock skew (nowMs < lastReviewEpochMs) clamps elapsedDays to 0 -> R = 1.0
        val card = Fsrs6Engine.CardState(stability = 5.0, lastReviewEpochMs = baseNowMs)
        assertEquals(1.0, Fsrs6Engine.currentRetrievability(card, baseNowMs - msPerDay), 1e-6)
    }

    @Test
    fun `review recall grows stability and lapse reduces stability into relearning state`() {
        val initial = Fsrs6Engine.schedule(Fsrs6Engine.CardState(), Fsrs6Engine.Rating.GOOD, baseNowMs).nextState
        val reviewTime = baseNowMs + 3L * msPerDay

        val hardRes = Fsrs6Engine.schedule(initial, Fsrs6Engine.Rating.HARD, reviewTime)
        val goodRes = Fsrs6Engine.schedule(initial, Fsrs6Engine.Rating.GOOD, reviewTime)
        val easyRes = Fsrs6Engine.schedule(initial, Fsrs6Engine.Rating.EASY, reviewTime)
        val lapseRes = Fsrs6Engine.schedule(initial, Fsrs6Engine.Rating.AGAIN, reviewTime)

        assertTrue("GOOD recall grows stability", goodRes.nextState.stability > initial.stability)
        assertTrue("EASY grows stability more than GOOD", easyRes.nextState.stability > goodRes.nextState.stability)
        assertTrue("HARD grows less than GOOD", hardRes.nextState.stability < goodRes.nextState.stability)

        // Difficulty ordering: HARD increases difficulty, EASY decreases difficulty
        assertTrue(hardRes.nextState.difficulty > goodRes.nextState.difficulty)
        assertTrue(easyRes.nextState.difficulty <= goodRes.nextState.difficulty)
        assertTrue(hardRes.nextState.difficulty in 1.0..10.0)
        assertTrue(easyRes.nextState.difficulty in 1.0..10.0)

        // Lapse behavior
        assertEquals(3, lapseRes.nextState.state) // Relearning
        assertEquals(initial.lapses + 1, lapseRes.nextState.lapses)
        assertTrue("Lapse must reduce stability", lapseRes.nextState.stability <= initial.stability)
        assertEquals(0.01, lapseRes.scheduledDays, 1e-6)
        assertTrue("Lapse due timestamp is ~14.4 min after review", lapseRes.nextState.dueEpochMs > reviewTime)
    }

    @Test
    fun `target exam date gently caps long intervals before exam day`() {
        val examIn10Days = baseNowMs + 10L * msPerDay
        val uncapped = Fsrs6Engine.nextIntervalDays(stability = 60.0, targetExamDateEpochMs = null, nowMs = baseNowMs)
        val capped = Fsrs6Engine.nextIntervalDays(stability = 60.0, targetExamDateEpochMs = examIn10Days, nowMs = baseNowMs)

        assertEquals(60.0, uncapped, 0.05)
        assertEquals(6.5, capped, 0.05) // 10 * 0.65 = 6.5 days
        assertTrue("Capped interval must occur before exam", capped < 10.0)

        // Past exam date should not cap
        val pastExam = baseNowMs - 5L * msPerDay
        assertEquals(uncapped, Fsrs6Engine.nextIntervalDays(60.0, pastExam, baseNowMs), 1e-6)
    }

    @Test
    fun `formatInterval outputs clear bilingual labels`() {
        assertEquals("15 min", Fsrs6Engine.formatInterval(0.01, isArabic = false))
        assertEquals("15 دقيقة", Fsrs6Engine.formatInterval(0.01, isArabic = true))
        assertEquals("12h", Fsrs6Engine.formatInterval(0.5, isArabic = false))
        assertEquals("5d", Fsrs6Engine.formatInterval(5.0, isArabic = false))
        assertEquals("5 يوم", Fsrs6Engine.formatInterval(5.0, isArabic = true))
        assertTrue(Fsrs6Engine.formatInterval(60.0, isArabic = false).contains("2.0"))
    }
}

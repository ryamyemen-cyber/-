package com.example

import com.example.domain.CalcProblem
import com.example.domain.CalcTopic
import com.example.domain.CalculationsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Independent clinical reference verification for all 10 pharmaceutical calculation topics,
 * ±1% tolerance boundaries (NAPLEX/GPhC standard), and zero/negative/division-by-zero guards.
 */
class CalculationsEngineTest {

    @Test
    fun `1 pediatric weight-based dosing matches independent calculation`() {
        // 20 kg * 45 mg/kg/day = 900 mg/day; q12h -> 450 mg/dose; 250 mg/5 mL -> 9.0 mL
        assertEquals(9.0, CalculationsEngine.calcPediatricDoseMl(20.0, 45.0, 12, 250.0), 0.01)
        // 16 kg * 30 mg/kg/day = 480 mg/day; q8h -> 160 mg/dose; 200 mg/5 mL -> 4.0 mL
        assertEquals(4.0, CalculationsEngine.calcPediatricDoseMl(16.0, 30.0, 8, 200.0), 0.01)
    }

    @Test
    fun `2 Mosteller BSA and BSA-based dose match independent calculation`() {
        // sqrt(180 * 80 / 3600) = sqrt(4) = 2.0 m^2
        assertEquals(2.0, CalculationsEngine.calcBsaMosteller(180.0, 80.0), 1e-6)
        assertEquals(150.0, CalculationsEngine.calcBsaDoseMg(180.0, 80.0, 75.0), 0.05)
    }

    @Test
    fun `3 Cockcroft-Gault CrCl handles normal, obese AdjBW, and underweight ABW accurately`() {
        // Normal male: 60y, 70 in (IBW=73 kg), ABW=75 kg (<= 1.2*73), SCr=1.0 -> (80*73)/72 = 81.1 mL/min
        assertEquals(81.1, CalculationsEngine.calcCockcroftGaultCrCl(60, false, 70.0, 75.0, 1.0), 0.1)

        // Obese female: 68y, 64 in (IBW=54.7 kg), ABW=80 kg (> 65.64 -> AdjBW=64.82), SCr=1.2 -> (72*64.82)/(72*1.2)*0.85 = 45.9
        assertEquals(45.9, CalculationsEngine.calcCockcroftGaultCrCl(68, true, 64.0, 80.0, 1.2), 0.1)

        // Underweight male: 50y, 70 in (IBW=73 kg), ABW=60 kg (< IBW -> use ABW 60), SCr=1.0 -> (90*60)/72 = 75.0
        assertEquals(75.0, CalculationsEngine.calcCockcroftGaultCrCl(50, false, 70.0, 60.0, 1.0), 0.1)
    }

    @Test
    fun `4 IV flow drip rate matches independent gtt per min formula`() {
        // (1000 mL * 15 gtt/mL) / (8 hr * 60 min/hr) = 15000 / 480 = 31.25 -> 31.3 gtt/min
        assertEquals(31.3, CalculationsEngine.calcIvDripRateGttPerMin(1000.0, 8.0, 15.0), 0.05)
        // Microdrip 60 gtt/mL: gtt/min == mL/hr -> 500 mL over 10 hr = 50.0 gtt/min
        assertEquals(50.0, CalculationsEngine.calcIvDripRateGttPerMin(500.0, 10.0, 60.0), 0.05)
    }

    @Test
    fun `5 alligation alternate matches independent proportion`() {
        // 300 g of 20% from 50% and 10%: partsHigh=10, partsLow=30 -> (10/40)*300 = 75.0 g
        assertEquals(75.0, CalculationsEngine.calcAlligationHighGrams(50.0, 10.0, 20.0, 300.0), 0.05)
    }

    @Test
    fun `6 dilution C1V1 equals C2V2 matches independent calculation`() {
        // V1 = (4% * 500 mL) / 20% = 100.0 mL
        assertEquals(100.0, CalculationsEngine.calcDilutionVolumeV1(20.0, 4.0, 500.0), 0.05)
    }

    @Test
    fun `7 PK elimination half-life matches 0_693 Vd over Cl`() {
        // (0.693 * 40 L) / 4 L/hr = 6.93 hr
        assertEquals(6.93, CalculationsEngine.calcHalfLifeHours(40.0, 4.0), 0.01)
    }

    @Test
    fun `8 PK loading dose incorporates salt factor S and bioavailability F`() {
        // (15 mg/L * 40 L) / (0.8 * 1.0) = 600 / 0.8 = 750.0 mg
        assertEquals(750.0, CalculationsEngine.calcLoadingDoseMg(15.0, 40.0, 0.8, 1.0), 0.1)
    }

    @Test
    fun `9 isotonicity sodium chloride equivalent E-value calculation`() {
        // 60 mL of 2% drug -> 1.2 g drug; E=0.20 -> 0.24 g NaCl eq; 0.9% of 60 mL = 0.54 g -> add 0.30 g NaCl
        assertEquals(0.30, CalculationsEngine.calcIsotonicityNaClGrams(60.0, 2.0, 0.20), 0.01)
        // Hypertonic drug alone clamps NaCl addition to 0.0 (never negative)
        assertEquals(0.0, CalculationsEngine.calcIsotonicityNaClGrams(30.0, 10.0, 0.50), 0.01)
    }

    @Test
    fun `10 TPN caloric calculation uses 3_4 kcal per g dextrose, 4 protein, 2 per mL 20pct lipid`() {
        // 200*3.4 (680) + 80*4 (320) + 250*2 (500) = 1500.0 kcal
        assertEquals(1500.0, CalculationsEngine.calcTpnTotalKcal(200.0, 80.0, 250.0), 0.1)
    }

    @Test
    fun `11 Beer-Lambert UV-Vis concentration A equals ebc matches independent calculation`() {
        // A = 0.65, e = 130, b = 1.0 cm -> c = 0.65 / 130 = 0.005 g/100mL
        assertEquals(0.005, CalculationsEngine.calcBeerLambertConc(0.65, 130.0, 1.0), 0.001)
    }

    @Test
    fun `12 Henderson-Hasselbalch weak acid percent unionized matches 50pct at pH equals pKa`() {
        assertEquals(50.0, CalculationsEngine.calcHendersonAcidPercentUnionized(pH = 4.5, pKa = 4.5), 0.1)
        // Weak acid at pH = pKa - 1 -> 10/(10+1) = 90.9% unionized
        assertEquals(90.9, CalculationsEngine.calcHendersonAcidPercentUnionized(pH = 3.5, pKa = 4.5), 0.1)
    }

    @Test
    fun `13 HLB surfactant blend percentage matches independent proportion`() {
        // Target 12.0 from Tween 80 (15.0) & Span 80 (4.3): (12 - 4.3)/(15 - 4.3)*100 = 7.7/10.7*100 = 72.0%
        assertEquals(72.0, CalculationsEngine.calcHlbHighSurfactantPercent(12.0, 4.3, 15.0), 0.1)
    }

    @Test
    fun `14 First-order shelf life t90 matches 0_105 divided by k`() {
        // k = 0.005 / month -> t90 = 0.105 / 0.005 = 21.0 months
        assertEquals(21.0, CalculationsEngine.calcShelfLifeT90Months(0.005), 0.1)
    }

    @Test
    fun `numeric tolerance enforces plus or minus 1 percent and rejects NaN Infinity and negative`() {
        val prob = CalcProblem(
            topic = CalcTopic.DILUTION,
            promptEn = "test",
            promptAr = "اختبار",
            exactAnswer = 100.0,
            unit = "mL",
            mcqOptions = listOf(100.0, 50.0, 150.0, 200.0),
            walkthroughEn = listOf("step"),
            walkthroughAr = listOf("خطوة")
        )
        assertTrue(prob.isCorrectNumeric(100.0))
        assertTrue(prob.isCorrectNumeric(100.99))
        assertTrue(prob.isCorrectNumeric(99.01))
        assertFalse(prob.isCorrectNumeric(101.5))
        assertFalse(prob.isCorrectNumeric(98.5))
        assertFalse(prob.isCorrectNumeric(Double.NaN))
        assertFalse(prob.isCorrectNumeric(Double.POSITIVE_INFINITY))
        assertFalse(prob.isCorrectNumeric(Double.NEGATIVE_INFINITY))
        assertFalse(prob.isCorrectNumeric(-100.0))
    }

    @Test
    fun `edge cases throw IllegalArgumentException on zero divisors and invalid clinical ranges`() {
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcCockcroftGaultCrCl(60, false, 70.0, 75.0, 0.0) // div by zero SCr
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcCockcroftGaultCrCl(145, false, 70.0, 75.0, 1.0) // age >= 140
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcPediatricDoseMl(-5.0, 40.0, 8, 250.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcPediatricDoseMl(15.0, 40.0, 7, 250.0) // non-divisor of 24
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcHalfLifeHours(40.0, 0.0) // div by zero Cl
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcDilutionVolumeV1(10.0, 20.0, 100.0) // c2 > c1
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcAlligationHighGrams(20.0, 10.0, 25.0, 100.0) // target > high
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcIvDripRateGttPerMin(500.0, 0.0, 20.0) // div by zero hours
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcLoadingDoseMg(10.0, 40.0, 0.0, 1.0) // S = 0
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcTpnTotalKcal(-10.0, 50.0, 100.0) // negative grams
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcBeerLambertConc(0.5, 0.0, 1.0) // zero absorptivity
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcHlbHighSurfactantPercent(18.0, 4.3, 15.0) // target outside [low, high]
        }
        assertThrows(IllegalArgumentException::class.java) {
            CalculationsEngine.calcShelfLifeT90Months(0.0) // zero k
        }
    }

    @Test
    fun `all 14 generated calculation problems contain exact answer and 4 unique positive options`() {
        val seeded = Random(20261211)
        assertEquals(14, CalcTopic.entries.size)
        for (topic in CalcTopic.entries) {
            repeat(5) {
                val problem = CalculationsEngine.generate(topic, seeded)
                assertTrue("Prompt EN missing for $topic", problem.promptEn.isNotBlank())
                assertTrue("Prompt AR missing for $topic", problem.promptAr.isNotBlank())
                assertTrue("Walkthrough EN missing for $topic", problem.walkthroughEn.isNotEmpty())
                assertTrue("Walkthrough AR missing for $topic", problem.walkthroughAr.isNotEmpty())
                assertEquals("Must have 4 unique MCQ options for $topic", 4, problem.mcqOptions.toSet().size)
                assertTrue(
                    "Exact answer ${problem.exactAnswer} must match one MCQ option for $topic",
                    problem.mcqOptions.any { problem.isCorrectNumeric(it) }
                )
            }
        }
    }
}

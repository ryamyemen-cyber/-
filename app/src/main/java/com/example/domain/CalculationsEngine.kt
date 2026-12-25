package com.example.domain

import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.random.Random

enum class CalcTopic(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val formulaTag: String
) {
    PEDIATRIC_DOSING("pediatric", "Pediatric Weight-Based Dosing", "الجرعات للأطفال بالوزن (mg/kg/day)", "mg/kg/day → mL"),
    BSA_MOSTELLER("bsa", "Body Surface Area (Mosteller)", "مساحة سطح الجسم (BSA — Mosteller)", "√(H×W/3600)"),
    RENAL_CRCL("crcl", "Renal Function (Cockcroft-Gault)", "تقدير وظائف الكلى (Cockcroft-Gault)", "CrCl + IBW/AdjBW"),
    IV_FLOW_RATE("iv_rate", "IV Infusion Flow & Drip Rate", "معدل التسريب الوريدي (mL/hr & gtt/min)", "(V×DF)/min"),
    ALLIGATION("alligation", "Alligation Medial & Alternate", "حسابات المزج (Alligation)", "|H−T| : |T−L|"),
    DILUTION("dilution", "Dilution & Concentration", "التخفيفات والتراكيز (% w/v, 1:x)", "C1·V1 = C2·V2"),
    PK_HALF_LIFE("pk_half_life", "PK I: Half-Life & Steady State", "الحرائك I: عمر النصف وحالة الثبات", "t½ = 0.693·Vd/Cl"),
    PK_LOADING_MAINT("pk_ld_md", "PK II: Loading & Maintenance Dose", "الحرائك II: جرعة التحميل والمواظبة", "LD = Css·Vd/(S·F)"),
    MEQ_MOSM_ISO("meq_iso", "mEq, mOsm & Isotonicity (E-Value)", "المكافئ المللي وتساوي التوتر (E-Value)", "mEq & NaCl Eq"),
    TPN_CALORIES("tpn", "TPN Caloric Calculations", "حسابات التغذية الوريدية (TPN)", "3.4 / 4 / 10 kcal")
}

data class CalcProblem(
    val topic: CalcTopic,
    val promptEn: String,
    val promptAr: String,
    val exactAnswer: Double,
    val unit: String,
    val mcqOptions: List<Double>, // 4 shuffled unique options including exactAnswer
    val walkthroughEn: List<String>,
    val walkthroughAr: List<String>
) {
    fun isCorrectNumeric(userInput: Double): Boolean {
        if (userInput.isNaN() || userInput.isInfinite()) return false
        if (exactAnswer == 0.0) return abs(userInput) < 0.01
        if (exactAnswer > 0.0 && userInput < 0.0) return false
        val relError = abs(userInput - exactAnswer) / abs(exactAnswer)
        return relError <= 0.01 // ±1% rounding tolerance (GPhC Part 1 & NAPLEX standard)
    }
}

/**
 * 100% Offline Deterministic Pharmaceutical Calculations Lab (ZERO AI calls, ZERO hallucination risk).
 */
object CalculationsEngine {

    private fun round2(v: Double): Double = Math.round(v * 100.0) / 100.0
    private fun round1(v: Double): Double = Math.round(v * 10.0) / 10.0

    // --- Pure Deterministic Clinical Formula Functions (Guarded against zero/negative/division-by-zero) ---

    fun calcPediatricDoseMl(
        weightKg: Double,
        mgPerKgDay: Double,
        intervalHours: Int,
        strengthMgPer5mL: Double
    ): Double {
        require(weightKg > 0.0) { "weightKg must be > 0" }
        require(mgPerKgDay > 0.0) { "mgPerKgDay must be > 0" }
        require(intervalHours in 1..24 && 24 % intervalHours == 0) { "intervalHours must divide 24 evenly" }
        require(strengthMgPer5mL > 0.0) { "strengthMgPer5mL must be > 0" }
        val dosesPerDay = 24.0 / intervalHours
        val singleDoseMg = (weightKg * mgPerKgDay) / dosesPerDay
        return round2((singleDoseMg / strengthMgPer5mL) * 5.0)
    }

    fun calcBsaMosteller(heightCm: Double, weightKg: Double): Double {
        require(heightCm > 0.0 && weightKg > 0.0) { "heightCm and weightKg must be > 0" }
        return sqrt((heightCm * weightKg) / 3600.0)
    }

    fun calcBsaDoseMg(heightCm: Double, weightKg: Double, dosePerM2: Double): Double {
        require(dosePerM2 > 0.0) { "dosePerM2 must be > 0" }
        return round1(calcBsaMosteller(heightCm, weightKg) * dosePerM2)
    }

    fun calcCockcroftGaultCrCl(
        ageYears: Int,
        isFemale: Boolean,
        heightInches: Double,
        actualWeightKg: Double,
        serumCreatinineMgDl: Double
    ): Double {
        require(ageYears in 1..139) { "ageYears must be in 1..139" }
        require(heightInches > 0.0 && actualWeightKg > 0.0) { "heightInches and actualWeightKg must be > 0" }
        require(serumCreatinineMgDl > 0.0) { "serumCreatinineMgDl must be > 0 (division by zero prevented)" }
        val ibw = (if (isFemale) 45.5 else 50.0) + 2.3 * (heightInches - 60.0)
        val safeIbw = ibw.coerceAtLeast(10.0)
        val dosingWeight = when {
            actualWeightKg > safeIbw * 1.2 -> safeIbw + 0.4 * (actualWeightKg - safeIbw)
            actualWeightKg < safeIbw -> actualWeightKg
            else -> safeIbw
        }
        val sexFactor = if (isFemale) 0.85 else 1.0
        return round1(((140.0 - ageYears) * dosingWeight) / (72.0 * serumCreatinineMgDl) * sexFactor)
    }

    fun calcIvDripRateGttPerMin(volumeMl: Double, hours: Double, dropFactorGttPerMl: Double): Double {
        require(volumeMl > 0.0 && hours > 0.0 && dropFactorGttPerMl > 0.0) { "IV parameters must be > 0" }
        return round1((volumeMl * dropFactorGttPerMl) / (hours * 60.0))
    }

    fun calcAlligationHighGrams(highPct: Double, lowPct: Double, targetPct: Double, totalGrams: Double): Double {
        require(highPct > lowPct) { "highPct must be greater than lowPct" }
        require(targetPct > lowPct && targetPct < highPct) { "targetPct must lie strictly between lowPct and highPct" }
        require(totalGrams > 0.0) { "totalGrams must be > 0" }
        val partsHigh = targetPct - lowPct
        val partsLow = highPct - targetPct
        return round1((partsHigh / (partsHigh + partsLow)) * totalGrams)
    }

    fun calcDilutionVolumeV1(c1: Double, c2: Double, v2: Double): Double {
        require(c1 > 0.0 && c2 > 0.0 && v2 > 0.0) { "c1, c2, v2 must be > 0" }
        require(c2 <= c1) { "target concentration c2 cannot exceed stock concentration c1" }
        return round1((c2 * v2) / c1)
    }

    fun calcHalfLifeHours(vdLiters: Double, clLitersPerHr: Double): Double {
        require(vdLiters > 0.0 && clLitersPerHr > 0.0) { "Vd and Cl must be > 0" }
        return round2((0.693 * vdLiters) / clLitersPerHr)
    }

    fun calcLoadingDoseMg(cssMgPerL: Double, vdLiters: Double, saltFactorS: Double, bioavailabilityF: Double): Double {
        require(cssMgPerL > 0.0 && vdLiters > 0.0) { "Css and Vd must be > 0" }
        require(saltFactorS > 0.0 && saltFactorS <= 1.0) { "saltFactorS must be in (0, 1]" }
        require(bioavailabilityF > 0.0 && bioavailabilityF <= 1.0) { "bioavailabilityF must be in (0, 1]" }
        return round1((cssMgPerL * vdLiters) / (saltFactorS * bioavailabilityF))
    }

    fun calcIsotonicityNaClGrams(volumeMl: Double, drugPercentWv: Double, eValue: Double): Double {
        require(volumeMl > 0.0 && drugPercentWv >= 0.0 && eValue >= 0.0) { "Isotonicity inputs must be non-negative and volumeMl > 0" }
        val drugGrams = (drugPercentWv / 100.0) * volumeMl
        val naclNeededTotal = 0.009 * volumeMl
        val naclEquivalentDrug = drugGrams * eValue
        return round2((naclNeededTotal - naclEquivalentDrug).coerceAtLeast(0.0))
    }

    fun calcTpnTotalKcal(dextroseGrams: Double, proteinGrams: Double, lipid20PercentMl: Double): Double {
        require(dextroseGrams >= 0.0 && proteinGrams >= 0.0 && lipid20PercentMl >= 0.0) { "TPN quantities must be >= 0" }
        return round1(dextroseGrams * 3.4 + proteinGrams * 4.0 + lipid20PercentMl * 2.0)
    }

    private fun buildUniqueMcqOptions(exact: Double, traps: List<Double>): List<Double> {
        val roundedExact = round2(exact)
        val set = linkedSetOf(roundedExact)
        for (t in traps) {
            val candidate = round2(t)
            if (candidate > 0.0 && abs(candidate - roundedExact) / roundedExact.coerceAtLeast(0.01) > 0.03) {
                set.add(candidate)
            }
            if (set.size == 4) break
        }
        var multiplier = 1.25
        while (set.size < 4) {
            val fallback = round2(roundedExact * multiplier).coerceAtLeast(0.1)
            if (abs(fallback - roundedExact) > 0.05) set.add(fallback)
            multiplier += 0.25
        }
        return set.toList().shuffled()
    }

    fun generate(topic: CalcTopic, random: Random = Random.Default): CalcProblem {
        return when (topic) {
            CalcTopic.PEDIATRIC_DOSING -> genPediatric(random)
            CalcTopic.BSA_MOSTELLER -> genBsa(random)
            CalcTopic.RENAL_CRCL -> genCrCl(random)
            CalcTopic.IV_FLOW_RATE -> genIvRate(random)
            CalcTopic.ALLIGATION -> genAlligation(random)
            CalcTopic.DILUTION -> genDilution(random)
            CalcTopic.PK_HALF_LIFE -> genHalfLife(random)
            CalcTopic.PK_LOADING_MAINT -> genLoadingMaintenance(random)
            CalcTopic.MEQ_MOSM_ISO -> genIsotonicityMeq(random)
            CalcTopic.TPN_CALORIES -> genTpnCalories(random)
        }
    }

    private fun genPediatric(r: Random): CalcProblem {
        val weightKg = listOf(10, 12, 14, 16, 18, 20, 22, 24).random(r)
        val mgPerKgDay = listOf(30, 40, 45, 50, 60, 80, 90).random(r)
        val intervalH = listOf(8, 12).random(r)
        val dosesPerDay = 24 / intervalH
        val strengthMgPer5mL = listOf(125, 200, 250, 400).random(r)

        val dailyMg = weightKg * mgPerKgDay.toDouble()
        val singleDoseMg = dailyMg / dosesPerDay
        val answerMl = calcPediatricDoseMl(weightKg.toDouble(), mgPerKgDay.toDouble(), intervalH, strengthMgPer5mL.toDouble())

        val traps = listOf(
            answerMl * dosesPerDay, // forgot to divide by doses/day
            answerMl / 2.0,
            round2((singleDoseMg / strengthMgPer5mL)), // forgot × 5 mL
            answerMl * 1.5
        )
        return CalcProblem(
            topic = CalcTopic.PEDIATRIC_DOSING,
            promptEn = "A $weightKg kg child is prescribed an oral antibiotic suspension at $mgPerKgDay mg/kg/day divided every $intervalH hours. The stocked suspension is $strengthMgPer5mL mg/5 mL. Calculate the volume (mL) per single dose.",
            promptAr = "طفل وزنه $weightKg كجم وُصف له معلق مضاد حيوي بجرعة $mgPerKgDay mg/kg/day مقسمة كل $intervalH ساعات. التركيز المتوفر $strengthMgPer5mL mg/5 mL. احسب الحجم بالمل (mL) للجرعة الواحدة.",
            exactAnswer = answerMl,
            unit = "mL",
            mcqOptions = buildUniqueMcqOptions(answerMl, traps),
            walkthroughEn = listOf(
                "1. Total Daily Dose = $weightKg kg × $mgPerKgDay mg/kg/day = ${round1(dailyMg)} mg/day",
                "2. Doses per day (q${intervalH}h) = 24 ÷ $intervalH = $dosesPerDay doses/day",
                "3. Single Dose (mg) = ${round1(dailyMg)} mg ÷ $dosesPerDay = ${round2(singleDoseMg)} mg/dose",
                "4. Volume (mL) = (${round2(singleDoseMg)} mg × 5 mL) ÷ $strengthMgPer5mL mg = $answerMl mL"
            ),
            walkthroughAr = listOf(
                "1. الجرعة اليومية الكلية = $weightKg كجم × $mgPerKgDay ملغ/كجم = ${round1(dailyMg)} ملغ/يوم",
                "2. عدد الجرعات يومياً (كل $intervalH ساعات) = 24 ÷ $intervalH = $dosesPerDay جرعات",
                "3. الجرعة الواحدة بالملغ = ${round1(dailyMg)} ÷ $dosesPerDay = ${round2(singleDoseMg)} ملغ",
                "4. الحجم بالمل = (${round2(singleDoseMg)} × 5 مل) ÷ $strengthMgPer5mL ملغ = $answerMl مل"
            )
        )
    }

    private fun genBsa(r: Random): CalcProblem {
        val heightCm = listOf(155, 160, 165, 170, 175, 180, 185).random(r)
        val weightKg = listOf(55, 60, 68, 72, 78, 84, 90).random(r)
        val dosePerM2 = listOf(50, 75, 100, 120, 150).random(r)
        val bsa = sqrt((heightCm * weightKg) / 3600.0)
        val doseMg = round1(bsa * dosePerM2)

        val traps = listOf(
            round1(((heightCm * weightKg) / 3600.0) * dosePerM2), // forgot square root
            round1(bsa * dosePerM2 * 0.8),
            round1(bsa * dosePerM2 * 1.25),
            round1((weightKg / 70.0) * dosePerM2)
        )
        return CalcProblem(
            topic = CalcTopic.BSA_MOSTELLER,
            promptEn = "Educational BSA dosing: A patient is $heightCm cm tall and weighs $weightKg kg. A protocol requires $dosePerM2 mg/m² using the Mosteller BSA formula. Calculate the educational total dose in mg.",
            promptAr = "حساب جرعة تعليمي بمساحة سطح الجسم: طول المريض $heightCm سم ووزنه $weightKg كجم. الجرعة المرجعية $dosePerM2 mg/m² وفق معادلة Mosteller. احسب الجرعة بالملغ (mg).",
            exactAnswer = doseMg,
            unit = "mg",
            mcqOptions = buildUniqueMcqOptions(doseMg, traps),
            walkthroughEn = listOf(
                "1. Mosteller Formula: BSA (m²) = √[(Height cm × Weight kg) ÷ 3600]",
                "2. BSA = √[($heightCm × $weightKg) ÷ 3600] = √(${round2((heightCm * weightKg) / 3600.0)}) = ${round2(bsa)} m²",
                "3. Educational Dose = ${round2(bsa)} m² × $dosePerM2 mg/m² = $doseMg mg"
            ),
            walkthroughAr = listOf(
                "1. معادلة Mosteller: مساحة سطح الجسم BSA = الجذر التربيعي لـ [(الطول سم × الوزن كجم) ÷ 3600]",
                "2. BSA = √[($heightCm × $weightKg) ÷ 3600] = ${round2(bsa)} متر²",
                "3. الجرعة التعليمية = ${round2(bsa)} × $dosePerM2 = $doseMg ملغ"
            )
        )
    }

    private fun genCrCl(r: Random): CalcProblem {
        val isFemale = r.nextBoolean()
        val age = listOf(45, 52, 60, 68, 74, 78).random(r)
        val heightInches = listOf(62, 65, 68, 70, 72).random(r)
        val ibw = (if (isFemale) 45.5 else 50.0) + 2.3 * (heightInches - 60)
        val obeseCase = r.nextBoolean()
        val actualWeight = if (obeseCase) round1(ibw * 1.38) else round1(ibw * 1.05)
        val scr = listOf(0.9, 1.1, 1.3, 1.5, 1.8, 2.0).random(r)

        val dosingWeight = if (actualWeight > ibw * 1.2) {
            ibw + 0.4 * (actualWeight - ibw) // AdjBW for ABW > 120% IBW
        } else if (actualWeight < ibw) {
            actualWeight
        } else {
            ibw
        }
        val sexFactor = if (isFemale) 0.85 else 1.0
        val crcl = round1(((140 - age) * dosingWeight) / (72.0 * scr) * sexFactor)
        val wrongUsingAbw = round1(((140 - age) * actualWeight) / (72.0 * scr) * sexFactor)
        val wrongNoSex = round1(((140 - age) * dosingWeight) / (72.0 * scr) * (if (isFemale) 1.0 else 0.85))
        val traps = listOf(wrongUsingAbw, wrongNoSex, round1(crcl * 1.22), round1(crcl * 0.78))

        val sexEn = if (isFemale) "female" else "male"
        val sexAr = if (isFemale) "أنثى" else "ذكر"
        val wtLogicEn = if (actualWeight > ibw * 1.2) "ABW > 120% IBW → Use AdjBW = IBW + 0.4(ABW - IBW) = ${round1(dosingWeight)} kg" else "Use IBW = ${round1(dosingWeight)} kg"
        val wtLogicAr = if (actualWeight > ibw * 1.2) "الوزن الفعلي > 120% من المثالي ← نستخدم الوزن المعدل AdjBW = ${round1(dosingWeight)} كجم" else "نستخدم الوزن المثالي IBW = ${round1(dosingWeight)} كجم"

        return CalcProblem(
            topic = CalcTopic.RENAL_CRCL,
            promptEn = "Estimate Cockcroft-Gault CrCl (mL/min) for a $age-year-old $sexEn, height $heightInches inches, actual weight $actualWeight kg, serum creatinine $scr mg/dL. (Use IBW, or AdjBW if ABW > 120% IBW).",
            promptAr = "قدّر تصفية الكرياتينين Cockcroft-Gault (mL/min) لمريض ($sexAr) عمره $age عاماً، الطول $heightInches بوصة، الوزن الفعلي $actualWeight كجم، الكرياتينين $scr mg/dL (استخدم IBW أو AdjBW إذا تجاوز الوزن الفعلي 120% من المثالي).",
            exactAnswer = crcl,
            unit = "mL/min",
            mcqOptions = buildUniqueMcqOptions(crcl, traps),
            walkthroughEn = listOf(
                "1. IBW = ${if (isFemale) "45.5" else "50"} + 2.3 × ($heightInches - 60) = ${round1(ibw)} kg",
                "2. Weight selection: $wtLogicEn",
                "3. CrCl = [(140 - $age) × ${round1(dosingWeight)}] ÷ (72 × $scr)${if (isFemale) " × 0.85" else ""} = $crcl mL/min"
            ),
            walkthroughAr = listOf(
                "1. الوزن المثالي IBW = ${if (isFemale) "45.5" else "50"} + 2.3 × ($heightInches - 60) = ${round1(ibw)} كجم",
                "2. اختيار الوزن الحسابي: $wtLogicAr",
                "3. CrCl = [(140 - $age) × ${round1(dosingWeight)}] ÷ (72 × $scr)${if (isFemale) " × 0.85" else ""} = $crcl مل/دقيقة"
            )
        )
    }

    private fun genIvRate(r: Random): CalcProblem {
        val volMl = listOf(250, 500, 1000, 1500).random(r)
        val hours = listOf(4, 6, 8, 10, 12).random(r)
        val dropFactor = listOf(15, 20, 60).random(r)
        val mlPerHr = round1(volMl.toDouble() / hours)
        val gttPerMin = round1((volMl * dropFactor) / (hours * 60.0))

        val traps = listOf(
            mlPerHr, // answered in mL/hr instead of gtt/min
            round1((volMl * 10.0) / (hours * 60.0)),
            round1(gttPerMin * 2.0),
            round1(gttPerMin / 2.0)
        )
        return CalcProblem(
            topic = CalcTopic.IV_FLOW_RATE,
            promptEn = "Infuse $volMl mL of 0.9% NaCl over $hours hours using an IV tubing calibrated at $dropFactor gtt/mL. Calculate the infusion drip rate in drops/minute (gtt/min).",
            promptAr = "المطلوب تسريب $volMl مل من محلول ملحي 0.9% خلال $hours ساعات عبر جهاز تسريب معامله $dropFactor نقطة/مل. احسب معدل التقطير بـ (نقطة/دقيقة).",
            exactAnswer = gttPerMin,
            unit = "gtt/min",
            mcqOptions = buildUniqueMcqOptions(gttPerMin, traps),
            walkthroughEn = listOf(
                "1. Flow rate in mL/hr = $volMl mL ÷ $hours hr = $mlPerHr mL/hr",
                "2. Total minutes = $hours hr × 60 min/hr = ${hours * 60} min",
                "3. Drip rate = ($volMl mL × $dropFactor gtt/mL) ÷ ${hours * 60} min = $gttPerMin gtt/min"
            ),
            walkthroughAr = listOf(
                "1. معدل التدفق بالمل/ساعة = $volMl ÷ $hours = $mlPerHr مل/ساعة",
                "2. الزمن الكلي بالدقائق = $hours × 60 = ${hours * 60} دقيقة",
                "3. معدل التقطير = ($volMl × $dropFactor) ÷ ${hours * 60} = $gttPerMin نقطة/دقيقة"
            )
        )
    }

    private fun genAlligation(r: Random): CalcProblem {
        val high = listOf(20, 25, 30, 50, 70).random(r)
        val low = listOf(5, 10).random(r)
        val target = (low + 5 until high step 5).toList().random(r)
        val totalG = listOf(120, 180, 240, 300, 450).random(r)

        val partsHigh = target - low
        val partsLow = high - target
        val totalParts = partsHigh + partsLow
        val highWeight = round1((partsHigh.toDouble() / totalParts) * totalG)
        val lowWeight = round1((partsLow.toDouble() / totalParts) * totalG)

        val traps = listOf(lowWeight, round1(totalG / 2.0), round1(highWeight * 0.75), round1(highWeight * 1.3))
        return CalcProblem(
            topic = CalcTopic.ALLIGATION,
            promptEn = "Prepare $totalG g of a $target% w/w ointment by combining a $high% w/w stock ointment and a $low% w/w ointment. How many grams of the HIGHER strength ($high%) ointment are needed?",
            promptAr = "حضّر $totalG غرام من مرهم بتركيز $target% بمزج مرهم $high% مع مرهم $low%. كم غراماً نحتاج من المرهم الأعلى تركيزاً ($high%)؟",
            exactAnswer = highWeight,
            unit = "g",
            mcqOptions = buildUniqueMcqOptions(highWeight, traps),
            walkthroughEn = listOf(
                "1. Parts of $high% = |$target - $low| = $partsHigh parts",
                "2. Parts of $low% = |$high - $target| = $partsLow parts (Total = $totalParts parts)",
                "3. Grams of $high% = ($partsHigh ÷ $totalParts) × $totalG g = $highWeight g (and $lowWeight g of $low%)"
            ),
            walkthroughAr = listOf(
                "1. أجزاء التركيز الأعلى ($high%) = |$target - $low| = $partsHigh أجزاء",
                "2. أجزاء التركيز الأقل ($low%) = |$high - $target| = $partsLow أجزاء (المجموع = $totalParts)",
                "3. وزن مرهم $high% = ($partsHigh ÷ $totalParts) × $totalG = $highWeight غرام"
            )
        )
    }

    private fun genDilution(r: Random): CalcProblem {
        val c1 = listOf(10.0, 20.0, 25.0, 50.0).random(r)
        val c2 = listOf(1.0, 2.0, 4.0, 5.0).random(r)
        val v2 = listOf(100, 200, 250, 500).random(r)
        val v1 = round1((c2 * v2) / c1)

        val traps = listOf(round1(v2 - v1), round1(v1 * 2.0), round1(v1 / 2.0), round1((c1 * v2) / (c2 * 10.0)))
        return CalcProblem(
            topic = CalcTopic.DILUTION,
            promptEn = "How many milliliters (mL) of a ${c1.toInt()}% w/v stock solution are required to prepare $v2 mL of a ${c2.toInt()}% w/v diluted solution using C1·V1 = C2·V2?",
            promptAr = "كم مليلتر (mL) من محلول مخزّن تركيزه ${c1.toInt()}% w/v نحتاج لتحضير $v2 مل بتركيز ${c2.toInt()}% w/v باستخدام C1·V1 = C2·V2؟",
            exactAnswer = v1,
            unit = "mL",
            mcqOptions = buildUniqueMcqOptions(v1, traps),
            walkthroughEn = listOf(
                "1. Equation: C1 × V1 = C2 × V2",
                "2. ${c1.toInt()}% × V1 = ${c2.toInt()}% × $v2 mL",
                "3. V1 = (${c2.toInt()} × $v2) ÷ ${c1.toInt()} = $v1 mL (QS with diluent to $v2 mL)"
            ),
            walkthroughAr = listOf(
                "1. المعادلة: C1 × V1 = C2 × V2",
                "2. ${c1.toInt()}% × V1 = ${c2.toInt()}% × $v2 مل",
                "3. V1 = (${c2.toInt()} × $v2) ÷ ${c1.toInt()} = $v1 مل (ثم نكمل الحجم بالمذيب إلى $v2 مل)"
            )
        )
    }

    private fun genHalfLife(r: Random): CalcProblem {
        val vd = listOf(20, 30, 40, 50, 60, 80).random(r)
        val cl = listOf(2.0, 4.0, 5.0, 6.0, 8.0, 10.0).random(r)
        val tHalf = round2((0.693 * vd) / cl)
        val steadyState = round1(tHalf * 5.0)

        val traps = listOf(round2(vd / cl), round2(tHalf * 2.0), round2(tHalf / 2.0), steadyState)
        return CalcProblem(
            topic = CalcTopic.PK_HALF_LIFE,
            promptEn = "A first-order drug has an apparent volume of distribution Vd = $vd L and total clearance Cl = $cl L/hr. Calculate its elimination half-life (t1/2) in hours.",
            promptAr = "دواء يتبع الرتبة الأولى بحجم توزيع Vd = $vd لتر وتصفية كلية Cl = $cl لتر/ساعة. احسب عمر النصف (t1/2) بالساعات.",
            exactAnswer = tHalf,
            unit = "hr",
            mcqOptions = buildUniqueMcqOptions(tHalf, traps),
            walkthroughEn = listOf(
                "1. Formula: t1/2 = (0.693 × Vd) ÷ Cl",
                "2. t1/2 = (0.693 × $vd L) ÷ $cl L/hr = $tHalf hours",
                "3. Clinical note: ~97% Steady State (5 × t1/2) ≈ $steadyState hours"
            ),
            walkthroughAr = listOf(
                "1. المعادلة: t1/2 = (0.693 × Vd) ÷ Cl",
                "2. t1/2 = (0.693 × $vd) ÷ $cl = $tHalf ساعة",
                "3. ملاحظة سريرية: الوصول لـ ~97% من حالة الثبات (5 أعمار نصف) ≈ $steadyState ساعة"
            )
        )
    }

    private fun genLoadingMaintenance(r: Random): CalcProblem {
        val css = listOf(10, 12, 15, 20).random(r) // mg/L
        val vd = listOf(30, 35, 40, 50).random(r) // L
        val saltS = listOf(0.8, 0.9, 1.0).random(r)
        val bioF = listOf(0.8, 1.0).random(r)
        val ld = round1((css * vd) / (saltS * bioF))

        val traps = listOf(
            round1((css * vd).toDouble()), // ignored S & F
            round1((css * vd) * saltS * bioF), // multiplied instead of dividing
            round1(ld * 0.5),
            round1(ld * 1.4)
        )
        return CalcProblem(
            topic = CalcTopic.PK_LOADING_MAINT,
            promptEn = "Calculate the Loading Dose (mg) needed to achieve a target plasma concentration Css = $css mg/L for a drug with Vd = $vd L, salt factor S = $saltS, and bioavailability F = $bioF.",
            promptAr = "احسب جرعة التحميل (Loading Dose بالملغ) لبلوغ تركيز بلازمي مستهدف Css = $css mg/L لدواء حجم توزيعه Vd = $vd لتر، معامل الملح S = $saltS والتوافر الحيوي F = $bioF.",
            exactAnswer = ld,
            unit = "mg",
            mcqOptions = buildUniqueMcqOptions(ld, traps),
            walkthroughEn = listOf(
                "1. Formula: LD = (Css × Vd) ÷ (S × F)",
                "2. Numerator = $css mg/L × $vd L = ${css * vd} mg",
                "3. Denominator = $saltS × $bioF = ${round2(saltS * bioF)}",
                "4. LD = ${css * vd} ÷ ${round2(saltS * bioF)} = $ld mg"
            ),
            walkthroughAr = listOf(
                "1. المعادلة: LD = (Css × Vd) ÷ (S × F)",
                "2. البسط = $css × $vd = ${css * vd} ملغ",
                "3. المقام = $saltS × $bioF = ${round2(saltS * bioF)}",
                "4. جرعة التحميل LD = ${css * vd} ÷ ${round2(saltS * bioF)} = $ld ملغ"
            )
        )
    }

    private fun genIsotonicityMeq(r: Random): CalcProblem {
        val volMl = listOf(30, 60, 100).random(r)
        val drugPct = listOf(1.0, 2.0).random(r)
        val eValue = listOf(0.16, 0.20, 0.23, 0.28).random(r)
        val drugGrams = (drugPct / 100.0) * volMl
        val naclNeededTotal = 0.009 * volMl
        val naclEquivalentDrug = drugGrams * eValue
        val naclToAdd = round2((naclNeededTotal - naclEquivalentDrug).coerceAtLeast(0.05))

        val traps = listOf(
            round2(naclNeededTotal), // forgot to subtract drug E-value
            round2(naclEquivalentDrug), // stopped at NaCl equivalent
            round2(naclNeededTotal + naclEquivalentDrug),
            round2(naclToAdd * 2.0)
        )
        return CalcProblem(
            topic = CalcTopic.MEQ_MOSM_ISO,
            promptEn = "Make $volMl mL of a ${drugPct.toInt()}% w/v ophthalmic solution isotonic using NaCl. The active drug has a sodium chloride equivalent E-value = $eValue. How many grams (g) of NaCl must be added?",
            promptAr = "المطلوب جعل $volMl مل من قطرة عينية بتركيز ${drugPct.toInt()}% متساوية التوتر باستخدام NaCl، علماً أن معامل التكافؤ للدواء E-value = $eValue. كم غراماً من NaCl نضيف؟",
            exactAnswer = naclToAdd,
            unit = "g NaCl",
            mcqOptions = buildUniqueMcqOptions(naclToAdd, traps),
            walkthroughEn = listOf(
                "1. Drug weight = (${drugPct.toInt()} g / 100 mL) × $volMl mL = ${round2(drugGrams)} g",
                "2. NaCl equivalent of drug = ${round2(drugGrams)} g × $eValue = ${round2(naclEquivalentDrug)} g",
                "3. Total NaCl for isotonicity (0.9%) = 0.009 × $volMl mL = ${round2(naclNeededTotal)} g",
                "4. NaCl to add = ${round2(naclNeededTotal)} - ${round2(naclEquivalentDrug)} = $naclToAdd g"
            ),
            walkthroughAr = listOf(
                "1. وزن الدواء = (${drugPct.toInt()} ÷ 100) × $volMl = ${round2(drugGrams)} غرام",
                "2. مكافئ الدواء من NaCl = ${round2(drugGrams)} × $eValue = ${round2(naclEquivalentDrug)} غرام",
                "3. مجموع NaCl اللازم للتعادل (0.9%) = 0.009 × $volMl = ${round2(naclNeededTotal)} غرام",
                "4. كمية NaCl المضافة = ${round2(naclNeededTotal)} - ${round2(naclEquivalentDrug)} = $naclToAdd غرام"
            )
        )
    }

    private fun genTpnCalories(r: Random): CalcProblem {
        val dexG = listOf(150, 200, 250, 300).random(r)
        val proteinG = listOf(60, 75, 85, 100).random(r)
        val lipid20Ml = listOf(200, 250, 300, 350).random(r) // 2 kcal/mL for 20% emulsion

        val dexKcal = dexG * 3.4
        val protKcal = proteinG * 4.0
        val lipidKcal = lipid20Ml * 2.0
        val totalKcal = round1(dexKcal + protKcal + lipidKcal)

        val traps = listOf(
            round1(dexG * 4.0 + protKcal + lipidKcal), // used 4 kcal/g instead of 3.4 for hydrated dextrose
            round1(dexKcal + protKcal + lipid20Ml * 1.1), // used 10% emulsion factor instead of 20%
            round1(dexKcal + lipidKcal), // omitted protein calories
            round1(totalKcal + 200.0)
        )
        return CalcProblem(
            topic = CalcTopic.TPN_CALORIES,
            promptEn = "A TPN admixture supplies $dexG g of IV dextrose (3.4 kcal/g), $proteinG g of amino acids (4 kcal/g), and $lipid20Ml mL of 20% IV fat emulsion (2 kcal/mL). Calculate the TOTAL daily kilocalories (kcal).",
            promptAr = "كيس تغذية وريدية (TPN) يحتوي على $dexG غرام دكستروز وريدي (3.4 kcal/g)، و$proteinG غرام أحماض أمينية (4 kcal/g)، و$lipid20Ml مل مستحلب دهون 20% (2 kcal/mL). احسب إجمالي السعرات الحرارية (kcal).",
            exactAnswer = totalKcal,
            unit = "kcal",
            mcqOptions = buildUniqueMcqOptions(totalKcal, traps),
            walkthroughEn = listOf(
                "1. Dextrose = $dexG g × 3.4 kcal/g = ${round1(dexKcal)} kcal",
                "2. Protein = $proteinG g × 4.0 kcal/g = ${round1(protKcal)} kcal",
                "3. 20% Lipid Emulsion = $lipid20Ml mL × 2.0 kcal/mL = ${round1(lipidKcal)} kcal",
                "4. Total Calories = ${round1(dexKcal)} + ${round1(protKcal)} + ${round1(lipidKcal)} = $totalKcal kcal"
            ),
            walkthroughAr = listOf(
                "1. الدكستروز الوريدي = $dexG × 3.4 = ${round1(dexKcal)} سعرة",
                "2. البروتين (الأحماض الأمينية) = $proteinG × 4 = ${round1(protKcal)} سعرة",
                "3. مستحلب الدهون 20% = $lipid20Ml × 2 = ${round1(lipidKcal)} سعرة",
                "4. المجموع الكلي = ${round1(dexKcal)} + ${round1(protKcal)} + ${round1(lipidKcal)} = $totalKcal kcal"
            )
        )
    }
}

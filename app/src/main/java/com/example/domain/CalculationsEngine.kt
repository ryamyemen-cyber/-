package com.example.domain

import kotlin.math.abs
import kotlin.math.pow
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
    TPN_CALORIES("tpn", "TPN Caloric Calculations", "حسابات التغذية الوريدية (TPN)", "3.4 / 4 / 10 kcal"),
    BEER_LAMBERT("beer_lambert", "Analytical UV-Vis (Beer-Lambert)", "التحليل الطيفي (قانون بير-لامبرت)", "A = ε · b · c"),
    HENDERSON_HASSELBALCH("henderson_hh", "Acid-Base Ionization (Henderson-Hasselbalch)", "تأين الدواء (هندرسون-هاسلبالخ)", "pH = pKa + log([A−]/[HA])"),
    HLB_EMULSION("hlb_emulsion", "Emulsion Surfactant Blend (HLB)", "حسابات الاستحلاب (HLB System)", "%A = (HLBt−B)/(A−B)×100"),
    SHELF_LIFE_T90("shelf_life", "Stability & Shelf Life (First-Order t90)", "الثباتية وعمر الصلاحية (t90)", "t90 = 0.105 / k")
}

data class CalcProblem(
    val topic: CalcTopic,
    val promptEn: String,
    val promptAr: String,
    val exactAnswer: Double,
    val unit: String,
    val mcqOptions: List<Double>,
    val walkthroughEn: List<String>,
    val walkthroughAr: List<String>
) {
    fun isCorrectNumeric(userInput: Double): Boolean {
        if (!userInput.isFinite()) return false
        if (exactAnswer == 0.0) return abs(userInput) < 0.01
        if (exactAnswer > 0.0 && userInput < 0.0) return false
        val relError = abs(userInput - exactAnswer) / abs(exactAnswer)
        return relError <= 0.01
    }
}

/**
 * 100% Offline Deterministic Pharmaceutical Calculations Lab (14 topics, ZERO AI calls).
 * Every generator delegates strictly to its pure validated `calc*` function.
 */
object CalculationsEngine {

    private fun round2(v: Double): Double = Math.round(v * 100.0) / 100.0
    private fun round1(v: Double): Double = Math.round(v * 10.0) / 10.0
    private fun round3(v: Double): Double = Math.round(v * 1000.0) / 1000.0

    // --- Pure Deterministic Clinical Formula Functions ---

    fun calcPediatricDoseMl(
        weightKg: Double,
        mgPerKgDay: Double,
        intervalHours: Int,
        strengthMgPer5mL: Double
    ): Double {
        require(weightKg.isFinite() && weightKg > 0.0) { "weightKg must be finite and > 0" }
        require(mgPerKgDay.isFinite() && mgPerKgDay > 0.0) { "mgPerKgDay must be finite and > 0" }
        require(intervalHours in 1..24 && 24 % intervalHours == 0) { "intervalHours must divide 24 evenly" }
        require(strengthMgPer5mL.isFinite() && strengthMgPer5mL > 0.0) { "strengthMgPer5mL must be finite and > 0" }
        val dosesPerDay = 24.0 / intervalHours
        val singleDoseMg = (weightKg * mgPerKgDay) / dosesPerDay
        return round2((singleDoseMg / strengthMgPer5mL) * 5.0)
    }

    fun calcBsaMosteller(heightCm: Double, weightKg: Double): Double {
        require(heightCm.isFinite() && heightCm > 0.0 && weightKg.isFinite() && weightKg > 0.0) {
            "heightCm and weightKg must be finite and > 0"
        }
        return sqrt((heightCm * weightKg) / 3600.0)
    }

    fun calcBsaDoseMg(heightCm: Double, weightKg: Double, dosePerM2: Double): Double {
        require(dosePerM2.isFinite() && dosePerM2 > 0.0) { "dosePerM2 must be finite and > 0" }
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
        require(heightInches.isFinite() && heightInches > 0.0) { "heightInches must be finite and > 0" }
        require(actualWeightKg.isFinite() && actualWeightKg > 0.0) { "actualWeightKg must be finite and > 0" }
        require(serumCreatinineMgDl.isFinite() && serumCreatinineMgDl > 0.0) { "serumCreatinineMgDl must be finite and > 0" }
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
        require(volumeMl.isFinite() && volumeMl > 0.0) { "volumeMl must be finite and > 0" }
        require(hours.isFinite() && hours > 0.0) { "hours must be finite and > 0" }
        require(dropFactorGttPerMl.isFinite() && dropFactorGttPerMl > 0.0) { "dropFactor must be finite and > 0" }
        return round1((volumeMl * dropFactorGttPerMl) / (hours * 60.0))
    }

    fun calcAlligationHighGrams(highPct: Double, lowPct: Double, targetPct: Double, totalGrams: Double): Double {
        require(highPct.isFinite() && lowPct.isFinite() && targetPct.isFinite() && totalGrams.isFinite()) {
            "Alligation inputs must be finite"
        }
        require(highPct > lowPct) { "highPct must be greater than lowPct" }
        require(targetPct > lowPct && targetPct < highPct) { "targetPct must lie strictly between lowPct and highPct" }
        require(totalGrams > 0.0) { "totalGrams must be > 0" }
        val partsHigh = targetPct - lowPct
        val partsLow = highPct - targetPct
        return round1((partsHigh / (partsHigh + partsLow)) * totalGrams)
    }

    fun calcDilutionVolumeV1(c1: Double, c2: Double, v2: Double): Double {
        require(c1.isFinite() && c2.isFinite() && v2.isFinite() && c1 > 0.0 && c2 > 0.0 && v2 > 0.0) {
            "c1, c2, v2 must be finite and > 0"
        }
        require(c2 <= c1) { "target concentration c2 cannot exceed stock concentration c1" }
        return round1((c2 * v2) / c1)
    }

    fun calcHalfLifeHours(vdLiters: Double, clLitersPerHr: Double): Double {
        require(vdLiters.isFinite() && vdLiters > 0.0 && clLitersPerHr.isFinite() && clLitersPerHr > 0.0) {
            "Vd and Cl must be finite and > 0"
        }
        return round2((0.693 * vdLiters) / clLitersPerHr)
    }

    fun calcLoadingDoseMg(cssMgPerL: Double, vdLiters: Double, saltFactorS: Double, bioavailabilityF: Double): Double {
        require(cssMgPerL.isFinite() && cssMgPerL > 0.0 && vdLiters.isFinite() && vdLiters > 0.0) {
            "Css and Vd must be finite and > 0"
        }
        require(saltFactorS.isFinite() && saltFactorS > 0.0 && saltFactorS <= 1.0) { "saltFactorS must be in (0, 1]" }
        require(bioavailabilityF.isFinite() && bioavailabilityF > 0.0 && bioavailabilityF <= 1.0) { "bioavailabilityF must be in (0, 1]" }
        return round1((cssMgPerL * vdLiters) / (saltFactorS * bioavailabilityF))
    }

    fun calcIsotonicityNaClGrams(volumeMl: Double, drugPercentWv: Double, eValue: Double): Double {
        require(volumeMl.isFinite() && volumeMl > 0.0 && drugPercentWv.isFinite() && drugPercentWv >= 0.0 && eValue.isFinite() && eValue >= 0.0) {
            "Isotonicity inputs must be finite and non-negative"
        }
        val drugGrams = (drugPercentWv / 100.0) * volumeMl
        val naclNeededTotal = 0.009 * volumeMl
        val naclEquivalentDrug = drugGrams * eValue
        return round2((naclNeededTotal - naclEquivalentDrug).coerceAtLeast(0.0))
    }

    fun calcTpnTotalKcal(dextroseGrams: Double, proteinGrams: Double, lipid20PercentMl: Double): Double {
        require(
            dextroseGrams.isFinite() && dextroseGrams >= 0.0 &&
                proteinGrams.isFinite() && proteinGrams >= 0.0 &&
                lipid20PercentMl.isFinite() && lipid20PercentMl >= 0.0
        ) { "TPN quantities must be finite and >= 0" }
        return round1(dextroseGrams * 3.4 + proteinGrams * 4.0 + lipid20PercentMl * 2.0)
    }

    fun calcBeerLambertConc(absorbance: Double, absorptivity: Double, pathLengthCm: Double): Double {
        require(absorbance.isFinite() && absorbance >= 0.0) { "absorbance must be finite and >= 0" }
        require(absorptivity.isFinite() && absorptivity > 0.0) { "absorptivity must be finite and > 0" }
        require(pathLengthCm.isFinite() && pathLengthCm > 0.0) { "pathLengthCm must be finite and > 0" }
        return round3(absorbance / (absorptivity * pathLengthCm))
    }

    fun calcHendersonAcidPercentUnionized(pH: Double, pKa: Double): Double {
        require(pH.isFinite() && pKa.isFinite()) { "pH and pKa must be finite" }
        val ratio = 10.0.pow(pH - pKa)
        val pctUnionized = (1.0 / (1.0 + ratio)) * 100.0
        return round1(pctUnionized)
    }

    fun calcHlbHighSurfactantPercent(targetHlb: Double, hlbLow: Double, hlbHigh: Double): Double {
        require(targetHlb.isFinite() && hlbLow.isFinite() && hlbHigh.isFinite()) { "HLB inputs must be finite" }
        require(hlbHigh > hlbLow) { "hlbHigh must exceed hlbLow" }
        require(targetHlb >= hlbLow && targetHlb <= hlbHigh) { "targetHlb must fall between hlbLow and hlbHigh" }
        return round1(((targetHlb - hlbLow) / (hlbHigh - hlbLow)) * 100.0)
    }

    fun calcShelfLifeT90Months(rateConstantKPerMonth: Double): Double {
        require(rateConstantKPerMonth.isFinite() && rateConstantKPerMonth > 0.0) { "k must be finite and > 0" }
        return round1(0.105 / rateConstantKPerMonth)
    }

    private fun buildUniqueMcqOptions(exact: Double, traps: List<Double>): List<Double> {
        val roundedExact = round3(exact)
        val set = linkedSetOf(roundedExact)
        for (t in traps) {
            val candidate = round3(t)
            if (candidate.isFinite() && candidate >= 0.0 && abs(candidate - roundedExact) / roundedExact.coerceAtLeast(0.01) > 0.03) {
                set.add(candidate)
            }
            if (set.size == 4) break
        }
        var multiplier = 1.25
        while (set.size < 4) {
            val fallback = round2(roundedExact.coerceAtLeast(0.2) * multiplier).coerceAtLeast(0.1)
            if (abs(fallback - roundedExact) > 0.02) set.add(fallback)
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
            CalcTopic.BEER_LAMBERT -> genBeerLambert(random)
            CalcTopic.HENDERSON_HASSELBALCH -> genHenderson(random)
            CalcTopic.HLB_EMULSION -> genHlb(random)
            CalcTopic.SHELF_LIFE_T90 -> genShelfLife(random)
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

        val traps = listOf(answerMl * dosesPerDay, answerMl / 2.0, round2(singleDoseMg / strengthMgPer5mL), answerMl * 1.5)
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
                "1. الجرعة اليومية الكلية = $weightKg × $mgPerKgDay = ${round1(dailyMg)} ملغ/يوم",
                "2. عدد الجرعات يومياً = 24 ÷ $intervalH = $dosesPerDay",
                "3. الجرعة الواحدة = ${round1(dailyMg)} ÷ $dosesPerDay = ${round2(singleDoseMg)} ملغ",
                "4. الحجم = (${round2(singleDoseMg)} × 5 مل) ÷ $strengthMgPer5mL = $answerMl مل"
            )
        )
    }

    private fun genBsa(r: Random): CalcProblem {
        val heightCm = listOf(155, 160, 165, 170, 175, 180, 185).random(r)
        val weightKg = listOf(55, 60, 68, 72, 78, 84, 90).random(r)
        val dosePerM2 = listOf(50, 75, 100, 120, 150).random(r)
        val bsa = calcBsaMosteller(heightCm.toDouble(), weightKg.toDouble())
        val doseMg = calcBsaDoseMg(heightCm.toDouble(), weightKg.toDouble(), dosePerM2.toDouble())

        val traps = listOf(
            round1(((heightCm * weightKg) / 3600.0) * dosePerM2),
            round1(doseMg * 0.8),
            round1(doseMg * 1.25),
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
                "2. BSA = √[($heightCm × $weightKg) ÷ 3600] = ${round2(bsa)} m²",
                "3. Educational Dose = ${round2(bsa)} m² × $dosePerM2 mg/m² = $doseMg mg"
            ),
            walkthroughAr = listOf(
                "1. معادلة Mosteller: مساحة سطح الجسم = √[(الطول × الوزن) ÷ 3600]",
                "2. BSA = ${round2(bsa)} م²",
                "3. الجرعة = ${round2(bsa)} × $dosePerM2 = $doseMg ملغ"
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

        val dosingWeight = if (actualWeight > ibw * 1.2) ibw + 0.4 * (actualWeight - ibw) else if (actualWeight < ibw) actualWeight else ibw
        val sexFactor = if (isFemale) 0.85 else 1.0
        val crcl = calcCockcroftGaultCrCl(age, isFemale, heightInches.toDouble(), actualWeight, scr)
        val wrongUsingAbw = round1(((140 - age) * actualWeight) / (72.0 * scr) * sexFactor)
        val wrongNoSex = round1(((140 - age) * dosingWeight) / (72.0 * scr) * (if (isFemale) 1.0 else 0.85))
        val traps = listOf(wrongUsingAbw, wrongNoSex, round1(crcl * 1.22), round1(crcl * 0.78))

        val sexEn = if (isFemale) "female" else "male"
        val sexAr = if (isFemale) "أنثى" else "ذكر"
        val wtLogicEn = if (actualWeight > ibw * 1.2) "ABW > 120% IBW → AdjBW = ${round1(dosingWeight)} kg" else "Use IBW = ${round1(dosingWeight)} kg"
        val wtLogicAr = if (actualWeight > ibw * 1.2) "الوزن الفعلي > 120% من المثالي ← AdjBW = ${round1(dosingWeight)} كجم" else "الوزن المثالي IBW = ${round1(dosingWeight)} كجم"

        return CalcProblem(
            topic = CalcTopic.RENAL_CRCL,
            promptEn = "Estimate Cockcroft-Gault CrCl (mL/min) for a $age-year-old $sexEn, height $heightInches inches, actual weight $actualWeight kg, serum creatinine $scr mg/dL.",
            promptAr = "قدّر تصفية الكرياتينين Cockcroft-Gault (mL/min) لمريض ($sexAr) عمره $age عاماً، الطول $heightInches بوصة، الوزن الفعلي $actualWeight كجم، الكرياتينين $scr mg/dL.",
            exactAnswer = crcl,
            unit = "mL/min",
            mcqOptions = buildUniqueMcqOptions(crcl, traps),
            walkthroughEn = listOf(
                "1. IBW = ${round1(ibw)} kg",
                "2. Weight selection: $wtLogicEn",
                "3. CrCl = [(140 - $age) × ${round1(dosingWeight)}] ÷ (72 × $scr)${if (isFemale) " × 0.85" else ""} = $crcl mL/min"
            ),
            walkthroughAr = listOf(
                "1. الوزن المثالي IBW = ${round1(ibw)} كجم",
                "2. اختيار الوزن: $wtLogicAr",
                "3. CrCl = [(140 - $age) × ${round1(dosingWeight)}] ÷ (72 × $scr)${if (isFemale) " × 0.85" else ""} = $crcl مل/دقيقة"
            )
        )
    }

    private fun genIvRate(r: Random): CalcProblem {
        val volMl = listOf(250, 500, 1000, 1500).random(r)
        val hours = listOf(4, 6, 8, 10, 12).random(r)
        val dropFactor = listOf(15, 20, 60).random(r)
        val mlPerHr = round1(volMl.toDouble() / hours)
        val gttPerMin = calcIvDripRateGttPerMin(volMl.toDouble(), hours.toDouble(), dropFactor.toDouble())

        val traps = listOf(mlPerHr, round1((volMl * 10.0) / (hours * 60.0)), round1(gttPerMin * 2.0), round1(gttPerMin / 2.0))
        return CalcProblem(
            topic = CalcTopic.IV_FLOW_RATE,
            promptEn = "Infuse $volMl mL of 0.9% NaCl over $hours hours using an IV tubing calibrated at $dropFactor gtt/mL. Calculate the infusion drip rate in drops/minute (gtt/min).",
            promptAr = "المطلوب تسريب $volMl مل من محلول ملحي 0.9% خلال $hours ساعات عبر جهاز تسريب معامله $dropFactor نقطة/مل. احسب معدل التقطير بـ (نقطة/دقيقة).",
            exactAnswer = gttPerMin,
            unit = "gtt/min",
            mcqOptions = buildUniqueMcqOptions(gttPerMin, traps),
            walkthroughEn = listOf(
                "1. Flow rate = $volMl mL ÷ $hours hr = $mlPerHr mL/hr",
                "2. Drip rate = ($volMl × $dropFactor) ÷ ${hours * 60} min = $gttPerMin gtt/min"
            ),
            walkthroughAr = listOf(
                "1. معدل التدفق = $volMl ÷ $hours = $mlPerHr مل/ساعة",
                "2. معدل التقطير = ($volMl × $dropFactor) ÷ ${hours * 60} = $gttPerMin نقطة/دقيقة"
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
        val highWeight = calcAlligationHighGrams(high.toDouble(), low.toDouble(), target.toDouble(), totalG.toDouble())
        val lowWeight = round1(totalG - highWeight)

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
                "2. Parts of $low% = |$high - $target| = $partsLow parts (Total = $totalParts)",
                "3. Grams of $high% = ($partsHigh ÷ $totalParts) × $totalG g = $highWeight g"
            ),
            walkthroughAr = listOf(
                "1. أجزاء التركيز الأعلى ($high%) = |$target - $low| = $partsHigh",
                "2. أجزاء التركيز الأقل ($low%) = |$high - $target| = $partsLow (المجموع = $totalParts)",
                "3. وزن مرهم $high% = ($partsHigh ÷ $totalParts) × $totalG = $highWeight غرام"
            )
        )
    }

    private fun genDilution(r: Random): CalcProblem {
        val c1 = listOf(10.0, 20.0, 25.0, 50.0).random(r)
        val c2 = listOf(1.0, 2.0, 4.0, 5.0).random(r)
        val v2 = listOf(100, 200, 250, 500).random(r)
        val v1 = calcDilutionVolumeV1(c1, c2, v2.toDouble())

        val traps = listOf(round1(v2 - v1), round1(v1 * 2.0), round1(v1 / 2.0), round1((c1 * v2) / (c2 * 10.0)))
        return CalcProblem(
            topic = CalcTopic.DILUTION,
            promptEn = "How many milliliters (mL) of a ${c1.toInt()}% w/v stock solution are required to prepare $v2 mL of a ${c2.toInt()}% w/v diluted solution using C1·V1 = C2·V2?",
            promptAr = "كم مليلتر (mL) من محلول مخزّن تركيزه ${c1.toInt()}% w/v نحتاج لتحضير $v2 مل بتركيز ${c2.toInt()}% w/v باستخدام C1·V1 = C2·V2؟",
            exactAnswer = v1,
            unit = "mL",
            mcqOptions = buildUniqueMcqOptions(v1, traps),
            walkthroughEn = listOf(
                "1. C1 × V1 = C2 × V2",
                "2. V1 = (${c2.toInt()} × $v2) ÷ ${c1.toInt()} = $v1 mL (QS to $v2 mL)"
            ),
            walkthroughAr = listOf(
                "1. المعادلة: C1 × V1 = C2 × V2",
                "2. V1 = (${c2.toInt()} × $v2) ÷ ${c1.toInt()} = $v1 مل"
            )
        )
    }

    private fun genHalfLife(r: Random): CalcProblem {
        val vd = listOf(20, 30, 40, 50, 60, 80).random(r)
        val cl = listOf(2.0, 4.0, 5.0, 6.0, 8.0, 10.0).random(r)
        val tHalf = calcHalfLifeHours(vd.toDouble(), cl)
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
                "1. t1/2 = (0.693 × Vd) ÷ Cl = (0.693 × $vd) ÷ $cl = $tHalf hours",
                "2. Steady State (5 × t1/2) ≈ $steadyState hours"
            ),
            walkthroughAr = listOf(
                "1. t1/2 = (0.693 × $vd) ÷ $cl = $tHalf ساعة",
                "2. حالة الثبات (~97% بعد 5 أعمار نصف) ≈ $steadyState ساعة"
            )
        )
    }

    private fun genLoadingMaintenance(r: Random): CalcProblem {
        val css = listOf(10, 12, 15, 20).random(r)
        val vd = listOf(30, 35, 40, 50).random(r)
        val saltS = listOf(0.8, 0.9, 1.0).random(r)
        val bioF = listOf(0.8, 1.0).random(r)
        val ld = calcLoadingDoseMg(css.toDouble(), vd.toDouble(), saltS, bioF)

        val traps = listOf(round1((css * vd).toDouble()), round1((css * vd) * saltS * bioF), round1(ld * 0.5), round1(ld * 1.4))
        return CalcProblem(
            topic = CalcTopic.PK_LOADING_MAINT,
            promptEn = "Calculate the Loading Dose (mg) needed to achieve Css = $css mg/L for a drug with Vd = $vd L, salt factor S = $saltS, and bioavailability F = $bioF.",
            promptAr = "احسب جرعة التحميل (Loading Dose بالملغ) لبلوغ تركيز Css = $css mg/L لدواء حجم توزيعه Vd = $vd لتر، معامل الملح S = $saltS والتوافر الحيوي F = $bioF.",
            exactAnswer = ld,
            unit = "mg",
            mcqOptions = buildUniqueMcqOptions(ld, traps),
            walkthroughEn = listOf(
                "1. LD = (Css × Vd) ÷ (S × F)",
                "2. LD = ($css × $vd) ÷ ($saltS × $bioF) = $ld mg"
            ),
            walkthroughAr = listOf(
                "1. المعادلة: LD = (Css × Vd) ÷ (S × F)",
                "2. LD = ($css × $vd) ÷ ($saltS × $bioF) = $ld ملغ"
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
        val naclToAdd = calcIsotonicityNaClGrams(volMl.toDouble(), drugPct, eValue)

        val traps = listOf(round2(naclNeededTotal), round2(naclEquivalentDrug), round2(naclNeededTotal + naclEquivalentDrug), round2((naclToAdd + 0.1) * 1.8))
        return CalcProblem(
            topic = CalcTopic.MEQ_MOSM_ISO,
            promptEn = "Make $volMl mL of a ${drugPct.toInt()}% w/v ophthalmic solution isotonic using NaCl (drug E-value = $eValue). How many grams (g) of NaCl must be added?",
            promptAr = "المطلوب جعل $volMl مل من قطرة عينية بتركيز ${drugPct.toInt()}% متساوية التوتر باستخدام NaCl (معامل التكافؤ E-value = $eValue). كم غراماً من NaCl نضيف؟",
            exactAnswer = naclToAdd,
            unit = "g NaCl",
            mcqOptions = buildUniqueMcqOptions(naclToAdd, traps),
            walkthroughEn = listOf(
                "1. Drug weight = ${round2(drugGrams)} g; NaCl equiv = ${round2(naclEquivalentDrug)} g",
                "2. Total NaCl for 0.9% = ${round2(naclNeededTotal)} g",
                "3. NaCl to add = ${round2(naclNeededTotal)} - ${round2(naclEquivalentDrug)} = $naclToAdd g"
            ),
            walkthroughAr = listOf(
                "1. وزن الدواء = ${round2(drugGrams)} غرام؛ مكافئه من NaCl = ${round2(naclEquivalentDrug)} غرام",
                "2. مجموع NaCl للتعادل = ${round2(naclNeededTotal)} غرام",
                "3. المضاف = ${round2(naclNeededTotal)} - ${round2(naclEquivalentDrug)} = $naclToAdd غرام"
            )
        )
    }

    private fun genTpnCalories(r: Random): CalcProblem {
        val dexG = listOf(150, 200, 250, 300).random(r)
        val proteinG = listOf(60, 75, 85, 100).random(r)
        val lipid20Ml = listOf(200, 250, 300, 350).random(r)

        val dexKcal = dexG * 3.4
        val protKcal = proteinG * 4.0
        val lipidKcal = lipid20Ml * 2.0
        val totalKcal = calcTpnTotalKcal(dexG.toDouble(), proteinG.toDouble(), lipid20Ml.toDouble())

        val traps = listOf(round1(dexG * 4.0 + protKcal + lipidKcal), round1(dexKcal + protKcal + lipid20Ml * 1.1), round1(dexKcal + lipidKcal), round1(totalKcal + 200.0))
        return CalcProblem(
            topic = CalcTopic.TPN_CALORIES,
            promptEn = "A TPN admixture supplies $dexG g of IV dextrose (3.4 kcal/g), $proteinG g of amino acids (4 kcal/g), and $lipid20Ml mL of 20% IV fat emulsion (2 kcal/mL). Calculate the TOTAL daily kcal.",
            promptAr = "كيس تغذية وريدية (TPN) يحتوي على $dexG غرام دكستروز وريدي (3.4 kcal/g)، و$proteinG غرام أحماض أمينية (4 kcal/g)، و$lipid20Ml مل مستحلب دهون 20% (2 kcal/mL). احسب إجمالي السعرات الحرارية (kcal).",
            exactAnswer = totalKcal,
            unit = "kcal",
            mcqOptions = buildUniqueMcqOptions(totalKcal, traps),
            walkthroughEn = listOf(
                "1. Dextrose = ${round1(dexKcal)} kcal; Protein = ${round1(protKcal)} kcal; 20% Lipid = ${round1(lipidKcal)} kcal",
                "2. Total = $totalKcal kcal"
            ),
            walkthroughAr = listOf(
                "1. الدكستروز = ${round1(dexKcal)}؛ البروتين = ${round1(protKcal)}؛ الدهون 20% = ${round1(lipidKcal)}",
                "2. الإجمالي = $totalKcal kcal"
            )
        )
    }

    private fun genBeerLambert(r: Random): CalcProblem {
        val absVal = listOf(0.30, 0.45, 0.60, 0.75, 0.90).random(r)
        val eps = listOf(15.0, 20.0, 30.0, 50.0).random(r)
        val path = listOf(1.0, 2.0).random(r)
        val conc = calcBeerLambertConc(absVal, eps, path)

        val traps = listOf(round3(absVal * eps * path), round3(conc * 2.0), round3(conc * 0.5), round3(absVal / (eps * 0.5)))
        return CalcProblem(
            topic = CalcTopic.BEER_LAMBERT,
            promptEn = "Using Beer-Lambert Law (A = ε·b·c), calculate drug concentration (g/L) if absorbance A = $absVal, absorptivity ε = $eps L/(g·cm), and cell path length b = $path cm.",
            promptAr = "باستخدام قانون بير-لامبرت (A = ε·b·c)، احسب تركيز الدواء (g/L) إذا كانت الامتصاصية A = $absVal ومعامل الامتصاص ε = $eps وطول الخلية b = $path سم.",
            exactAnswer = conc,
            unit = "g/L",
            mcqOptions = buildUniqueMcqOptions(conc, traps),
            walkthroughEn = listOf(
                "1. Beer-Lambert: c = A ÷ (ε × b)",
                "2. c = $absVal ÷ ($eps × $path) = $conc g/L"
            ),
            walkthroughAr = listOf(
                "1. القانون: c = A ÷ (ε × b)",
                "2. التركيز c = $absVal ÷ ($eps × $path) = $conc غرام/لتر"
            )
        )
    }

    private fun genHenderson(r: Random): CalcProblem {
        val pKa = listOf(3.4, 4.4, 5.2, 6.4).random(r)
        val delta = listOf(-2.0, -1.0, 0.0, 1.0).random(r)
        val pH = round1(pKa + delta)
        val pctUnionized = calcHendersonAcidPercentUnionized(pH, pKa)

        val traps = listOf(round1(100.0 - pctUnionized).coerceAtLeast(1.0), 50.0, round1((pctUnionized * 0.6).coerceAtLeast(2.0)), 80.0)
        return CalcProblem(
            topic = CalcTopic.HENDERSON_HASSELBALCH,
            promptEn = "A weak acid drug has pKa = $pKa in a physiological fluid at pH = $pH. Using Henderson-Hasselbalch, what percentage (%) of the drug is in the UNIONIZED (lipid-soluble) form?",
            promptAr = "دواء حمضي ضعيف له pKa = $pKa في وسط درجة حموضته pH = $pH. باستخدام هندرسون-هاسلبالخ، ما النسبة المئوية (%) للشكل غير المتأين؟",
            exactAnswer = pctUnionized,
            unit = "%",
            mcqOptions = buildUniqueMcqOptions(pctUnionized, traps),
            walkthroughEn = listOf(
                "1. pH - pKa = $pH - $pKa = $delta → [A−]/[HA] = 10^($delta)",
                "2. % Unionized = 1 ÷ (1 + 10^($delta)) × 100 = $pctUnionized%"
            ),
            walkthroughAr = listOf(
                "1. pH - pKa = $delta ← نسبة المتأين إلى غير المتأين = 10^($delta)",
                "2. نسبة غير المتأين = $pctUnionized%"
            )
        )
    }

    private fun genHlb(r: Random): CalcProblem {
        val targetHlb = listOf(10.0, 11.0, 12.0, 13.0).random(r)
        val hlbLow = 4.3 // Span 80
        val hlbHigh = 15.0 // Tween 80
        val pctTween = calcHlbHighSurfactantPercent(targetHlb, hlbLow, hlbHigh)
        val pctSpan = round1(100.0 - pctTween)

        val traps = listOf(pctSpan, 50.0, round1(pctTween * 0.75), round1(pctTween * 1.2))
        return CalcProblem(
            topic = CalcTopic.HLB_EMULSION,
            promptEn = "Formulate an emulsion requiring HLB = $targetHlb using Tween 80 (HLB = $hlbHigh) and Span 80 (HLB = $hlbLow). What percentage (%) of the surfactant blend should be Tween 80?",
            promptAr = "لتحضير مستحلب يتطلب HLB = $targetHlb باستخدام Tween 80 (HLB = $hlbHigh) و Span 80 (HLB = $hlbLow). ما النسبة المئوية (%) لـ Tween 80 في المزيج؟",
            exactAnswer = pctTween,
            unit = "%",
            mcqOptions = buildUniqueMcqOptions(pctTween, traps),
            walkthroughEn = listOf(
                "1. % Tween 80 = [(Target HLB - Low HLB) ÷ (High HLB - Low HLB)] × 100",
                "2. % Tween 80 = [($targetHlb - $hlbLow) ÷ ($hlbHigh - $hlbLow)] × 100 = $pctTween% (and $pctSpan% Span 80)"
            ),
            walkthroughAr = listOf(
                "1. نسبة Tween 80 = [(HLB المطلوب − الأقل) ÷ (الأعلى − الأقل)] × 100",
                "2. النسبة = $pctTween% Tween 80 (و $pctSpan% Span 80)"
            )
        )
    }

    private fun genShelfLife(r: Random): CalcProblem {
        val k = listOf(0.0035, 0.00525, 0.007, 0.0105, 0.015).random(r)
        val t90 = calcShelfLifeT90Months(k)

        val traps = listOf(round1(0.693 / k), round1(t90 * 2.0), round1(t90 * 0.5), round1(1.0 / k))
        return CalcProblem(
            topic = CalcTopic.SHELF_LIFE_T90,
            promptEn = "A compounded oral liquid follows first-order degradation with rate constant k = $k month⁻¹. Calculate its shelf life t90 (months to retain 90% potency).",
            promptAr = "يتحلل شراب دوائي وفق الرتبة الأولى بثابت سرعة k = $k /شهر. احسب عمر الصلاحية t90 (بالأشهر لبقاء 90% من الفعالية).",
            exactAnswer = t90,
            unit = "months",
            mcqOptions = buildUniqueMcqOptions(t90, traps),
            walkthroughEn = listOf(
                "1. First-order shelf life formula: t90 = 0.105 ÷ k",
                "2. t90 = 0.105 ÷ $k = $t90 months"
            ),
            walkthroughAr = listOf(
                "1. معادلة عمر الصلاحية للرتبة الأولى: t90 = 0.105 ÷ k",
                "2. t90 = 0.105 ÷ $k = $t90 شهراً"
            )
        )
    }
}

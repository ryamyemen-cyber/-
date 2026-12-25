package com.example.domain

enum class UserRole(
    val code: String,
    val labelEn: String,
    val labelAr: String,
    val subtitleEn: String,
    val subtitleAr: String
) {
    STUDENT(
        code = "STUDENT",
        labelEn = "Pharmacy Student",
        labelAr = "طالب كلية الصيدلة",
        subtitleEn = "Academic pharmacy subjects, SAR, pharmacognosy & calculations",
        subtitleAr = "المواد الجامعية الكاملة، الستركشر، العقاقير والحسابات"
    ),
    INTERN(
        code = "INTERN",
        labelEn = "Pharmacy Intern",
        labelAr = "متدرب فترة الامتياز",
        subtitleEn = "Prescription reading, LASA safety, lab values & OTC triage",
        subtitleAr = "قراءة الوصفات، LASA، الفحوصات المخبرية والمشورة"
    ),
    CANDIDATE(
        code = "CANDIDATE",
        labelEn = "Licensure Candidate",
        labelAr = "متقدم لاختبار المزاولة",
        subtitleEn = "Yemen (Sana'a/Aden), Saudi SPLE, GCC & global exams",
        subtitleAr = "صنعاء، عدن، البرومترك السعودي SPLE، الخليج والعالم"
    ),
    PHARMACIST(
        code = "PHARMACIST",
        labelEn = "Practicing Pharmacist",
        labelAr = "صيدلي ممارس",
        subtitleEn = "Drug families atlas, clinical calculators, FEFO & DDI",
        subtitleAr = "أطلس الأدوية والبدائل، الحاسبات السريرية، الصلاحية والتداخلات"
    );

    companion object {
        fun fromCode(raw: String?): UserRole = entries.firstOrNull { it.code == raw } ?: CANDIDATE
    }
}

/**
 * Canonical university-grade pharmacy taxonomy covering all academic pharmacy sciences,
 * licensure tracks, and newly requested clinical practice doors (Rx Reading & Lab Values).
 */
enum class AcademicSubject(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val shortAr: String,
    val iconKey: String
) {
    PHARMACOLOGY(
        id = "pharmacology",
        labelEn = "Pharmacology & Toxicology",
        labelAr = "علم الأدوية والسموم (Pharmacology)",
        shortAr = "علم الأدوية",
        iconKey = "medication"
    ),
    PHARMACOGNOSY(
        id = "pharmacognosy",
        labelEn = "Pharmacognosy & Phytochemistry",
        labelAr = "علم العقاقير والنباتات الطبية (Pharmacognosy)",
        shortAr = "علم العقاقير",
        iconKey = "eco"
    ),
    PHARMACEUTICS(
        id = "pharmaceutics",
        labelEn = "Pharmaceutics & Biopharmaceutics",
        labelAr = "الصيدلانيات والتقنية الصيدلانية (Pharmaceutics)",
        shortAr = "الصيدلانيات",
        iconKey = "science"
    ),
    MEDICINAL_CHEM(
        id = "medicinal_chem",
        labelEn = "Medicinal Chemistry & SAR",
        labelAr = "الكيمياء الدوائية والـ SAR (Medicinal Chem)",
        shortAr = "الكيمياء الدوائية",
        iconKey = "biotech"
    ),
    ANALYTICAL_CHEM(
        id = "analytical_chem",
        labelEn = "Pharmaceutical Analytical Chemistry",
        labelAr = "الكيمياء التحليلية الصيدلانية (Analytical Chem)",
        shortAr = "الكيمياء التحليلية",
        iconKey = "analytics"
    ),
    ORGANIC_CHEM(
        id = "organic_chem",
        labelEn = "Pharmaceutical Organic Chemistry",
        labelAr = "الكيمياء العضوية الصيدلانية (Organic Chem)",
        shortAr = "الكيمياء العضوية",
        iconKey = "hub"
    ),
    CLINICAL_PHARMACY(
        id = "clinical",
        labelEn = "Clinical Pharmacy & Pharmacotherapy",
        labelAr = "الصيدلة السريرية والعلاجيات (Clinical Pharmacy)",
        shortAr = "الصيدلة السريرية",
        iconKey = "local_hospital"
    ),
    INDUSTRIAL_PHARMACY(
        id = "industrial_pharmacy",
        labelEn = "Industrial Pharmacy & GMP",
        labelAr = "الصيدلة الصناعية وضبط الجودة (Industrial GMP)",
        shortAr = "الصيدلة الصناعية",
        iconKey = "precision_manufacturing"
    ),
    CALCULATIONS(
        id = "calculations",
        labelEn = "Pharmaceutical Calculations & PK",
        labelAr = "الحسابات الصيدلانية والحرائك (Calculations & PK)",
        shortAr = "الحسابات الدوائية",
        iconKey = "calculate"
    ),
    PHARMACY_MANAGEMENT(
        id = "pharmacy_management",
        labelEn = "Pharmacy Management & Marketing",
        labelAr = "إدارة الصيدليات والتسويق الدوائي (Management)",
        shortAr = "إدارة الصيدليات",
        iconKey = "storefront"
    ),
    LAW_ETHICS(
        id = "law",
        labelEn = "Pharmacy Ethics & Law (26/2002 & GCC)",
        labelAr = "أخلاقيات وقوانين المهنة (قانون 26/2002)",
        shortAr = "القوانين والأخلاقيات",
        iconKey = "gavel"
    ),
    MICROBIOLOGY(
        id = "microbiology",
        labelEn = "Medical Microbiology & Immunology",
        labelAr = "الأحياء الدقيقة الطبية والمناعة (Microbiology)",
        shortAr = "الأحياء الدقيقة",
        iconKey = "coronavirus"
    ),
    PROMETRIC_SA(
        id = "prometric_sa",
        labelEn = "Saudi Prometric (SPLE) Track",
        labelAr = "بنك البرومترك السعودي (SPLE)",
        shortAr = "برومترك SPLE",
        iconKey = "verified"
    ),
    OTC_CASES(
        id = "otc_cases",
        labelEn = "OTC Triage & Community Cases",
        labelAr = "حالات الصيدلية والمشورة (OTC Cases)",
        shortAr = "حالات الصيدلية OTC",
        iconKey = "medical_services"
    ),
    RX_READING(
        id = "rx_reading",
        labelEn = "Prescription Reading & LASA Safety",
        labelAr = "قراءة الوصفات الطبية وأخطاء الصرف (Rx & LASA)",
        shortAr = "قراءة الوصفات",
        iconKey = "receipt_long"
    ),
    LAB_VALUES(
        id = "lab_values",
        labelEn = "Clinical Lab Values & Diagnostics",
        labelAr = "قراءة الفحوصات الطبية والقيم الطبيعية (Lab Values)",
        shortAr = "الفحوصات الطبية",
        iconKey = "bloodtype"
    );

    companion object {
        // Backwards-compatible aliases for starter seed files
        val CLINICAL_THERAPEUTICS: AcademicSubject get() = CLINICAL_PHARMACY
        val CHEMISTRY: AcademicSubject get() = MEDICINAL_CHEM
        val INTERNSHIP: AcademicSubject get() = RX_READING

        fun fromId(raw: String?): AcademicSubject {
            val norm = raw?.trim()?.lowercase().orEmpty()
            return when (norm) {
                "pharmacology" -> PHARMACOLOGY
                "pharmacognosy" -> PHARMACOGNOSY
                "pharmaceutics" -> PHARMACEUTICS
                "medicinal_chem", "chemistry", "medicinal chemistry" -> MEDICINAL_CHEM
                "analytical_chem", "analytical" -> ANALYTICAL_CHEM
                "organic_chem", "organic" -> ORGANIC_CHEM
                "clinical", "clinical_pharmacy", "clinical therapeutics" -> CLINICAL_PHARMACY
                "industrial_pharmacy", "industrial" -> INDUSTRIAL_PHARMACY
                "calculations", "pk" -> CALCULATIONS
                "pharmacy_management", "management" -> PHARMACY_MANAGEMENT
                "law", "ethics_law", "law_ethics" -> LAW_ETHICS
                "microbiology", "immunology" -> MICROBIOLOGY
                "prometric_sa", "sple" -> PROMETRIC_SA
                "otc_cases", "otc" -> OTC_CASES
                "rx_reading", "rx", "internship" -> RX_READING
                "lab_values", "labs" -> LAB_VALUES
                else -> entries.firstOrNull {
                    it.id.equals(norm, ignoreCase = true) ||
                        it.labelEn.equals(norm, ignoreCase = true) ||
                        it.labelAr.equals(raw, ignoreCase = true)
                } ?: PHARMACOLOGY
            }
        }
    }
}

enum class FipCluster(val id: String, val labelEn: String, val labelAr: String) {
    PUBLIC_HEALTH("public_health", "Pharmaceutical Public Health", "الصحة العامة الصيدلانية"),
    PHARMACEUTICAL_CARE("pharmaceutical_care", "Pharmaceutical Care", "الرعاية الصيدلانية"),
    ORG_MANAGEMENT("org_management", "Organisation & Management", "التنظيم والإدارة"),
    PROFESSIONAL_PERSONAL("professional", "Professional / Personal", "الممارسة المهنية والشخصية");

    companion object {
        fun fromId(raw: String?): FipCluster =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.labelEn.equals(raw, ignoreCase = true) }
                ?: PHARMACEUTICAL_CARE
    }
}

data class ExamTrackPreset(
    val code: String,
    val nameEn: String,
    val nameAr: String,
    val authorityEn: String,
    val authorityAr: String,
    val defaultQuestions: Int,
    val defaultMinutes: Int,
    val passPercent: Int,
    val editableConfig: Boolean = false,
    val blueprintSummaryEn: String,
    val blueprintSummaryAr: String,
    val specialNoteEn: String = "",
    val specialNoteAr: String = ""
)

object ExamTracks {
    val all: List<ExamTrackPreset> = listOf(
        ExamTrackPreset(
            code = "YEMEN_SANAA",
            nameEn = "Yemen Licensure (Sana'a)",
            nameAr = "مزاولة اليمن — صنعاء",
            authorityEn = "Supreme Medical Council (Sana'a)",
            authorityAr = "المجلس الطبي الأعلى (صنعاء)",
            defaultQuestions = 50,
            defaultMinutes = 60,
            passPercent = 50,
            editableConfig = true,
            blueprintSummaryEn = "Core Pharmacy Sciences + Yemen Law 26/2002 (50 MCQs / 60 min)",
            blueprintSummaryAr = "العلوم الصيدلانية الأساسية + قانون 26/2002 (50 سؤالاً / 60 دقيقة)",
            specialNoteEn = "Candidate-reported format (editable Q count & timer in simulator).",
            specialNoteAr = "نمط متداول بين المتقدمين — يمكنك تعديل عدد الأسئلة والزمن في المحاكي."
        ),
        ExamTrackPreset(
            code = "YEMEN_ADEN",
            nameEn = "Yemen Licensure (Aden)",
            nameAr = "مزاولة اليمن — عدن",
            authorityEn = "Supreme Medical Council (Aden)",
            authorityAr = "المجلس الطبي الأعلى (عدن)",
            defaultQuestions = 100,
            defaultMinutes = 120,
            passPercent = 60,
            editableConfig = true,
            blueprintSummaryEn = "100 Electronic MCQs / 120–150 min (60% Pass)",
            blueprintSummaryAr = "100 سؤال إلكتروني / 120–150 دقيقة (نجاح 60%)",
            specialNoteEn = "Separate track for Bachelor & Diploma difficulty calibration (editable).",
            specialNoteAr = "مسار مستقل عن صنعاء مع إمكانية تعديل الزمن (120 أو 150 دقيقة)."
        ),
        ExamTrackPreset(
            code = "KSA_SPLE",
            nameEn = "Saudi SPLE (SCFHS)",
            nameAr = "الهيئة السعودية SPLE",
            authorityEn = "SCFHS (Prometric 2026–2027)",
            authorityAr = "هيئة التخصصات الصحية السعودية",
            defaultQuestions = 200,
            defaultMinutes = 240,
            passPercent = 65,
            blueprintSummaryEn = "2 Parts × 100 Q (120m + 30m break): Basic 10% | Pharm 35% | Social/Law 20% | Clinical 35%",
            blueprintSummaryAr = "جزآن × 100 سؤال (120د + 30د استراحة): حيوية 10% | صيدلانية 35% | قانون/إدارية 20% | سريرية 35%",
            specialNoteEn = "Official SCFHS pass score is 536 on a 200–800 scaled scale (NOT a raw percentage). Simulator reports authentic % mastery per domain without fabricating a scaled score.",
            specialNoteAr = "درجة النجاح الرسمية 536 على مقياس معياري (200–800) وليست نسبة مئوية. نعرض لك نسبة الإتقان الحقيقية لكل مجال بدقة دون اختلاق درجة معيارية."
        ),
        ExamTrackPreset(
            code = "UAE_DHA_PHARM",
            nameEn = "UAE DHA / DOH / MOHAP (General)",
            nameAr = "الإمارات — صيدلي عام (DHA/DOH)",
            authorityEn = "DHA / DOH / MOHAP Unified PQR",
            authorityAr = "هيئة الصحة بدبي / أبوظبي / وزارة الصحة",
            defaultQuestions = 150,
            defaultMinutes = 180,
            passPercent = 60,
            blueprintSummaryEn = "150 MCQs / 180 min | 60% Pass (Pharmacist PHO5481)",
            blueprintSummaryAr = "150 سؤالاً / 3 ساعات | النجاح 60% (مسار الصيدلي العام)"
        ),
        ExamTrackPreset(
            code = "UAE_DHA_CLIN",
            nameEn = "UAE DHA Clinical Pharmacist",
            nameAr = "الإمارات — صيدلي سريري (DHA)",
            authorityEn = "DHA Clinical (PHO5482)",
            authorityAr = "هيئة الصحة بدبي — الصيدلة السريرية",
            defaultQuestions = 150,
            defaultMinutes = 180,
            passPercent = 70,
            blueprintSummaryEn = "150 MCQs / 180 min | 70% Pass (Therapeutics, PK, Safety)",
            blueprintSummaryAr = "150 سؤالاً / 3 ساعات | النجاح 70% (العلاجيات، الحرائك، السلامة)"
        ),
        ExamTrackPreset(
            code = "QATAR_DHP",
            nameEn = "Qatar DHP / QCHP",
            nameAr = "قطر — ترخيص DHP",
            authorityEn = "MOPH Qatar (Prometric)",
            authorityAr = "وزارة الصحة العامة — قطر",
            defaultQuestions = 150,
            defaultMinutes = 180,
            passPercent = 60,
            blueprintSummaryEn = "150 MCQs / 180 min | Biomed 10% | Pharm 35.3% | Social/Law 20% | Clinical 34.7%",
            blueprintSummaryAr = "150 سؤالاً / 3 ساعات | حيوية 10% | صيدلانية 35.3% | قانون 20% | سريرية 34.7%"
        ),
        ExamTrackPreset(
            code = "OMAN_OMSB",
            nameEn = "Oman OMSB (OEP)",
            nameAr = "عُمان — اختبار OMSB",
            authorityEn = "Oman Medical Specialty Board",
            authorityAr = "المجلس العُماني للاختصاصات الطبية",
            defaultQuestions = 100,
            defaultMinutes = 150,
            passPercent = 60,
            blueprintSummaryEn = "100 MCQs / 150 min | Clinical 40% | Calc/Pharm 25% | Pharmacology 20% | Oman Law 15%",
            blueprintSummaryAr = "100 سؤال / 150 دقيقة | سريرية 40% | حسابات وصيدلانيات 25% | أدوية 20% | ممارسة عُمانية 15%"
        ),
        ExamTrackPreset(
            code = "BAHRAIN_NHRA",
            nameEn = "Bahrain NHRA",
            nameAr = "البحرين — اختبار NHRA",
            authorityEn = "NHRA Bahrain",
            authorityAr = "الهيئة الوطنية لتنظيم المهن الصحية",
            defaultQuestions = 150,
            defaultMinutes = 150,
            passPercent = 60,
            blueprintSummaryEn = "150 MCQs / 150 min (4 attempts / 3 yrs)",
            blueprintSummaryAr = "150 سؤالاً / ساعتان ونصف (60% نجاح متداول)"
        ),
        ExamTrackPreset(
            code = "US_NAPLEX",
            nameEn = "US NAPLEX (May 2025+)",
            nameAr = "أمريكا — NAPLEX (إطار 2025–2026)",
            authorityEn = "NABP (Pearson VUE)",
            authorityAr = "المجلس الوطني الأمريكي للصيدلة NABP",
            defaultQuestions = 225,
            defaultMinutes = 360,
            passPercent = 75,
            blueprintSummaryEn = "225 Q / 360 min | 5 Domains: Foundational 25% | Med Use 25% | Clinical Care 40% | Prof 5% | Mgmt 5%",
            blueprintSummaryAr = "225 سؤالاً / 6 ساعات | 5 مجالات: تأسيسية 25% | استخدام الدواء 25% | سريرية 40% | مهنية 5% | إدارة 5%"
        ),
        ExamTrackPreset(
            code = "US_FPGEE",
            nameEn = "US FPGEE",
            nameAr = "أمريكا — معادلة FPGEE",
            authorityEn = "NABP Foreign Pharmacy Equivalency",
            authorityAr = "اختبار المعادلة الأمريكية للصيادلة",
            defaultQuestions = 200,
            defaultMinutes = 270,
            passPercent = 75,
            blueprintSummaryEn = "200 Q | Biomed 12% | Pharm Sci 31% | Social/Admin 20% | Clinical 37%",
            blueprintSummaryAr = "200 سؤال | حيوية 12% | صيدلانية 31% | اجتماعية/إدارية 20% | ممارسة وسريرية 37%"
        ),
        ExamTrackPreset(
            code = "CA_PEBC_2027",
            nameEn = "Canada PEBC 2027 (Direct Part I)",
            nameAr = "كندا — مسار PEBC 2027 الجديد",
            authorityEn = "PEBC Ver 03-2026 Blueprint",
            authorityAr = "مجلس فحص الصيدلة الكندي (2027)",
            defaultQuestions = 200,
            defaultMinutes = 240,
            passPercent = 65,
            blueprintSummaryEn = "Direct to Qualifying Part I MCQ (Evaluating Exam retired Oct 2026): Care 50% | Distrib 20% | Prof 12% | Know 11% | Comm 4% | Lead 3%",
            blueprintSummaryAr = "دخول مباشر لـ Part I بعد إلغاء Evaluating Exam: رعاية 50% | صرف 20% | احترافية 12% | معرفة 11% | تواصل 4% | قيادة 3%"
        ),
        ExamTrackPreset(
            code = "UK_GPHC",
            nameEn = "UK GPhC Registration Assessment",
            nameAr = "بريطانيا — اختبار GPhC",
            authorityEn = "General Pharmaceutical Council (2026)",
            authorityAr = "المجلس الصيدلاني العام البريطاني",
            defaultQuestions = 160,
            defaultMinutes = 270,
            passPercent = 70,
            blueprintSummaryEn = "Part 1: 40 Free-Entry Calculations (120m) | Part 2: 90 SBA + 30 EMQ (150m)",
            blueprintSummaryAr = "الجزء 1: 40 حساباً بإدخال رقمي حر (120د) | الجزء 2: 120 سؤال SBA/EMQ (150د)"
        ),
        ExamTrackPreset(
            code = "AU_OPRA",
            nameEn = "Australia APC OPRA",
            nameAr = "أستراليا — اختبار OPRA (بديل KAPS)",
            authorityEn = "Australian Pharmacy Council",
            authorityAr = "مجلس الصيدلة الأسترالي APC",
            defaultQuestions = 120,
            defaultMinutes = 150,
            passPercent = 65,
            blueprintSummaryEn = "120 MCQs / 150 min | Therapeutics 45% | Biomed 20% | Pharm/Tox 15% | Chem/Biopharm 10% | PK/PD 10%",
            blueprintSummaryAr = "120 سؤالاً / 150 دقيقة | علاجيات 45% | حيوية 20% | أدوية وسموم 15% | كيمياء 10% | حرائك 10%"
        )
    )

    fun byCode(code: String?): ExamTrackPreset =
        all.firstOrNull { it.code == code } ?: all.first()
}

data class BilingualText(
    val en: String,
    val ar: String
)

data class QuestionOption(
    val key: String,
    val en: String,
    val ar: String = ""
)

data class QuestionDetailCard(
    val name: String,
    val isCorrect: Boolean = false,
    val field1Label: String = "",
    val field1: String = "",
    val field2Label: String = "",
    val field2: String = "",
    val field3Label: String = "",
    val field3: String = ""
)

object ContentProvenanceTier {
    const val HUMAN_VERIFIED = "HUMAN_VERIFIED"
    const val CURATED_CLINICAL_SEED = "CURATED_CLINICAL_SEED"
    const val LEGACY_UNAUDITED_IMPORT = "LEGACY_UNAUDITED_IMPORT"
    const val USER_AUTHORED = "USER_AUTHORED"
}

data class QuestionItem(
    val id: String,
    val subject: AcademicSubject,
    val fipCluster: FipCluster,
    val fipDomain: String,
    val examTracks: List<String>,
    val bloomLevel: String,
    val difficulty: String,
    val hasCalculation: Boolean,
    val stemEn: String,
    val stemArSummary: String,
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctKey: String,
    val rationaleCorrectEn: String,
    val rationaleCorrectAr: String,
    val distractorRationales: Map<String, BilingualText> = emptyMap(),
    val evidenceQuote: String = "",
    val referenceCitation: String,
    val verificationStatus: String = "APPROVED",
    // Extended Al-Adham Pharma fields (2..N bilingual options, hints, source, typo alerts, drug cards, update badge)
    val options: List<QuestionOption> = emptyList(),
    val displayNumber: String = "",
    val source: String = "",
    val hintAr: String = "",
    val typoAlert: String = "",
    val cards: List<QuestionDetailCard> = emptyList(),
    val updatedScientificBadge: String = "",
    val customDoorId: String = "",
    val provenanceTier: String = ContentProvenanceTier.CURATED_CLINICAL_SEED
) {
    fun resolvedOptions(): List<QuestionOption> {
        if (options.isNotEmpty()) return options
        return buildList {
            if (optionA.isNotBlank()) add(QuestionOption("A", optionA))
            if (optionB.isNotBlank()) add(QuestionOption("B", optionB))
            if (optionC.isNotBlank()) add(QuestionOption("C", optionC))
            if (optionD.isNotBlank()) add(QuestionOption("D", optionD))
        }
    }

    fun optionText(key: String, preferArabic: Boolean = false): String {
        val found = resolvedOptions().firstOrNull { it.key.equals(key, ignoreCase = true) }
        if (found != null) {
            return if (preferArabic) found.ar.ifBlank { found.en } else found.en.ifBlank { found.ar }
        }
        return when (key.uppercase()) {
            "A" -> optionA
            "B" -> optionB
            "C" -> optionC
            "D" -> optionD
            else -> ""
        }
    }
}

package com.example.domain

enum class UserRole(val code: String, val labelEn: String, val labelAr: String, val subtitleEn: String, val subtitleAr: String) {
    STUDENT(
        code = "STUDENT",
        labelEn = "Pharmacy Student",
        labelAr = "طالب كلية الصيدلة",
        subtitleEn = "Years 1–5 foundational subjects & calculations",
        subtitleAr = "المواد الجامعية التسع والحسابات الصيدلانية"
    ),
    INTERN(
        code = "INTERN",
        labelEn = "Pharmacy Intern",
        labelAr = "متدرب فترة التطبيق والامتياز",
        subtitleEn = "Prescription dispensing, LASA, OTC & counseling",
        subtitleAr = "صرف الوصفات، كشف الأخطاء، LASA والمشورة"
    ),
    CANDIDATE(
        code = "CANDIDATE",
        labelEn = "Licensure Candidate",
        labelAr = "متقدم لاختبار المزاولة والقبول",
        subtitleEn = "Yemen, SPLE, DHA, DHP, NAPLEX, PEBC, GPhC, OPRA",
        subtitleAr = "صنعاء، عدن، SPLE، الخليج، والاختبارات العالمية"
    ),
    PHARMACIST(
        code = "PHARMACIST",
        labelEn = "Practicing Pharmacist",
        labelAr = "صيدلي ممارس",
        subtitleEn = "Clinical calculators, drug monographs, FEFO & OTC",
        subtitleAr = "الحاسبات السريرية، دليل الأدوية، الصلاحية وOTC"
    );

    companion object {
        fun fromCode(raw: String?): UserRole = entries.firstOrNull { it.code == raw } ?: CANDIDATE
    }
}

enum class AcademicSubject(val id: String, val labelEn: String, val labelAr: String) {
    PHARMACOLOGY("pharmacology", "Pharmacology & Toxicology", "علم الأدوية والسموم"),
    CLINICAL_THERAPEUTICS("clinical", "Clinical Pharmacy & Therapeutics", "الصيدلة السريرية والعلاجيات"),
    PHARMACEUTICS("pharmaceutics", "Pharmaceutics & Biopharmaceutics", "الصيدلانيات والحرائك الدوائية"),
    PHARMACOGNOSY("pharmacognosy", "Pharmacognosy & Medicinal Plants", "العقاقير والنباتات الطبية"),
    CHEMISTRY("chemistry", "Pharmaceutical Chemistry (5 Branches)", "الكيمياء الصيدلانية (الفروع الخمسة)"),
    MICROBIOLOGY("microbiology", "Microbiology & Immunology", "الأحياء الدقيقة والمناعة"),
    CALCULATIONS("calculations", "Pharmaceutical Calculations", "حسابات الجرعات والصيدلة الرياضية"),
    LAW_ETHICS("law", "Yemen Law 26/2002 & GCC/Global Law", "التشريعات (قانون 26/2002 والخليج)"),
    INTERNSHIP("internship", "Internship & Dispensing Practice", "مسار التطبيق وصرف الوصفات");

    companion object {
        fun fromId(raw: String?): AcademicSubject =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.labelEn.equals(raw, ignoreCase = true) }
                ?: PHARMACOLOGY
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
            blueprintSummaryEn = "9 Pharmacy Subjects + Yemen Law 26/2002 (50 MCQs / 60 min)",
            blueprintSummaryAr = "المواد الصيدلانية التسع + قانون 26/2002 (50 سؤالاً / 60 دقيقة)",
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
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctKey: String,
    val rationaleCorrectEn: String,
    val rationaleCorrectAr: String,
    val distractorRationales: Map<String, BilingualText>,
    val evidenceQuote: String,
    val referenceCitation: String,
    val verificationStatus: String = "APPROVED"
) {
    fun optionText(key: String): String = when (key.uppercase()) {
        "A" -> optionA
        "B" -> optionB
        "C" -> optionC
        "D" -> optionD
        else -> ""
    }
}

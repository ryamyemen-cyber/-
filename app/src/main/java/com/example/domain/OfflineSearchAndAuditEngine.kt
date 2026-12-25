package com.example.domain

import com.example.data.local.CustomDoorEntity
import com.example.data.local.QBankPackDraftEntity
import com.example.data.local.QBankPackEntity
import com.example.data.local.ReferenceEntryEntity

enum class SearchHitType(val labelAr: String, val labelEn: String) {
    QUESTION("بنك الأسئلة", "QBank MCQ"),
    DRUG_FAMILY("عائلات الأدوية والـ SAR", "Drug Family & SAR"),
    DRUG_MONOGRAPH("الأطلس الدوائي المفرد", "Drug Monograph"),
    PHARMACOGNOSY("علم العقاقير والنباتات", "Pharmacognosy"),
    LAB_VALUE("الفحوصات المخبرية", "Lab Normal Values"),
    RX_LASA("الوصفات و LASA", "Rx & LASA Safety"),
    VITAMIN_DDI("الفيتامينات والتداخلات", "Vitamins & DDI"),
    CALCULATION("المعادلات والحسابات", "Calc Formula"),
    REFERENCE("المراجع العلمية", "Reference"),
    CUSTOM_DOOR("أبواب مخصصة", "Custom Door")
}

data class UniversalSearchHit(
    val id: String,
    val type: SearchHitType,
    val titleAr: String,
    val titleEn: String,
    val snippetAr: String,
    val snippetEn: String,
    val targetQuestionId: String? = null,
    val targetSubjectId: String? = null,
    val targetAtlasTab: Int? = null
)

data class CategoryCoverageAudit(
    val subject: AcademicSubject,
    val approvedCount: Int,
    val missingArabicCount: Int,
    val missingCitationCount: Int,
    val isThin: Boolean
)

data class ScientificAuditReport(
    val totalApprovedQuestions: Int,
    val totalPendingDrafts: Int,
    val totalQuarantinedPacks: Int,
    val updatedAnswerAlertsCount: Int,
    val typoAlertsCount: Int,
    val humanVerifiedCount: Int = 0,
    val curatedSeedCount: Int = 0,
    val legacyImportCount: Int = 0,
    val userAuthoredCount: Int = 0,
    val categoryCoverage: List<CategoryCoverageAudit>,
    val gapsAndMissingReferences: List<ReferenceEntryEntity>,
    val findingsAr: List<String>,
    val generatedAtEpochMs: Long = System.currentTimeMillis()
)

/**
 * 100% Offline Universal Search Lens across ALL 2,440+ questions, drug families, monographs,
 * pharmacognosy plants, clinical lab normal values, Rx abbreviations & LASA pairs, DDI,
 * vitamins, calculation formulas, medical references, and custom user doors.
 */
object OfflineSearchEngine {

    private fun norm(s: String): String = s.trim()
        .lowercase()
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ى', 'ي')
        .replace('ة', 'ه')

    fun searchAll(
        rawQuery: String,
        questions: List<QuestionItem>,
        references: List<ReferenceEntryEntity>,
        customDoors: List<CustomDoorEntity>,
        limit: Int = 60
    ): List<UniversalSearchHit> {
        val q = norm(rawQuery)
        if (q.length < 2) return emptyList()

        val hits = ArrayList<UniversalSearchHit>(limit)

        // 1. Custom Doors
        customDoors.forEach { d ->
            if (q in norm(d.titleAr) || q in norm(d.titleEn) || q in norm(d.descriptionAr)) {
                hits.add(
                    UniversalSearchHit(
                        id = "door_${d.doorId}",
                        type = SearchHitType.CUSTOM_DOOR,
                        titleAr = d.titleAr,
                        titleEn = d.titleEn,
                        snippetAr = d.descriptionAr.ifBlank { "باب صيدلاني مخصص" },
                        snippetEn = d.descriptionEn.ifBlank { "Custom Door" },
                        targetSubjectId = d.subjectId
                    )
                )
            }
        }

        // 2. Drug Families & SAR
        PharmacyAtlasesData.drugFamilies.forEach { fam ->
            val blob = norm("${fam.familyNameEn} ${fam.familyNameAr} ${fam.prototypeDrugs} ${fam.yemenSaudiTrades} ${fam.chemicalClassAndSarAr} ${fam.moaAr} ${fam.usesAr}")
            if (q in blob) {
                hits.add(
                    UniversalSearchHit(
                        id = fam.id,
                        type = SearchHitType.DRUG_FAMILY,
                        titleAr = "${fam.familyNameAr} (${fam.prototypeDrugs})",
                        titleEn = fam.familyNameEn,
                        snippetAr = "الأسماء التجارية: ${fam.yemenSaudiTrades}\n${fam.moaAr}",
                        snippetEn = fam.moaEn,
                        targetAtlasTab = 0
                    )
                )
            }
        }

        // 3. Individual Drug Monographs
        ClinicalToolboxData.monographs.forEach { m ->
            val blob = norm("${m.genericName} ${m.drugClassEn} ${m.drugClassAr} ${m.sfdaYemenTrades} ${m.moaAr} ${m.counselingAr}")
            if (q in blob) {
                hits.add(
                    UniversalSearchHit(
                        id = "mono_${m.rxNormCui}",
                        type = SearchHitType.DRUG_MONOGRAPH,
                        titleAr = "${m.genericName} — ${m.drugClassAr}",
                        titleEn = m.genericName,
                        snippetAr = "تجاري: ${m.sfdaYemenTrades} | ${m.counselingAr}",
                        snippetEn = m.counselingEn,
                        targetAtlasTab = 0
                    )
                )
            }
        }

        // 4. Pharmacognosy Plants
        PharmacyAtlasesData.pharmacognosyPlants.forEach { p ->
            val blob = norm("${p.nameAr} ${p.latinName} ${p.family} ${p.groupAr} ${p.activeConstituents} ${p.usesAndSafetyAr} ${p.testOrStructureNote}")
            if (q in blob) {
                hits.add(
                    UniversalSearchHit(
                        id = p.id,
                        type = SearchHitType.PHARMACOGNOSY,
                        titleAr = "${p.nameAr} (${p.latinName})",
                        titleEn = p.latinName,
                        snippetAr = "${p.activeConstituents} — ${p.usesAndSafetyAr}",
                        snippetEn = "${p.family}: ${p.activeConstituents}",
                        targetAtlasTab = 1
                    )
                )
            }
        }

        // 5. Clinical Lab Values
        PharmacyAtlasesData.labValues.forEach { lab ->
            val blob = norm("${lab.testNameEn} ${lab.testNameAr} ${lab.panelAr} ${lab.normalRange} ${lab.drugsRaising} ${lab.drugsLowering} ${lab.pharmacistNoteAr}")
            if (q in blob) {
                hits.add(
                    UniversalSearchHit(
                        id = lab.id,
                        type = SearchHitType.LAB_VALUE,
                        titleAr = "${lab.testNameAr} (${lab.normalRange} ${lab.unit})",
                        titleEn = lab.testNameEn,
                        snippetAr = "${lab.pharmacistNoteAr}\nيرفعها: ${lab.drugsRaising}",
                        snippetEn = "Normal: ${lab.normalRange} ${lab.unit}",
                        targetAtlasTab = 2
                    )
                )
            }
        }

        // 6. Rx Safety & LASA
        PharmacyAtlasesData.lasaPairs.forEach { lp ->
            if (q in norm("${lp.tallManA} ${lp.tallManB} ${lp.classAAr} ${lp.classBAr} ${lp.riskNoteAr}")) {
                hits.add(
                    UniversalSearchHit(
                        id = lp.id,
                        type = SearchHitType.RX_LASA,
                        titleAr = "LASA: ${lp.tallManA} ↔ ${lp.tallManB}",
                        titleEn = "${lp.tallManA} vs ${lp.tallManB}",
                        snippetAr = lp.riskNoteAr,
                        snippetEn = lp.riskNoteAr,
                        targetAtlasTab = 3
                    )
                )
            }
        }
        PharmacyAtlasesData.rxAbbreviations.forEach { ab ->
            if (q in norm("${ab.abbr} ${ab.intendedMeaningEn} ${ab.intendedMeaningAr} ${ab.hazardReasonAr}")) {
                hits.add(
                    UniversalSearchHit(
                        id = "rx_${ab.abbr}",
                        type = SearchHitType.RX_LASA,
                        titleAr = "اختصار محظور: ${ab.abbr} (${ab.intendedMeaningAr})",
                        titleEn = ab.abbr,
                        snippetAr = "${ab.hazardReasonAr} → البديل الآمن: ${ab.safeStandard}",
                        snippetEn = ab.safeStandard,
                        targetAtlasTab = 3
                    )
                )
            }
        }

        // 7. Vitamins & Regulatory
        PharmacyAtlasesData.vitaminsAndMinerals.forEach { v ->
            if (q in norm("${v.nameEn} ${v.nameAr} ${v.roleAr} ${v.deficiencyAr} ${v.toxicityOrInteractionAr}")) {
                hits.add(
                    UniversalSearchHit(
                        id = v.id,
                        type = SearchHitType.VITAMIN_DDI,
                        titleAr = "${v.nameAr} (${v.nameEn})",
                        titleEn = v.nameEn,
                        snippetAr = "النقص: ${v.deficiencyAr} | ${v.toxicityOrInteractionAr}",
                        snippetEn = v.nameEn,
                        targetAtlasTab = 4
                    )
                )
            }
        }

        // 8. Calculations Formulas
        CalcTopic.entries.forEach { topic ->
            if (q in norm("${topic.titleAr} ${topic.titleEn} ${topic.formulaTag}")) {
                hits.add(
                    UniversalSearchHit(
                        id = "calc_${topic.id}",
                        type = SearchHitType.CALCULATION,
                        titleAr = topic.titleAr,
                        titleEn = topic.titleEn,
                        snippetAr = "القانون: ${topic.formulaTag}",
                        snippetEn = topic.formulaTag
                    )
                )
            }
        }

        // 9. Medical References
        references.forEach { ref ->
            if (q in norm("${ref.title} ${ref.subjectAr} ${ref.descriptionAr} ${ref.tag}")) {
                hits.add(
                    UniversalSearchHit(
                        id = "ref_${ref.refId}",
                        type = SearchHitType.REFERENCE,
                        titleAr = ref.title,
                        titleEn = ref.title,
                        snippetAr = "${ref.subjectAr} — ${ref.descriptionAr.take(160)}",
                        snippetEn = ref.tag,
                        targetAtlasTab = 5
                    )
                )
            }
        }

        // 10. QBank Questions (2,440+ MCQs)
        for (item in questions) {
            if (hits.size >= limit) break
            val blob = norm("${item.id} ${item.displayNumber} ${item.stemEn} ${item.stemArSummary} ${item.rationaleCorrectAr} ${item.source} ${item.hintAr}")
            if (q in blob) {
                hits.add(
                    UniversalSearchHit(
                        id = "q_${item.id}",
                        type = SearchHitType.QUESTION,
                        titleAr = "[${item.subject.shortAr}] ${item.stemArSummary.ifBlank { item.stemEn }.take(95)}",
                        titleEn = item.stemEn.take(95),
                        snippetAr = item.rationaleCorrectAr.ifBlank { item.rationaleCorrectEn }.take(140),
                        snippetEn = item.rationaleCorrectEn.take(140),
                        targetQuestionId = item.id,
                        targetSubjectId = item.subject.id
                    )
                )
            }
        }

        return hits.take(limit)
    }
}

/**
 * Automated Scientific Audit Agent (وكيل التدقيق العلمي ونواقص المراجع):
 * Evaluates QBank integrity, subject depth, pending drafts, typo alerts, and generates the
 * dynamic "نواقص المراجع العلمية" report requesting missing books/PDFs from the user.
 */
object ScientificAuditAgent {
    private const val MIN_RECOMMENDED_PER_DOOR = 15

    fun runFullAudit(
        questions: List<QuestionItem>,
        packs: List<QBankPackEntity>,
        drafts: List<QBankPackDraftEntity>,
        references: List<ReferenceEntryEntity>
    ): ScientificAuditReport {
        val bySubject = questions.groupBy { it.subject }
        val coverage = AcademicSubject.entries.map { subject ->
            val list = bySubject[subject].orEmpty()
            val missingAr = list.count { it.stemArSummary.isBlank() || it.rationaleCorrectAr.isBlank() }
            val missingCite = list.count { it.referenceCitation.isBlank() }
            CategoryCoverageAudit(
                subject = subject,
                approvedCount = list.size,
                missingArabicCount = missingAr,
                missingCitationCount = missingCite,
                isThin = list.size < MIN_RECOMMENDED_PER_DOOR
            )
        }

        val dynamicGaps = mutableListOf<ReferenceEntryEntity>()
        dynamicGaps.addAll(references.filter { it.isMissingAlert })

        val thinSubjects = coverage.filter { it.isThin }
        thinSubjects.forEach { thin ->
            val gapId = "dyn_gap_${thin.subject.id}"
            if (dynamicGaps.none { it.refId == gapId }) {
                dynamicGaps.add(
                    ReferenceEntryEntity(
                        refId = gapId,
                        subjectAr = thin.subject.shortAr,
                        title = "توسعة بنك ${thin.subject.labelAr} (متوفر حالياً ${thin.approvedCount} سؤالاً)",
                        descriptionAr = "نوصي بتزويد وكيل التدقيق بملف أسئلة أو مرجع جامعي لرفع رصيد هذا الباب فوق $MIN_RECOMMENDED_PER_DOOR–100 سؤال وتغطية أوسع للامتحانات.",
                        tag = "ناقص كمياً — للتزويد",
                        isMissingAlert = true
                    )
                )
            }
        }

        val pendingCount = drafts.count { it.status == ContentReviewStatus.PENDING_HUMAN_REVIEW || it.status == ContentReviewStatus.DRAFT }
        val quarantinedPacks = packs.count { it.status == ContentReviewStatus.QUARANTINED }
        val updatedCount = questions.count { it.updatedScientificBadge.isNotBlank() }
        val typoAlerts = questions.count { it.typoAlert.isNotBlank() }
        val humanVerifiedCount = questions.count { it.provenanceTier == ContentProvenanceTier.HUMAN_VERIFIED }
        val curatedSeedCount = questions.count { it.provenanceTier == ContentProvenanceTier.CURATED_CLINICAL_SEED }
        val legacyImportCount = questions.count { it.provenanceTier == ContentProvenanceTier.LEGACY_UNAUDITED_IMPORT }
        val userAuthoredCount = questions.count { it.provenanceTier == ContentProvenanceTier.USER_AUTHORED }

        val findings = buildList {
            add("تم فحص ${questions.size} سؤالاً معتمداً عبر ${AcademicSubject.entries.size} باباً أكاديمياً (مدقق بشرياً: $humanVerifiedCount · نواة منتقاة: $curatedSeedCount · أرشيف مستورد قيد المراجعة السريرية: $legacyImportCount · شخصي: $userAuthoredCount).")
            if (legacyImportCount > 0) {
                add("تنبيه الشفافية العلمية: $legacyImportCount سؤالاً من الأرشيف المستورد اجتازت الفحص الهيكلي وتخضع للمراجعة السريرية المستمرة (يُفضّل اعتماد المراجع المعتمدة أو بلاغ التصحيح عند أي لبس).")
            }
            if (thinSubjects.isNotEmpty()) {
                add("أبواب بحاجة لدعم مراجع إضافية (< $MIN_RECOMMENDED_PER_DOOR سؤالاً): ${thinSubjects.joinToString("، ") { "${it.subject.shortAr} (${it.approvedCount})" }}.")
            } else {
                add("جميع الأبواب الأكاديمية تجاوزت الحد الأدنى للتغطية التأسيسية ($MIN_RECOMMENDED_PER_DOOR+ أسئلة/باب).")
            }
            if (pendingCount > 0) add("توجد $pendingCount مسودة حزمة بانتظار المراجعة السريرية البشرية قبل النشر.")
            if (quarantinedPacks > 0) add("توجد $quarantinedPacks حزم معزولة (Quarantined) للمراجعة.")
            if (typoAlerts > 0) add("يرصد البنك $typoAlerts تنبيهاً علمياً مصححاً من أخطاء المذكرات القديمة (typoAlert).")
            if (updatedCount > 0) add("تم تعليم $updatedCount سؤالاً بشارة تحديث علمي مع حفظ كامل لتقدم FSRS.")
        }

        return ScientificAuditReport(
            totalApprovedQuestions = questions.size,
            totalPendingDrafts = pendingCount,
            totalQuarantinedPacks = quarantinedPacks,
            updatedAnswerAlertsCount = updatedCount,
            typoAlertsCount = typoAlerts,
            humanVerifiedCount = humanVerifiedCount,
            curatedSeedCount = curatedSeedCount,
            legacyImportCount = legacyImportCount,
            userAuthoredCount = userAuthoredCount,
            categoryCoverage = coverage,
            gapsAndMissingReferences = dynamicGaps,
            findingsAr = findings
        )
    }
}

/**
 * Deterministic Offline Pharmacist Chat Synthesizer:
 * Produces structured bilingual explanations & citations when offline or when instant local answers suffice.
 */
object OfflinePharmacistChatEngine {
    fun answerOffline(
        userPrompt: String,
        questionContext: QuestionItem?,
        allQuestions: List<QuestionItem>,
        references: List<ReferenceEntryEntity>,
        customDoors: List<CustomDoorEntity>,
        language: String
    ): String {
        val isAr = language != "en"
        val sb = StringBuilder()

        if (questionContext != null && userPrompt.length < 180 &&
            (userPrompt.contains("سؤال") || userPrompt.contains("اشرح") || userPrompt.contains("لماذا") ||
                userPrompt.contains("explain", true) || userPrompt.contains("distractor", true))
        ) {
            if (isAr) {
                sb.appendLine("📘 **التحليل الصيدلاني المرجعي (أوفلاين):**")
                sb.appendLine("• **الإجابة الصحيحة:** ${questionContext.correctKey} — ${questionContext.optionText(questionContext.correctKey, preferArabic = true)}")
                sb.appendLine("• **التعليل العلمي:** ${questionContext.rationaleCorrectAr.ifBlank { questionContext.rationaleCorrectEn }}")
                if (questionContext.hintAr.isNotBlank()) {
                    sb.appendLine("• **تلميح سريري:** ${questionContext.hintAr}")
                }
                if (questionContext.typoAlert.isNotBlank()) {
                    sb.appendLine("⚠️ **تنبيه التصحيح العلمي:** ${questionContext.typoAlert}")
                }
                if (questionContext.cards.isNotEmpty()) {
                    sb.appendLine("• **مقارنة الخيارات:**")
                    questionContext.cards.take(4).forEach { c ->
                        sb.appendLine("  - ${c.name}: ${c.field1} | ${c.field2}")
                    }
                }
                sb.appendLine("📚 **المرجع:** ${questionContext.referenceCitation.ifBlank { questionContext.source }}")
            } else {
                sb.appendLine("📘 **Verified Offline Pharmacist Analysis:**")
                sb.appendLine("• **Correct Answer:** ${questionContext.correctKey} — ${questionContext.optionText(questionContext.correctKey, preferArabic = false)}")
                sb.appendLine("• **Rationale:** ${questionContext.rationaleCorrectEn.ifBlank { questionContext.rationaleCorrectAr }}")
                if (questionContext.typoAlert.isNotBlank()) {
                    sb.appendLine("⚠️ **Correction Alert:** ${questionContext.typoAlert}")
                }
                sb.appendLine("📚 **Reference:** ${questionContext.referenceCitation.ifBlank { questionContext.source }}")
            }
            return sb.toString().trim()
        }

        val hits = OfflineSearchEngine.searchAll(
            rawQuery = userPrompt,
            questions = allQuestions,
            references = references,
            customDoors = customDoors,
            limit = 5
        )

        if (hits.isEmpty()) {
            return if (isAr) {
                "وضع المساعد الأوفلاين نشط: لم أجد تطابقاً حرفياً في المراجع المحلية لعبارتك. جرّب كتابة اسم دواء (مثل Lisinopril أو Warfarin) أو فحص (مثل INR أو Potassium) أو نبات طبي (مثل Digitalis)، أو اتصل بالإنترنت لتفعيل Gemini السحابي.\n\n*تنبيه تعليمي: المعلومات للأغراض الدراسية الصيدلانية فقط ولا تغني عن القرار الطبي السريري.*"
            } else {
                "Offline Pharmacist Mode: No exact local match found. Try a drug name (e.g., Lisinopril, Warfarin), lab test (INR, K+), or medicinal plant (Digitalis), or go online for live Gemini reasoning.\n\n*Educational study aid only — not patient-specific medical advice.*"
            }
        }

        if (isAr) {
            sb.appendLine("🧪 **ملخص الصيدلاني الأوفلاين (من قواعد الأدهم فارما):**")
            hits.forEachIndexed { idx, hit ->
                sb.appendLine("${idx + 1}. **[${hit.type.labelAr}]** ${hit.titleAr}")
                sb.appendLine("   ${hit.snippetAr}")
            }
            sb.appendLine("\n*ملاحظة: لأي تحليل حواري موسع غير محفوظ محلياً، يُفعّل نموذج Gemini عند توفر الإنترنت.*")
        } else {
            sb.appendLine("🧪 **Offline Pharmacist Synthesis (Al-Adham Knowledge Base):**")
            hits.forEachIndexed { idx, hit ->
                sb.appendLine("${idx + 1}. **[${hit.type.labelEn}]** ${hit.titleEn}")
                sb.appendLine("   ${hit.snippetEn}")
            }
            sb.appendLine("\n*Educational study aid only — connect to internet for live Gemini expansion.*")
        }
        return sb.toString().trim()
    }
}

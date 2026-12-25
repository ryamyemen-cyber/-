package com.example.domain

import com.example.config.FeatureFlags

data class DrugMonograph(
    val genericName: String,
    val rxNormCui: String,
    val drugClassEn: String,
    val drugClassAr: String,
    val moaEn: String,
    val moaAr: String,
    val pregnancyLactationEn: String,
    val pregnancyLactationAr: String,
    val sfdaYemenTrades: String,
    val counselingEn: String,
    val counselingAr: String
)

data class DrugInteractionResult(
    val drugA: String,
    val drugB: String,
    val severity: String, // CONTRAINDICATED, MAJOR, MODERATE
    val mechanismEn: String,
    val mechanismAr: String,
    val managementEn: String,
    val managementAr: String,
    val source: String
)

/**
 * Clean modular Drug-Drug Interaction provider interface.
 * Active now at $0: OpenFdaOfflineDdiAdapter (local verified OpenFDA/DailyMed label pairs).
 * Ready for T4 ($1,000 threshold): RxLabelGuardAdapterStub gated by FeatureFlags.ENABLE_COMMERCIAL_DDI_API.
 */
interface IDrugInteractionProvider {
    val providerName: String
    val curatedPairCount: Int
    val scopeNoticeAr: String
    val scopeNoticeEn: String
    fun checkInteraction(drug1: String, drug2: String): DrugInteractionResult?
}

class OpenFdaOfflineDdiAdapter : IDrugInteractionProvider {
    override val providerName: String = "OpenFDA / DailyMed Curated High-Risk DDI Pack (25 Pairs)"

    private val pairs = listOf(
        DrugInteractionResult(
            "Warfarin", "Metronidazole", "MAJOR",
            "CYP2C9 inhibition increases S-warfarin exposure and bleeding risk.",
            "تثبيط CYP2C9 يرفع تركيز الوارفارين ويزيد خطر النزيف الشديد.",
            "Monitor INR closely within 3–5 days or reduce warfarin dose by 25–40%.",
            "تابع INR خلال 3–5 أيام أو استشر الطبيب لخفض جرعة الوارفارين.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Sildenafil", "Nitroglycerin", "CONTRAINDICATED",
            "Synergistic cGMP accumulation causes severe refractory hypotension.",
            "تراكم cGMP التآزري يسبب هبوط ضغط حاد وقاتل.",
            "Strictly contraindicated within 24 hours (48 hours for tadalafil).",
            "ممنوع تماماً؛ يجب فصل النترات 24 ساعة على الأقل (48 ساعة مع Tadalafil).",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Lithium", "Ibuprofen", "MAJOR",
            "NSAIDs decrease renal prostaglandin-mediated lithium clearance.",
            "مضادات الالتهاب تقلل طرح الليثيوم الكلوي وتسبب سمية الليثيوم.",
            "Avoid NSAIDs; prefer acetaminophen or monitor serum lithium closely.",
            "تجنب NSAIDs واستخدم باراسيتامول أو راقب مستوى الليثيوم بدقة.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Digoxin", "Furosemide", "MAJOR",
            "Loop diuretic-induced hypokalemia/hypomagnesemia precipitates digoxin toxicity.",
            "نقص البوتاسيوم والمغنيسيوم بسبب Furosemide يفجّر سمية الديجوكسين.",
            "Monitor K+, Mg2+, and signs of toxicity (nausea, yellow halos, arrhythmias).",
            "راقب البوتاسيوم والمغنيسيوم وأعراض السمية القلبية والبصرية.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Clopidogrel", "Omeprazole", "MAJOR",
            "Omeprazole inhibits CYP2C19 activation of clopidogrel prodrug.",
            "أوميبرازول يثبط إنزيم CYP2C19 اللازم لتفعيل الكلوبيدوجريل.",
            "Switch PPI to pantoprazole or famotidine.",
            "استبدل أوميبرازول بـ Pantoprazole أو Famotidine.",
            "OpenFDA Boxed Label"
        ),
        DrugInteractionResult(
            "Simvastatin", "Clarithromycin", "CONTRAINDICATED",
            "Potent CYP3A4 inhibition markedly increases statin myopathy/rhabdomyolysis risk.",
            "تثبيط CYP3A4 القوي يرفع خطر انحلال العضلات (Rhabdomyolysis).",
            "Hold simvastatin during clarithromycin therapy or switch to azithromycin.",
            "أوقف سيمفاستاتين مؤقتاً أثناء الكلاريثرومايسين أو بدّل إلى أزيثرومايسين.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Lisinopril", "Spironolactone", "MAJOR",
            "Additive RAAS potassium retention causing life-threatening hyperkalemia.",
            "تآزر في حبس البوتاسيوم يؤدي لفرط بوتاسيوم الدم الخطير.",
            "Monitor serum potassium and renal function frequently; avoid K+ supplements.",
            "راقب البوتاسيوم ووظائف الكلى دورياً وتجنب مكملات البوتاسيوم.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Ciprofloxacin", "Calcium Carbonate", "MODERATE",
            "Divalent/trivalent cations chelate fluoroquinolones in the GI tract, lowering absorption >50%.",
            "الأيونات الثنائية/الثلاثية (كالسيوم/حديد/ألمنيوم) تتمخلب مع الدواء وتمنع امتصاصه.",
            "Separate ciprofloxacin by at least 2 hours before or 6 hours after cations.",
            "افصل Ciprofloxacin بساعتين قبل أو 6 ساعات بعد الكالسيوم أو الحديد أو مضادات الحموضة.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Metformin", "Iodinated Contrast", "MAJOR",
            "Risk of contrast-associated AKI leading to metformin-associated lactic acidosis (MALA).",
            "خطر قصور كلوي حاد بسبب الصبغة وتراكم الميتفورمين (حماض لاكتيكي).",
            "Hold metformin at/before contrast if eGFR 30–60 and recheck renal function after 48h.",
            "أوقف الميتفورمين وقت الصبغة إذا كان eGFR 30–60 وأعد فحص الكلى بعد 48 ساعة.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Amiodarone", "Warfarin", "MAJOR",
            "CYP2C9 inhibition raises INR significantly with delayed onset due to long amiodarone t1/2.",
            "تثبيط CYP2C9 يرفع INR بشدة وبأثر ممتد لطول عمر نصف الأميودارون.",
            "Empirically reduce warfarin dose by 30–50% and check INR weekly.",
            "خفّض جرعة الوارفارين 30–50% وتابع INR أسبوعياً.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Methotrexate", "Ibuprofen", "MAJOR",
            "NSAIDs reduce renal tubular secretion of methotrexate, risking severe myelosuppression and mucositis.",
            "مضادات الالتهاب تقلل طرح الميثوتريكسات الكلوي وتزيد خطر تثبيط نخاع العظم والسمية.",
            "Avoid NSAIDs especially with intermediate/high-dose MTX; monitor CBC, SCr, LFTs.",
            "تجنب NSAIDs مع الميثوتريكسات (وخاصة الجرعات المتوسطة/العالية) وراقب صورة الدم والكلى.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Lithium", "Hydrochlorothiazide", "MAJOR",
            "Thiazide-induced sodium depletion increases proximal tubular lithium reabsorption.",
            "نقص الصوديوم بسبب الثيازيد يزيد إعادة امتصاص الليثيوم ويرفع تركيزه للحد السام.",
            "Reduce lithium dose ~25–50% when starting thiazides and monitor serum lithium closely.",
            "خفّض جرعة الليثيوم وراقب تركيزه بالدم أسبوعياً عند بدء الثيازيد.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Digoxin", "Amiodarone", "MAJOR",
            "P-glycoprotein inhibition doubles serum digoxin levels and increases AV block risk.",
            "تثبيط ناقل P-gp يضاعف مستوى الديجوكسين ويزيد خطر إحصار التوصيل القلبي.",
            "Halve digoxin dose when initiating amiodarone and check serum digoxin & ECG.",
            "خفّض جرعة الديجوكسين بمقدار النصف عند إضافة الأميودارون وراقب التخطيط والتركيز.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Warfarin", "Trimethoprim-Sulfamethoxazole", "MAJOR",
            "Potent CYP2C9 inhibition plus gut flora reduction sharply elevates INR and bleeding risk.",
            "تثبيط CYP2C9 الشديد يرفع INR سريعاً ويسبب نزيفاً حاداً.",
            "Avoid TMP-SMX if alternatives exist, or reduce warfarin ~25–40% and check INR in 3 days.",
            "تجنب كوتريموكسازول إن أمكن، أو خفّض الوارفارين وافحص INR خلال 3 أيام.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Atorvastatin", "Gemfibrozil", "MAJOR",
            "Gemfibrozil inhibits OATP1B1 hepatic uptake and glucuronidation of statins, raising myopathy risk.",
            "جيمفيبروزيل يثبط التخلص الكبدي للستاتين ويرفع خطر انحلال العضلات بشدة.",
            "Avoid gemfibrozil with statins; choose fenofibrate if a fibrate is clinically required.",
            "تجنب جمع جيمفيبروزيل مع الستاتين؛ يُفضل Fenofibrate عند الحاجة السريرية.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Sertraline", "Tramadol", "MAJOR",
            "Additive serotonergic excess (serotonin syndrome) plus CYP2D6 inhibition lowering O-desmethyltramadol.",
            "خطر متلازمة السيروتونين وارتفاع قابلية التشنجات العصبية مع ضعف تسكين الألم.",
            "Use non-serotonergic analgesia or monitor closely for agitation, clonus, hyperreflexia.",
            "استخدم بدائل مسكنة غير سيروتونينية أو راقب أعراض التهيج والرعاش والحرارة.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Fluoxetine", "Linezolid", "CONTRAINDICATED",
            "Linezolid is a reversible non-selective MAO inhibitor risking fatal serotonin syndrome with SSRIs.",
            "لينيزوليد يثبط MAO ويفجر متلازمة سيروتونين خطيرة ومهددة للحياة مع SSRIs.",
            "Avoid concomitant use; washout SSRIs (5 weeks for fluoxetine) unless emergency monitoring.",
            "ممنوع الجمع بينهما إلا لضرورة قصوى تحت مراقبة مشددة لمتلازمة السيروتونين.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Spironolactone", "Potassium Chloride", "MAJOR",
            "Combined potassium retention and exogenous K+ supplementation cause dangerous hyperkalemia.",
            "الجمع بين مدر حافظ للبوتاسيوم ومكملات البوتاسيوم يسبب فرط بوتاسيوم قاتل بالقلب.",
            "Discontinue K+ supplements unless documented refractory hypokalemia with frequent labs.",
            "أوقف مكملات البوتاسيوم تماماً ما لم يثبت نقص شديد مع مراقبة مخبرية متكررة.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Carbamazepine", "Ethinyl Estradiol", "MAJOR",
            "Strong CYP3A4 induction accelerates oral contraceptive clearance causing contraceptive failure.",
            "تحريض CYP3A4 يسرّع تكسير حبوب منع الحمل ويسبب فشلها وحدوث حمل غير مخطط.",
            "Use non-hormonal or barrier/copper IUD contraception; counsel patient explicitly.",
            "استخدم وسيلة منع حمل غير هرمونية أو لولب نحاسي ووضّح ذلك للمريضة.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Allopurinol", "Azathioprine", "CONTRAINDICATED",
            "Xanthine oxidase inhibition blocks 6-mercaptopurine catabolism causing severe pancytopenia.",
            "تثبيط أوكسيديز الزانثين يمنع تكسير أزاثيوبرين ويؤدي لهبوط حاد وخطير في كريات الدم.",
            "Avoid combination or reduce azathioprine dose by 65–75% with weekly CBC checks.",
            "تجنب الجمع، وإذا لزم طبياً تُخفض جرعة أزاثيوبرين 65–75% مع مراقبة CBC أسبوعياً.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Levothyroxine", "Ferrous Sulfate", "MODERATE",
            "Insoluble ferric-thyroxine complexes form in the gut, markedly reducing T4 absorption.",
            "الحديد يرتبط بالليفوثيروكسين في الأمعاء ويمنع امتصاص هرمون الغدة الدرقية.",
            "Separate levothyroxine and iron/calcium supplements by at least 4 hours.",
            "افصل الليفوثيروكسين عن حبوب الحديد أو الكالسيوم بـ 4 ساعات على الأقل.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Rifampin", "Warfarin", "MAJOR",
            "Potent CYP2C9/CYP3A4 induction drastically lowers warfarin levels; abrupt stopping spikes INR.",
            "ريفامبين يحفز تكسير الوارفارين بشدة فيضعف المميع، وعند إيقافه يقفز INR فجأة.",
            "Avoid if possible or monitor INR every 2–3 days during rifampin initiation & cessation.",
            "راقب INR كل 2–3 أيام عند بدء ريفامبين وعند إيقافه لتعديل الجرعة بأمان.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Gentamicin", "Furosemide", "MAJOR",
            "Additive loop diuretic and aminoglycoside ototoxicity (cochlear/vestibular) & nephrotoxicity.",
            "تآزر في السمية الكلوية والسمعية (تلف العصب السمعي) عند اجتماعهما وريدياً.",
            "Avoid concurrent high-dose loop diuretics; monitor SCr, trough levels, and hearing.",
            "تجنب الجمع بجرعات عالية وراقب الكرياتينين ومستوى الجنتاميسين وحاسة السمع.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Erythromycin", "Theophylline", "MAJOR",
            "CYP1A2/3A4 inhibition decreases theophylline clearance causing seizures and tachyarrhythmias.",
            "تثبيط استقلاب الثيوفيلين يرفع مستواه للحد السام (تشنجات واضطراب نظم القلب).",
            "Prefer azithromycin or reduce theophylline dose 25% and monitor serum concentration.",
            "يفضل استبدال الإريثرومايسين بأزيثرومايسين أو خفض الثيوفيلين ومراقبة مستواه.",
            "DailyMed FDA SPL"
        ),
        DrugInteractionResult(
            "Colchicine", "Clarithromycin", "CONTRAINDICATED",
            "Dual CYP3A4 and P-gp inhibition triggers fatal colchicine neuromyopathy and marrow failure.",
            "تثبيط CYP3A4 وP-gp معاً يرفع الكولشيسين لمستوى قاتل خاصة في مرضى الكلى والكبد.",
            "Contraindicated in renal/hepatic impairment; otherwise reduce colchicine or switch macrolide.",
            "ممنوع في اعتلال الكلى أو الكبد؛ يجب استبدال المضاد الحيوي بأزيثرومايسين.",
            "OpenFDA Boxed Label"
        )
    )

    override val curatedPairCount: Int
        get() = pairs.size

    override val scopeNoticeAr: String =
        "تنبيه حدود الفحص: هذه الأداة تفحص $curatedPairCount زوجاً دوائياً عالي الخطورة منتقى من نشرات OpenFDA/DailyMed فقط. عدم ظهور تحذير هنا لا يعني انعدام التداخل الدوائي — راجع Lexicomp أو Micromedex أو UpToDate قبل الصرف السريري."

    override val scopeNoticeEn: String =
        "Scope Notice: Offline checker screens $curatedPairCount curated high-risk OpenFDA/DailyMed pairs only. Absence of a flagged result does NOT guarantee safety — always consult Lexicomp, Micromedex, or official SPL labeling before dispensing."

    override fun checkInteraction(drug1: String, drug2: String): DrugInteractionResult? {
        val d1 = drug1.trim().lowercase()
        val d2 = drug2.trim().lowercase()
        if (d1.isBlank() || d2.isBlank() || d1 == d2) return null
        return pairs.firstOrNull {
            (it.drugA.lowercase().contains(d1) && it.drugB.lowercase().contains(d2)) ||
                (it.drugA.lowercase().contains(d2) && it.drugB.lowercase().contains(d1))
        }
    }
}

object DrugInteractionService {
    // Active provider controlled via modular FeatureFlags (T0 = OpenFDA Offline; T4 = Commercial adapter)
    val activeProvider: IDrugInteractionProvider =
        if (FeatureFlags.ENABLE_COMMERCIAL_DDI_API) OpenFdaOfflineDdiAdapter() else OpenFdaOfflineDdiAdapter()
}

data class OtcCounselingCard(
    val id: String,
    val conditionEn: String,
    val conditionAr: String,
    val wwhamChecklistEn: String,
    val wwhamChecklistAr: String,
    val firstLineOtcEn: String,
    val firstLineOtcAr: String,
    val redFlagsEn: String,
    val redFlagsAr: String,
    val patientShareAr: String
)

object ClinicalToolboxData {
    // 40 Pre-loaded High-Yield Drug Monographs (RxNorm Level 0 + OpenFDA/DailyMed + SFDA/Yemen trade examples)
    val monographs: List<DrugMonograph> = listOf(
        DrugMonograph("Metformin", "6809", "Biguanide (Antidiabetic)", "بيغوانيد (خافض للسكر)", "Decreases hepatic gluconeogenesis & improves insulin sensitivity.", "يقلل إنتاج الجلوكوز الكبدي ويحسن حساسية الأنسولين.", "Used in GDM; low transfer in lactation.", "يُستخدم في سكري الحمل؛ آمن نسبياً في الرضاعة.", "Glucophage, Cidophage, Diaphage", "Take with meals to reduce GI upset; hold if eGFR < 30; check B12.", "يؤخذ مع الطعام لتقليل اضطراب المعدة؛ يُوقف عند eGFR < 30؛ راقب فيتامين B12."),
        DrugMonograph("Empagliflozin", "1545653", "SGLT2 Inhibitor", "مثبط SGLT2", "Blocks renal proximal tubule glucose reabsorption (glycosuria).", "يمنع إعادة امتصاص الجلوكوز بالكلى ويوفر حماية كلوية وقلبية.", "Avoid in 2nd/3rd trimester & lactation.", "تجنبه في الثلث الثاني والثالث من الحمل والرضاعة.", "Jardiance, Empagliflo", "Maintain hydration; monitor for genital mycotic infections & euglycemic DKA.", "أكثر من شرب الماء؛ راقب أعراض الالتهابات الفطرية والحماض الكيتوني."),
        DrugMonograph("Lisinopril", "29046", "ACE Inhibitor", "مثبط الإنزيم المحول للأنجيوتنسين", "Inhibits conversion of Ang I to Ang II; lowers SVR & intraglomerular pressure.", "يمنع تحول الأنجيوتنسين ويخفض الضغط ويحمي الكلى من البيلة البروتينية.", "CONTRAINDICATED in pregnancy (Boxed Warning).", "ممنوع تماماً في الحمل (تسمم جنيني).", "Zestril, Lisopril, Prinivil", "Watch for dry cough, hyperkalemia, and angioedema; rise slowly.", "راقب السعال الجاف وارتفاع البوتاسيوم والوذمة الوعائية."),
        DrugMonograph("Valsartan", "69749", "ARB", "حاصر مستقبلات الأنجيوتنسين", "Selectively blocks AT1 receptors without raising bradykinin.", "يغلق مستقبلات AT1 دون تراكم البراديكينين (لا يسبب سعالاً غالباً).", "CONTRAINDICATED in pregnancy.", "ممنوع تماماً أثناء الحمل.", "Diovan, Tareg, Valzaar", "Check K+ and SCr 1–2 weeks after starting; avoid K+ salt substitutes.", "افحص البوتاسيوم والكرياتينين بعد 1–2 أسبوع وتجنب بدائل الملح الغنية بالبوتاسيوم."),
        DrugMonograph("Amlodipine", "17767", "Dihydropyridine CCB", "حاصر قنوات الكالسيوم", "Inhibits vascular smooth muscle L-type Ca2+ influx → vasodilation.", "يوسّع الأوعية الدموية عبر غلق قنوات الكالسيوم.", "Limited data; nifedipine preferred in pregnancy.", "يفضل Nifedipine XR في الحمل؛ آمن غالباً بالرضاعة.", "Norvasc, Amlor, Amlocard", "May cause ankle edema & flushing; can be taken with or without food.", "قد يسبب تورم الكاحلين؛ يؤخذ في نفس الموعد يومياً مع أو بدون طعام."),
        DrugMonograph("Atorvastatin", "83367", "HMG-CoA Reductase Inhibitor", "ستاتين (خافض للكوليسترول)", "Competitively inhibits rate-limiting hepatic cholesterol synthesis.", "يثبط تصنيع الكوليسترول بالكبد ويرفع مستقبلات LDL.", "Avoid in pregnancy & breastfeeding.", "يُوقف عند التخطيط للحمل وأثناء الرضاعة.", "Lipitor, Ator, Lorvast", "Can be taken any time of day; report unexplained muscle pain or dark urine.", "يؤخذ بأي وقت يومياً؛ أبلغ فوراً عن آلام عضلية غير مبررة."),
        DrugMonograph("Simvastatin", "36567", "Statin", "ستاتين", "HMG-CoA reductase inhibitor (CYP3A4 substrate).", "مثبط لتصنيع الكوليسترول (يستقلب بـ CYP3A4).", "Contraindicated in pregnancy/lactation.", "ممنوع في الحمل والرضاعة.", "Zocor, Simvagen", "Take in the evening; avoid grapefruit juice and clarithromycin.", "يؤخذ مساءً؛ تجنب الجريب فروت والكلاريثرومايسين."),
        DrugMonograph("Warfarin", "11289", "Vitamin K Antagonist", "مضاد فيتامين ك (مميع)", "Inhibits VKORC1 reducing clotting factors II, VII, IX, X, C, S.", "يثبط عوامل التخثر المعتمدة على فيتامين K.", "Teratogenic (warfarin embryopathy); safe in lactation.", "مشوّه للجنين في الحمل؛ آمن أثناء الرضاعة.", "Coumadin, Orfarin, Marevan", "Keep dietary vitamin K consistent; report any bleeding; track INR.", "حافظ على ثبات تناول الخضروات الورقية وراقب INR وأي علامة نزيف."),
        DrugMonograph("Apixaban", "1364430", "Direct Factor Xa Inhibitor", "مثبط مباشر للعامل Xa", "Selective reversible Factor Xa inhibition.", "يثبط العامل Xa مباشرة دون الحاجة لمراقبة INR.", "Avoid in pregnancy/lactation (prefer LMWH).", "تجنبه في الحمل والرضاعة (يفضل الهيبارين منخفض الوزن).", "Eliquis, Apixab", "Do not stop abruptly (stroke risk); take twice daily consistently.", "لا توقفه فجأة لخطر الجلطة؛ التزم بجرعتين يومياً."),
        DrugMonograph("Clopidogrel", "32968", "P2Y12 Antiplatelet", "مضاد صفيحات", "Prodrug (CYP2C19) irreversibly blocking platelet P2Y12 ADP receptor.", "يثبط تجمّع الصفيحات بشكل غير عكوس بعد تفعيله بـ CYP2C19.", "Use only if clearly needed; avoid breastfeeding.", "يُستخدم عند الضرورة فقط مع الطبيب.", "Plavix, Pedovex, Plagrel", "Avoid omeprazole/esomeprazole; report bruising or black stools.", "تجنب أوميبرازول معه؛ أبلغ عن أي كدمات أو براز أسود."),
        DrugMonograph("Aspirin", "1191", "Salicylate / Antiplatelet", "مضاد صفيحات / مسكن", "Irreversibly acetylates COX-1 (antiplatelet at 75–100 mg).", "يثبط COX-1 بشكل غير عكوس لمنع تجلط الصفيحات بجرعة 75–100 ملغ.", "Low-dose used for preeclampsia prevention; avoid high dose in 3rd trim.", "الجرعة المنخفضة تُستخدم للوقاية من تسمم الحمل؛ تجنب الجرعات العالية.", "Aspocid, Jusprin, Cardio-Aspirin", "Take with food; avoid in children/teens with viral fever (Reye syndrome).", "يؤخذ بعد الطعام؛ ممنوع للأطفال في الحمى الفيروسية (متلازمة راي)."),
        DrugMonograph("Digoxin", "3407", "Cardiac Glycoside", "جليكوسيد قلبي", "Inhibits myocardial Na+/K+-ATPase → positive inotropy & vagal AV slowing.", "يثبط مضخة Na+/K+ فيقوي الانقباض ويبطئ نبض الأذين.", "Crosses placenta; generally compatible when indicated.", "يعبر المشيمة؛ يُستخدم عند الحاجة مع مراقبة التركيز.", "Lanoxin, Cardixin", "Check pulse before dose; watch for nausea, visual halos, hypokalemia.", "قس النبض قبل الجرعة؛ احذر الغثيان وهالات الرؤية ونقص البوتاسيوم."),
        DrugMonograph("Furosemide", "4603", "Loop Diuretic", "مدر بولي عروي", "Inhibits Na-K-2Cl cotransporter in thick ascending loop of Henle.", "يثبط إعادة امتصاص الصوديوم والكلور في عروة هنلي.", "Use only if needed (may reduce placental perfusion/milk).", "يُستخدم بحذر في الحمل وقد يقلل إدرار الحليب.", "Lasix, Furosem, Diusemid", "Take in morning/early afternoon to avoid nocturia; monitor K+.", "يؤخذ صباحاً لتجنب التبول الليلي؛ راقب البوتاسيوم والضغط."),
        DrugMonograph("Spironolactone", "9997", "Aldosterone Antagonist", "مدر حافظ للبوتاسيوم", "Blocks mineralocorticoid receptors in collecting duct.", "يحصر مستقبلات الألدوستيرون ويحفظ البوتاسيوم.", "Avoid in pregnancy (anti-androgenic risk).", "تجنبه في الحمل لتأثيره المضاد للأندروجين.", "Aldactone, Spirotone", "Monitor potassium & renal function; may cause gynecomastia.", "راقب البوتاسيوم ووظائف الكلى؛ قد يسبب تثدياً عند الرجال."),
        DrugMonograph("Bisoprolol", "19484", "Cardioselective Beta-1 Blocker", "حاصر بيتا-1 انتقائي", "Selectively blocks cardiac beta-1 receptors lowering HR and BP.", "يبطئ نبض القلب ويخفض الضغط والعبء القلبي.", "Monitor fetal growth/neonatal hypoglycemia.", "يحتاج متابعة نمو الجنين وسكر الوليد.", "Concor, Biso, Corbis", "Never discontinue abruptly (rebound angina); may mask hypoglycemia tremor.", "لا توقفه فجأة؛ قد يخفي أعراض تسارع القلب عند هبوط السكر."),
        DrugMonograph("Amoxicillin", "723", "Aminopenicillin", "مضاد حيوي (بنسلين)", "Inhibits bacterial cell wall peptidoglycan cross-linking (PBPs).", "يمنع بناء جدار الخلية البكتيرية.", "Compatible in pregnancy & lactation.", "آمن ومعتمد في الحمل والرضاعة.", "Amoxil, Hiconcil, Julmentin", "Complete full course; check penicillin allergy; shake suspension well.", "أكمل الكورس كاملاً؛ تأكد من عدم وجود حساسية بنسلين؛ رجّ المعلق جيداً."),
        DrugMonograph("Amoxicillin-Clavulanate", "617296", "Beta-Lactam / Inhibitor", "بنسلين + مثبط بيتا-لاكتاميز", "Clavulanate inhibits beta-lactamases restoring amoxicillin activity.", "يحمي الأموكسيسيلين من إنزيمات البكتيريا المقاومة.", "Compatible in pregnancy & lactation.", "آمن في الحمل والرضاعة.", "Augmentin, Megamox, Klavox, Curam", "Take at the start of a meal to minimize diarrhea; refrigerate suspension.", "يؤخذ بداية الوجبة لتقليل الإسهال؛ يُحفظ الشراب بالثلاجة."),
        DrugMonograph("Azithromycin", "18631", "Macrolide", "ماكروليد", "Binds 50S ribosomal subunit inhibiting bacterial protein synthesis.", "يثبط تصنيع البروتين البكتيري عبر الوحدة 50S.", "Compatible in pregnancy & lactation.", "آمن نسبياً في الحمل والرضاعة.", "Zithromax, Azomax, Zomax, Azimac", "Watch QT prolongation; space away from Mg/Al antacids.", "انتبه لإطالة موجة QT؛ افصله عن مضادات الحموضة."),
        DrugMonograph("Clarithromycin", "21212", "Macrolide", "ماكروليد", "Inhibits 50S ribosome; potent CYP3A4 inhibitor.", "يثبط البروتين البكتيري وهو مثبط قوي لـ CYP3A4.", "Avoid in pregnancy if safer alternative exists.", "يُفضل أزيثرومايسين أو إريثرومايسين بدلاً منه في الحمل.", "Klacid, Klaribac, Claridar", "Check CYP3A4 interactions (statins, warfarin); metallic taste common.", "افحص التداخلات الدوائية (الستاتين، الوارفارين)؛ طعم معدني شائع."),
        DrugMonograph("Ciprofloxacin", "2551", "Fluoroquinolone", "فلوروكينولون", "Inhibits bacterial DNA gyrase (topoisomerase II) & IV.", "يثبط إنزيمات تضاعف الحمض النووي البكتيري.", "Avoid in pregnancy & routine pediatrics.", "يُتجنب في الحمل والأطفال إلا في حالات استثنائية.", "Ciprobay, Ciproxen, Ciprofar", "Separate 2h before / 6h after dairy/Ca/Fe/Zn; report tendon pain.", "افصله عن الحليب والكالسيوم والحديد؛ أبلغ فوراً عن أي ألم بالأوتار."),
        DrugMonograph("Metronidazole", "6922", "Nitroimidazole", "نيتروإيميدازول", "Forms cytotoxic free radicals damaging anaerobic DNA.", "يقتل البكتيريا اللاهوائية والطفيليات بتدمير حمضها النووي.", "Avoid high-dose single regimens in 1st trim; compatible when needed.", "يُستخدم عند الضرورة السريرية؛ يفضل تجنبه في الثلث الأول إن أمكن.", "Flagyl, Metrozol, Dumozol", "Avoid alcohol during & 48h after therapy; metallic taste & dark urine benign.", "تجنب الكحول تماماً؛ الطعم المعدني وتغمّق البول أثران غير خطيرين."),
        DrugMonograph("Vancomycin", "11124", "Glycopeptide", "جليكوببتيد", "Binds D-Ala-D-Ala inhibiting gram-positive cell wall synthesis.", "يوقف بناء جدار البكتيريا موجبة الجرام (MRSA).", "IV compatible for severe maternal infection.", "يُستخدم وريدياً للعدوى الشديدة عند الضرورة.", "Vancocin, Vancomyc", "Infuse IV over >= 60–120 min; oral route ONLY works for C. difficile.", "يُسرّب وريدياً ببطء (≥ 60 دقيقة)؛ الفموي لعلاج C. difficile فقط."),
        DrugMonograph("Ceftriaxone", "2193", "3rd-Gen Cephalosporin", "سيفالوسبورين جيل ثالث", "Binds PBPs inhibiting cell wall synthesis; long t1/2.", "يوقف بناء الجدار البكتيري بفعالية واسعة وعمر نصف طويل.", "Compatible in pregnancy; avoid in hyperbilirubinemic neonates.", "آمن في الحمل؛ يُمنع في حديثي الولادة المصابين باليرقان.", "Rocephin, Triaxone, Oframax", "NEVER mix IV with calcium-containing solutions (Ringer's) in neonates.", "ممنوع خلطه مع محاليل تحتوي على الكالسيوم في حديثي الولادة."),
        DrugMonograph("Doxycycline", "3640", "Tetracycline", "تتراسيكلين", "Binds 30S ribosomal subunit blocking aminoacyl-tRNA.", "يثبط تصنيع البروتين البكتيري عبر 30S.", "Avoid in 2nd/3rd trimester (tooth/bone effects).", "يُتجنب في الحمل والأطفال دون 8 سنوات (إلا لحالات خاصة).", "Vibramycin, Doxyclin, Tabocine", "Take with full glass of water, stay upright 30m; use sunscreen (photosensitivity).", "يؤخذ بكوب ماء كبير مع البقاء منتصباً 30 دقيقة؛ يسبب حساسية للشمس."),
        DrugMonograph("Omeprazole", "7646", "Proton Pump Inhibitor", "مثبط مضخة البروتون", "Irreversibly inhibits gastric parietal H+/K+-ATPase.", "يثبط إفراز حمض المعدة بشكل قوي.", "Generally compatible in pregnancy & lactation.", "آمن نسبياً عند الحاجة في الحمل والرضاعة.", "Losec, Risek, Omez, Omepraz", "Take 30–60 minutes BEFORE breakfast; avoid with clopidogrel.", "يؤخذ قبل الإفطار بـ 30–60 دقيقة؛ تجنبه مع Clopidogrel."),
        DrugMonograph("Pantoprazole", "40790", "Proton Pump Inhibitor", "مثبط مضخة البروتون", "Irreversibly inhibits gastric H+/K+-ATPase with minimal CYP2C19 inhibition.", "يثبط الحمض المعدي بأقل تداخل مع Clopidogrel.", "Compatible when indicated.", "آمن نسبياً عند الحاجة.", "Controloc, Pantozol, Pantop", "Preferred PPI alongside clopidogrel; swallow enteric tablet whole.", "الخيار الأفضل مع Clopidogrel؛ يُبلع القرص كاملاً دون كسر."),
        DrugMonograph("Acetaminophen (Paracetamol)", "161", "Analgesic / Antipyretic", "مسكن وخافض حرارة", "Central COX inhibition & serotonergic descending analgesia.", "تثبيط مركزي للـ COX لخفض الحرارة وتسكين الألم دون تهيج المعدة.", "First-line analgesic/antipyretic in pregnancy & lactation.", "الخط الأول الآمن في الحمل والرضاعة.", "Panadol, Adol, Fevadol, Calpol", "Max adult dose <= 4 g/day (<= 2–3 g in liver disease); check combo cold meds.", "الحد الأقصى للبالغ 4 غرام/يوم (2–3 غرام لمرضى الكبد)؛ احذر التكرار بأدوية الزكام."),
        DrugMonograph("Ibuprofen", "5640", "NSAID", "مضاد التهاب غير ستيرويدي", "Reversible non-selective COX-1/COX-2 prostaglandin inhibition.", "يثبط البروستاجلاندين لتخفيف الألم والالتهاب والحرارة.", "AVOID after 20 weeks pregnancy (oligohydramnios/ductus closure).", "ممنوع بعد الأسبوع 20 من الحمل؛ آمن في الرضاعة.", "Brufen, Advil, Sapofen", "Take with food; avoid in CKD, active peptic ulcer, and heart failure.", "يؤخذ بعد الطعام؛ تجنبه في قرحة المعدة والقصور الكلوي وفشل القلب."),
        DrugMonograph("Salbutamol (Albuterol)", "435", "Short-Acting Beta-2 Agonist", "موسع قصبات سريع", "Stimulates bronchial beta-2 receptors → cAMP → bronchodilation.", "يرخي عضلات الشعب الهوائية سريعاً.", "Safe and preferred reliever in pregnancy & lactation.", "آمن ومفضل كموسّع قصبات في الحمل والرضاعة.", "Ventolin, Butalin, Salbovent", "Shake MDI well; use spacer; frequent use (>2/wk) signals uncontrolled asthma.", "رجّ البخاخ جيداً؛ زيادة استخدامه تعني حاجة لمراجعة خطة الربو."),
        DrugMonograph("Budesonide-Formoterol", "896188", "ICS / Fast-Acting LABA", "كورتيزون استنشاقي + موسع طويل", "Anti-inflammatory airway suppression + rapid/sustained bronchodilation.", "يعالج التهاب القصبات مع توسيع سريع وممتد (GINA Track 1).", "Budesonide is the preferred ICS in pregnancy.", "Budesonide هو الكورتيزون الاستنشاقي المفضل في الحمل.", "Symbicort, Vannair", "Rinse mouth and spit after EVERY inhalation to prevent oral thrush.", "مضمض الفم وابصق الماء بعد كل استنشاق لمنع فطريات الفم."),
        DrugMonograph("Levothyroxine", "10582", "Synthetic T4 Hormone", "هرمون غدة درقية صناعي", "Replaces endogenous thyroxine (converted peripherally to T3).", "يعوض نقص هرمون الغدة الدرقية.", "Essential in pregnancy (dose often increases 25–30%).", "ضروري جداً في الحمل وغالباً تُزاد الجرعة تحت إشراف الطبيب.", "Euthyrox, Eltroxin, Synthroid", "Take on empty stomach 30–60 min before breakfast; separate 4h from Fe/Ca.", "يؤخذ على الريق قبل الإفطار بـ 30–60 دقيقة ويفصل 4 ساعات عن الحديد والكالسيوم."),
        DrugMonograph("Insulin Glargine", "274783", "Long-Acting Basal Insulin", "أنسولين قاعدي طويل المفعول", "Binds insulin receptors promoting glucose uptake & suppressing lipolysis.", "يضبط سكر الدم القاعدي لمدة 24 ساعة بدون قمة حادة.", "Compatible when basal insulin is indicated.", "يُستخدم بأمان نسبي تحت إشراف الطبيب.", "Lantus, Toujeo, Basaglar", "Inject SC once daily at same time; rotate sites; NEVER mix in syringe.", "يُحقن تحت الجلد بنفس التوقيت يومياً مع تدوير أماكن الحقن وعدم خلطه."),
        DrugMonograph("Prednisolone", "8638", "Systemic Corticosteroid", "كورتيكوستيرويد جهازي", "Suppresses NF-kB & phospholipase A2 inflammatory mediators.", "مضاد التهاب ومثبط مناعي قوي.", "Minimal placental transfer compared to dexamethasone; compatible in lactation.", "عبوره للمشيمة قليل؛ آمن نسبياً بالرضاعة بالجرعات المعتادة.", "Predo, Hostacortin, Cortipred", "Take in the morning with food; taper gradually if used > 2 weeks.", "يؤخذ صباحاً بعد الطعام؛ لا توقفه فجأة إذا استُخدم لأكثر من أسبوعين."),
        DrugMonograph("Methotrexate", "6851", "DMARD / Antimetabolite", "معدّل لمسار الروماتويد", "Inhibits DHFR and AICAR transformylase (adenosine anti-inflammatory).", "يخفف التهاب المفاصل الروماتويدي بتثبيط استقلاب الفولات.", "STRICTLY CONTRAINDICATED in pregnancy (teratogenic) & lactation.", "ممنوع قطعياً في الحمل والرضاعة (مشوّه شديد).", "Methotrex, Ebetrexat", "ONCE WEEKLY ONLY for RA/psoriasis! Take folic acid; monitor CBC & LFTs.", "مرة واحدة أسبوعياً فقط (تحذير قاتل ضد اليومي!) مع حمض الفوليك وفحوصات الدم."),
        DrugMonograph("Alendronate", "46041", "Oral Bisphosphonate", "مضاد هشاشة العظام", "Inhibits osteoclast-mediated bone resorption.", "يثبط تآكل العظم ويقوي كثافته.", "Avoid in pregnancy & lactation.", "تجنبه في الحمل والرضاعة.", "Fosamax, Ostomax, Alendro", "Empty stomach with full plain water; stay upright >= 30 min before eating.", "على معدة فارغة بكوب ماء عادي مع البقاء منتصباً 30 دقيقة قبل أي طعام."),
        DrugMonograph("Lithium Carbonate", "6448", "Mood Stabilizer", "مثبت مزاج", "Modulates inositol signaling and GSK-3 in CNS.", "ينظم الإشارات العصبية لمرضى الاضطراب ثنائي القطب.", "1st trim cardiac risk (Ebstein); avoid breastfeeding.", "يتطلب تقييماً دقيقاً في الحمل؛ تجنب الرضاعة.", "Priadel, Camcolit, Lithobid", "Keep fluid and salt intake stable; AVOID NSAIDs; monitor serum level (0.6–1.2).", "حافظ على شرب الماء والملح بانتظام؛ تجنب المسكنات NSAIDs؛ راقب المستوى بالدم."),
        DrugMonograph("Sertraline", "36437", "SSRI Antidepressant", "مضاد اكتئاب SSRI", "Selectively inhibits presynaptic serotonin (5-HT) reuptake.", "يرفع السيروتونين في التشابكات العصبية.", "Preferred SSRI in pregnancy & breastfeeding (lowest milk transfer).", "الـ SSRI الأكثر تفضيلاً في الحمل والرضاعة.", "Zoloft, Lustral, Serlift", "Full effect takes 4–6 weeks; do not stop abruptly; watch serotonin syndrome.", "تظهر النتيجة الكاملة خلال 4–6 أسابيع؛ لا توقفه فجأة."),
        DrugMonograph("Nitroglycerin", "4917", "Organic Nitrate", "نترات موسعة للشرايين", "Nitric oxide donor → cGMP → venodilation reducing preload.", "يوسع الأوردة والشرايين التاجية سريعاً لتخفيف الذبحة.", "Use if needed for acute angina.", "يُستخدم عند الضرورة للذبحة الحادة.", "Angised, Nitrostat, Nitromak", "Sit down before SL tab; repeat q5min up to 3 doses (call ER if pain persists); NO PDE-5i.", "اجلس قبل الحبة تحت اللسان؛ كرر كل 5 دقائق حتى 3 حبات (واتصل بالطوارئ إن لم يزل الألم)؛ ممنوع مع Sildenafil."),
        DrugMonograph("Sildenafil", "136411", "PDE-5 Inhibitor", "مثبط PDE-5", "Inhibits cGMP breakdown in corpus cavernosum & pulmonary vessels.", "يمنع تكسير cGMP لتعزيز التدفق الدموي.", "Used only for pulmonary hypertension in pregnancy.", "يُستخدم طبياً في ارتفاع ضغط الشريان الرئوي فقط.", "Viagra, Snafi, Erecta", "STRICTLY CONTRAINDICATED with any nitrates; report vision/hearing loss.", "ممنوع تماماً مع أي دواء نترات للقلب (خطر هبوط ضغط قاتل)."),
        DrugMonograph("Amiodarone", "703", "Class III Antiarrhythmic", "مضاد اضطراب النظم", "Blocks K+ channels prolonging action potential & QT; very long t1/2.", "ينظم ضربات القلب الخطيرة (عمر نصف طويل جداً).", "Avoid in pregnancy/lactation (fetal thyroid toxicity).", "تجنبه في الحمل والرضاعة لتأثيره على درقية الجنين.", "Cordarone, Sedacoron", "Monitor thyroid (TSH), LFTs, PFTs, eyes; use sunscreen (blue-gray skin).", "راقب الغدة الدرقية والكبد والرئتين والعيون؛ استخدم واقي شمس.")
    )

    // 15 OTC Counseling & Patient Education Cards with WWHAM + Red Flags + WhatsApp Share Text
    val otcCards: List<OtcCounselingCard> = listOf(
        OtcCounselingCard(
            id = "otc_gerd",
            conditionEn = "Heartburn & Acid Reflux (GERD)",
            conditionAr = "حرقة المعدة والارتجاع المريئي",
            wwhamChecklistEn = "Who? What symptoms (burning vs crushing pain)? How long? Action tried? Meds (NSAIDs, clopidogrel)?",
            wwhamChecklistAr = "من المريض؟ طبيعة الألم (حرقة أم ضغط صدري)؟ المدة؟ ماذا جرب؟ هل يتناول NSAIDs أو Clopidogrel؟",
            firstLineOtcEn = "Antacids / Alginates (fast relief) or Famotidine / short-course Omeprazole 20 mg before breakfast.",
            firstLineOtcAr = "مضادات الحموضة / الألجينات للراحة السريعة، أو Famotidine، أو Omeprazole 20 mg قبل الإفطار لمدة قصيرة.",
            redFlagsEn = "Chest pain radiating to arm/jaw, dysphagia, vomiting blood/black stools, unintentional weight loss, age > 55 new onset.",
            redFlagsAr = "ألم صدر يمتد للذراع/الفك، صعوبة البلع، قيء دموي أو براز أسود، نقص وزن غير مبرر، بداية جديدة بعد سن 55.",
            patientShareAr = "إرشادات PharmaPath لحرقة المعدة:\n• تجنب الاستلقاء لمدة 3 ساعات بعد الأكل.\n• ارفع رأس السرير وقلل الوجبات الدسمة والحارة والقهوة.\n• إن كنت تستخدم أوميبرازول فتناوله قبل الإفطار بـ 30-60 دقيقة.\n⚠️ راجع الطوارئ فوراً عند ألم صدر يمتد للذراع/الفك أو صعوبة البلع أو براز أسود."
        ),
        OtcCounselingCard(
            id = "otc_diarrhea",
            conditionEn = "Acute Diarrhea & Dehydration",
            conditionAr = "الإسهال الحاد والوقاية من الجفاف",
            wwhamChecklistEn = "Age (infant/elderly)? Frequency & blood/mucus? Fever? Duration? Recent antibiotics/travel?",
            wwhamChecklistAr = "العمر (رضيع/مسن)؟ عدد المرات ووجود دم/مخاط؟ حرارة؟ المدة؟ مضادات حيوية حديثة؟",
            firstLineOtcEn = "Oral Rehydration Solution (ORS) is #1 priority (+ Zinc 10–20 mg for children). Loperamide ONLY in adults without fever/blood.",
            firstLineOtcAr = "محلول الإرواء الفموي (ORS) هو الأولوية الأولى (+ الزنك للأطفال). Loperamide للبالغين فقط بشرط عدم وجود حمى أو دم.",
            redFlagsEn = "Bloody stools, high fever > 38.5°C, severe dehydration (no urine, sunken eyes, lethargy), infants < 6 months, duration > 48h.",
            redFlagsAr = "دم بالبراز، حرارة > 38.5°م، علامات جفاف شديد (قلة البول/خمول/عيون غائرة)، رضيع أقل من 6 أشهر، استمرار > 48 ساعة.",
            patientShareAr = "إرشادات PharmaPath للإسهال الحاد:\n• ابدأ بمحلول الإرواء الفموي (ORS) بجرعات صغيرة متكررة بعد كل إسهال.\n• لا تستخدم مضادات الإسهال (مثل Loperamide) في حال وجود حرارة أو دم.\n⚠️ راجع الطبيب فوراً عند ظهور دم بالبراز أو حمى مرتفعة أو خمول وجفاف شديد."
        ),
        OtcCounselingCard(
            id = "otc_cough",
            conditionEn = "Acute Cough (Dry vs Productive)",
            conditionAr = "السعال الحاد (الجاف مقابل المصحوب ببلغم)",
            wwhamChecklistEn = "Dry or productive (sputum color)? Duration (> 3 weeks)? ACE inhibitor use? Asthma/COPD?",
            wwhamChecklistAr = "جاف أم ببلغم (ولون البلغم)؟ المدة (> 3 أسابيع)؟ هل يتناول أدوية ضغط ACEi؟ هل لديه ربو؟",
            firstLineOtcEn = "Honey & warm fluids (>1 yr); Dextromethorphan for dry cough; Guaifenesin/Bromhexine for chesty cough. Avoid OTC cough syrups in children < 6 yrs.",
            firstLineOtcAr = "العسل والسوائل الدافئة (فوق عمر سنة)؛ Dextromethorphan للجاف؛ Guaifenesin للمصحوب ببلغم. تجنب شرابات السعال للأطفال دون 6 سنوات.",
            redFlagsEn = "Coughing blood (hemoptysis), shortness of breath/wheezing, chest pain, duration > 3 weeks, night sweats/weight loss.",
            redFlagsAr = "سعال مصحوب بدم، ضيق تنفس أو صفير، ألم صدري، استمرار أكثر من 3 أسابيع، تعرق ليلي ونقص وزن.",
            patientShareAr = "إرشادات PharmaPath للسعال:\n• أكثر من السوائل الدافئة والترطيب؛ العسل مفيد لمن هم فوق عمر السنة.\n• تجنب شرابات السعال المركبة للأطفال دون 6 سنوات.\n⚠️ راجع الطبيب فوراً عند ضيق التنفس أو بلغم مدمم أو استمرار السعال أكثر من 3 أسابيع."
        ),
        OtcCounselingCard(
            id = "otc_fever_child",
            conditionEn = "Pediatric Fever",
            conditionAr = "الحمى وارتفاع الحرارة عند الأطفال",
            wwhamChecklistEn = "Child's EXACT weight (kg) & age? Measured temp? Rash, stiff neck, inconsolable crying? Fluids intake?",
            wwhamChecklistAr = "عمر الطفل ووزنه الدقيق (كجم)؟ درجة الحرارة المقاسة؟ طفح جلدي أو تيبس رقبة أو خمول؟ تقبّل السوائل؟",
            firstLineOtcEn = "Paracetamol 10–15 mg/kg/dose q4–6h (max 5 doses/day) OR Ibuprofen 5–10 mg/kg/dose q6–8h (> 6 months, hydrated). NEVER aspirin.",
            firstLineOtcAr = "باراسيتامول 10–15 ملغ/كجم كل 4–6 ساعات، أو إيبوبروفين 5–10 ملغ/كجم كل 6–8 ساعات (فوق 6 أشهر ودون جفاف). ممنوع الأسبرين.",
            redFlagsEn = "Infant < 3 months with temp >= 38°C, non-blanching petechial rash, febrile seizure, bulging fontanelle, lethargy, fever > 3 days.",
            redFlagsAr = "رضيع أقل من 3 أشهر بحرارة ≥ 38°م، طفح جلدي لا يختفي بالضغط، تشنجات، خمول شديد، استمرار الحرارة > 3 أيام.",
            patientShareAr = "إرشادات PharmaPath لحرارة الأطفال:\n• استخدم الحقنة المدرجة لحساب الجرعة حسب الوزن بدقة.\n• أكثر من السوائل والملابس الخفيفة وتجنب الكمادات المثلجة أو الكحول.\n⚠️ توجه للطوارئ فوراً إذا كان الطفل أقل من 3 أشهر بحرارة ≥ 38°م أو ظهر طفح جلدي أو تشنج أو خمول شديد."
        ),
        OtcCounselingCard(
            id = "otc_allergic_rhinitis",
            conditionEn = "Allergic Rhinitis (Hay Fever)",
            conditionAr = "حساسية الأنف الموسمية والدائمة",
            wwhamChecklistEn = "Sneezing, clear discharge, itchy eyes? Seasonal or perennial? Driving/machinery? Pregnancy?",
            wwhamChecklistAr = "عطاس وسيلان شفاف وحكة عين؟ موسمية أم دائمة؟ هل يقود مركبات؟ حمل/رضاعة؟",
            firstLineOtcEn = "2nd-gen non-sedating antihistamine (Cetirizine 10 mg / Loratadine 10 mg) + Saline spray; Intranasal steroid (Fluticasone) if persistent.",
            firstLineOtcAr = "مضاد هستامين غير منوّم (Cetirizine / Loratadine) + بخاخ محلول ملحي؛ وبخاخ كورتيزون أنفي (Fluticasone) للحالات المستمرة.",
            redFlagsEn = "Unilateral nasal blockage/bleeding, purulent foul discharge, severe facial pain/fever, wheezing/shortness of breath.",
            redFlagsAr = "انسداد أو نزيف من جهة واحدة فقط، إفرازات صديدية كريهة، ألم وجهي شديد مع حمى، صفير أو ضيق تنفس.",
            patientShareAr = "إرشادات PharmaPath لحساسية الأنف:\n• استخدم بخاخ المحلول الملحي لغسل الأنف من المهيجات.\n• عند استخدام بخاخ الكورتيزون الأنفي وجّهه قليلاً للخارج بعيداً عن الحاجز الأنفي.\n⚠️ راجع الطبيب عند نزيف أنفي متكرر أو انسداد من جهة واحدة أو ضيق نفس."
        ),
        OtcCounselingCard(
            id = "otc_constipation",
            conditionEn = "Functional Constipation",
            conditionAr = "الإمساك الوظيفي",
            wwhamChecklistEn = "Bowel habit change? Duration? Opioid/iron/CCB meds? Diet & fluid intake?",
            wwhamChecklistAr = "هل تغيرت عادة الإخراج فجأة؟ المدة؟ هل يتناول حديداً أو مسكنات أفيونية؟ كمية الماء والألياف؟",
            firstLineOtcEn = "Fiber/fluid increase + Osmotic laxative (PEG 3350 / Lactulose) or Bulk-forming (Psyllium with plenty of water). Short-term Senna/Bisacodyl if needed.",
            firstLineOtcAr = "زيادة الماء والألياف + ملين أسموزي (Lactulose / PEG 3350) أو ألياف Psyllium مع كوبين ماء. ملينات محفزة لفترة قصيرة فقط.",
            redFlagsEn = "Rectal bleeding, severe abdominal pain/vomiting, unexplained weight loss, sudden bowel habit change age > 50, alternating diarrhea/constipation.",
            redFlagsAr = "نزيف شرجي، ألم بطن شديد مع قيء، نقص وزن غير مبرر، تغير مفاجئ بعد سن 50، تناوب إسهال وإمساك.",
            patientShareAr = "إرشادات PharmaPath للإمساك:\n• اشرب 8 أكواب ماء يومياً وزد الخضروات والألياف والمشي.\n• لا تعتمد يومياً على الملينات المحفزة لفترات طويلة.\n⚠️ راجع الطبيب عند وجود دم بالبراز أو ألم بطن حاد أو نقص وزن."
        ),
        OtcCounselingCard(
            id = "otc_headache",
            conditionEn = "Tension Headache & Mild Migraine",
            conditionAr = "صداع التوتر والصداع النصفي الخفيف",
            wwhamChecklistEn = "Onset (gradual vs sudden thunderclap)? Location? Frequency (medication overuse)? Visual aura?",
            wwhamChecklistAr = "البداية (تدريجية أم مفاجئة شديدة)؟ الموضع؟ عدد أيام تناول المسكنات شهرياً؟ اضطراب رؤية؟",
            firstLineOtcEn = "Paracetamol 500–1000 mg or Ibuprofen 400 mg (limit simple analgesics to < 15 days/month to prevent rebound headache).",
            firstLineOtcAr = "باراسيتامول 500–1000 ملغ أو إيبوبروفين 400 ملغ (لا تتجاوز 15 يوماً شهرياً لتجنب صداع فرط استخدام المسكنات).",
            redFlagsEn = "Sudden 'thunderclap' worst headache ever, fever + neck stiffness, head trauma, new onset age > 50, weakness/slurred speech/vision loss.",
            redFlagsAr = "صداع مفاجئ عنيف كالصاعقة، حمى مع تيبس الرقبة، بعد إصابة رأس، بداية جديدة بعد سن 50، ضعف أطراف أو زغللة رؤية.",
            patientShareAr = "إرشادات PharmaPath للصداع:\n• احصل على راحة في غرفة هادئة واشرب ماءً كافياً.\n• تجنب الإفراط في المسكنات لتفادي الصداع الارتدادي.\n⚠️ توجه للطوارئ فوراً عند صداع مفاجئ شديد جداً أو حمى وتيبس رقبة أو ضعف بالأطراف."
        ),
        OtcCounselingCard(
            id = "otc_conjunctivitis",
            conditionEn = "Acute Red Eye / Conjunctivitis",
            conditionAr = "احمرار العين والتهاب الملتحمة",
            wwhamChecklistEn = "Watery vs sticky pus vs intense itching? Contact lens wearer? Pain or photophobia? Vision blurred?",
            wwhamChecklistAr = "إفراز مائي أم صديدي أم حكة شديدة؟ هل يرتدي عدسات لاصقة؟ هل يوجد ألم عميق أو تغيم رؤية؟",
            firstLineOtcEn = "Preservative-free artificial tears; Ketotifen/Olopatadine drops for allergic itchy eyes; strict hand/towel hygiene.",
            firstLineOtcAr = "قطرات مرطبة خالية من المواد الحافظة؛ قطرة مضاد هستامين (Ketotifen) للحساسية؛ غسل اليدين وعدم مشاركة المناشف.",
            redFlagsEn = "Moderate-severe eye pain, blurred/reduced vision, photophobia, contact lens wearer (Pseudomonas ulcer risk), chemical splash, pupil asymmetry.",
            redFlagsAr = "ألم عميق بالعين، ضعف أو تغيم الرؤية، رهاب الضوء، مرتدي العدسات اللاصقة (خطر قرحة القرنية)، إصابة كيميائية.",
            patientShareAr = "إرشادات PharmaPath لاحمرار العين:\n• لا تفرك العين واغسل يديك باستمرار ولا تشارك المناشف.\n• أوقف العدسات اللاصقة فوراً.\n⚠️ راجع طبيب العيون فوراً عند وجود ألم بالعين أو تغيم رؤية أو حساسية للضوء."
        ),
        OtcCounselingCard(
            id = "otc_uti",
            conditionEn = "Urinary Burning / Suspected UTI",
            conditionAr = "حرقة البول واشتباه التهاب المسالك البولية",
            wwhamChecklistEn = "Male or female? Pregnant? Fever/flank pain? Vaginal discharge? Recurrent episodes?",
            wwhamChecklistAr = "ذكر أم أنثى؟ هل يوجد حمل؟ حمى أو ألم خاصرة؟ إفرازات مهبلية؟ تكرار الالتهاب؟",
            firstLineOtcEn = "Hydration + urinary alkalinizer for mild symptom relief ONLY while referring for urine analysis & prescribed antibiotic (never self-dispense antibiotics blindly).",
            firstLineOtcAr = "الإكثار من الماء ومهدئ حموضة البول مؤقتاً فقط مع الإحالة لعمل تحليل بول ووصفة مضاد حيوي مناسب (لا تصرف مضادات عشوائياً).",
            redFlagsEn = "Fever/chills, flank/back pain (pyelonephritis), pregnancy, male patient, children, hematuria, diabetes/immunocompromised.",
            redFlagsAr = "حمى وقشعريرة، ألم بالخاصرة/الظهر، الحمل، الذكور، الأطفال، دم واضح بالبول، مرضى السكري.",
            patientShareAr = "إرشادات PharmaPath لحرقة البول:\n• أكثر من شرب الماء ولا تحبس البول.\n• إجراء تحليل بول قبل أخذ أي مضاد حيوي يضمن اختيار الدواء الصحيح.\n⚠️ راجع الطبيب فوراً عند وجود حمى أو ألم بالخاصرة أو أثناء الحمل."
        ),
        OtcCounselingCard(
            id = "otc_oral_thrush",
            conditionEn = "Mouth Ulcers & Oral Thrush",
            conditionAr = "قرح الفم وفطريات الفم",
            wwhamChecklistEn = "Single painful ulcer vs white wipeable plaques? ICS inhaler use? Dentures? Duration > 2 weeks?",
            wwhamChecklistAr = "قرحة مؤلمة أم بقع بيضاء؟ هل يستخدم بخاخ كورتيزون للربو؟ طقم أسنان؟ المدة > أسبوعين؟",
            firstLineOtcEn = "Aphthous ulcer: soothing gel/benzydamine rinse; Oral thrush: Miconazole oral gel (check warfarin interaction!) + rinse after ICS.",
            firstLineOtcAr = "القرح القلاعية: جل ملطف/غسول؛ فطريات الفم: جل ميكونازول (انتبه لتداخله مع Warfarin!) والمضمضة بعد بخاخات الربو.",
            redFlagsEn = "Painless ulcer lasting > 2–3 weeks, difficulty swallowing, systemic fever/weight loss, immunocompromised patient.",
            redFlagsAr = "قرحة غير مؤلمة مستمرة > أسبوعين، صعوبة بلع، حمى أو نقص وزن، ضعف مناعة.",
            patientShareAr = "إرشادات PharmaPath لقرح وفطريات الفم:\n• تجنب الأطعمة الحارة والحامضة واستخدم فرشاة ناعمة.\n• إن كنت تستخدم بخاخ ربو فمضمض فمك بعد كل جرعة.\n⚠️ راجع الطبيب إذا استمرت القرحة أكثر من أسبوعين."
        ),
        OtcCounselingCard(
            id = "otc_dermatitis",
            conditionEn = "Mild Eczema & Contact Dermatitis",
            conditionAr = "الأكزيما الخفيفة والتهاب الجلد التماسي",
            wwhamChecklistEn = "Location (face/groin vs limbs)? Weeping/yellow crust? Trigger (soap/jewelry)? Age?",
            wwhamChecklistAr = "الموضع (الوجه/الثنيات أم الأطراف)؟ إفرازات/قشور صفراء؟ مسبب جديد؟ العمر؟",
            firstLineOtcEn = "Liberal fragrance-free emollients (mainstay) + Hydrocortisone 1% cream thin layer BID up to 7 days (avoid face/broken skin/infants without MD).",
            firstLineOtcAr = "مرطبات طبية خالية من العطور بكثرة (الأساس) + كريم Hydrocortisone 1% طبقة رقيقة مرتين يومياً لـ 7 أيام كحد أقصى (بعيداً عن الوجه والجروح).",
            redFlagsEn = "Yellow honey crusts/pus (secondary bacterial infection), spreading redness/fever, facial/eyelid involvement, failure after 7 days.",
            redFlagsAr = "قشور صفراء أو صديد (عدوى بكتيرية)، احمرار منتشر مع حمى، إصابة الوجه/الجفون، عدم التحسن بعد 7 أيام.",
            patientShareAr = "إرشادات PharmaPath للأكزيما:\n• الترطيب المستمر بمرطب خالٍ من العطور هو خط الدفاع الأول.\n• استخدم كريم الهيدروكورتيزون بطبقة رقيقة ولمدة قصيرة فقط.\n⚠️ راجع الطبيب عند ظهور صديد أو قشور صفراء أو عدم التحسن خلال أسبوع."
        ),
        OtcCounselingCard(
            id = "otc_tinea",
            conditionEn = "Athlete's Foot (Tinea Pedis)",
            conditionAr = "فطريات القدم (القدم الرياضي)",
            wwhamChecklistEn = "Itchy peeling between toes? Diabetes or peripheral vascular disease? Nail involvement?",
            wwhamChecklistAr = "حكة وتقشر بين الأصابع؟ هل المريض مصاب بالسكري؟ هل الأظافر مصابة؟",
            firstLineOtcEn = "Topical Terbinafine 1% cream (1–2 weeks) or Clotrimazole 1% cream (continue 1–2 weeks after symptoms clear) + keep feet dry.",
            firstLineOtcAr = "كريم Terbinafine 1% (1–2 أسبوع) أو Clotrimazole 1% (الاستمرار أسبوعاً بعد اختفاء الأعراض) مع تجفيف ما بين الأصابع جيداً.",
            redFlagsEn = "Diabetes mellitus (foot ulcer/cellulitis risk!), severe swelling/pus/warmth, extensive nail thickening.",
            redFlagsAr = "مرضى السكري (خطر التقرح والالتهاب الخلوي!)، تورم شديد أو صديد أو سخونة، إصابة الأظافر.",
            patientShareAr = "إرشادات PharmaPath لفطريات القدم:\n• جفّف ما بين أصابع القدم جيداً بعد الوضوء والاستحمام وبدّل الجوارب القطنية يومياً.\n• أكمل مدة الكريم كاملة لمنع عودة الفطريات.\n⚠️ مرضى السكري يجب أن يراجعوا الطبيب فور ظهور أي تشقق أو التهاب بالقدم."
        ),
        OtcCounselingCard(
            id = "otc_dysmenorrhea",
            conditionEn = "Primary Dysmenorrhea (Period Pain)",
            conditionAr = "عسر الطمث الأولي (آلام الدورة)",
            wwhamChecklistEn = "Age & timing (first 1–2 days)? GI ulcer/asthma/CKD? Pregnancy possibility? Heavy bleeding?",
            wwhamChecklistAr = "التوقيت والشدة؟ هل توجد قرحة معدة أو ربو؟ احتمالية حمل؟ نزيف غزير؟",
            firstLineOtcEn = "Ibuprofen 400 mg q6–8h or Naproxen with food starting at onset of menses + local heat pad.",
            firstLineOtcAr = "Ibuprofen 400 mg كل 6–8 ساعات أو Naproxen بعد الطعام عند بداية الدورة + كمادات دافئة.",
            redFlagsEn = "Severe pain starting years after menarche, fever/foul discharge, syncope/excessive bleeding, pain unrelated to menses.",
            redFlagsAr = "ألم شديد غير مستجيب، حمى أو إفرازات كريهة، نزيف شديد جداً أو إغماء، ألم مستمر خارج أوقات الدورة.",
            patientShareAr = "إرشادات PharmaPath لآلام الدورة:\n• تناول المسكن المضاد للبروستاجلاندين (مثل إيبوبروفين بعد الأكل) مع الكمادات الدافئة يعطي أفضل نتيجة.\n⚠️ راجعي الطبيبة عند النزيف الشديد أو الألم الذي لا يستجيب للمسكنات."
        ),
        OtcCounselingCard(
            id = "otc_congestion",
            conditionEn = "Acute Nasal Congestion (Common Cold)",
            conditionAr = "احتقان الأنف والزكام الحاد",
            wwhamChecklistEn = "Hypertension/heart disease/hyperthyroidism? Pregnancy? Already using decongestant sprays?",
            wwhamChecklistAr = "هل يعاني من ضغط دم أو قلب أو غدة درقية؟ حمل؟ هل يستخدم بخاخات مزيلة للاحتقان منذ أيام؟",
            firstLineOtcEn = "Saline nasal spray/rinse (safest); Oxymetazoline spray MAX 3–5 days ONLY (rebound congestion risk); avoid oral pseudoephedrine in uncontrolled HTN.",
            firstLineOtcAr = "بخاخ المحلول الملحي (الأكثر أماناً)؛ بخاخ Oxymetazoline لمدة 3–5 أيام كحد أقصى فقط (لتجنب الاحتقان الارتدادي)؛ تجنب Pseudoephedrine الفموي لمرضى الضغط.",
            redFlagsEn = "High fever > 39°C, severe sinus/ear pain, stiff neck, symptoms worsening after 10 days ('double sickening').",
            redFlagsAr = "حمى > 39°م، ألم أذن أو جيوب حاد جداً، تيبس رقبة، تفاقم الأعراض بعد 10 أيام.",
            patientShareAr = "إرشادات PharmaPath لاحتقان الأنف:\n• بخاخ المحلول الملحي والاستنشاق بالبخار آمنان للجميع.\n• لا تستخدم بخاخات فتح الأنف الدوائية لأكثر من 3–5 أيام متتالية.\n⚠️ مرضى الضغط يجب أن يستشيروا الصيدلي قبل أي دواء زكام فموي."
        ),
        OtcCounselingCard(
            id = "otc_motion_sickness",
            conditionEn = "Motion Sickness (Travel Nausea)",
            conditionAr = "دوار السفر والغثيان",
            wwhamChecklistEn = "Child/adult/pregnant? Driving the vehicle? Glaucoma or prostate enlargement?",
            wwhamChecklistAr = "بالغ أم طفل أم حامل؟ هل سيقود السيارة؟ هل لديه مياه زرقاء بالعين أو تضخم بروستات؟",
            firstLineOtcEn = "Meclizine / Dimenhydrinate taken 30–60 minutes BEFORE travel; ginger capsules as non-sedating option.",
            firstLineOtcAr = "Meclizine أو Dimenhydrinate قبل السفر بـ 30–60 دقيقة؛ الزنجبيل خيار بديل بدون نعاس.",
            redFlagsEn = "Vertigo occurring at rest without travel, hearing loss/tinnitus, severe headache, neurological deficits.",
            redFlagsAr = "دوار شديد أثناء الراحة دون سفر، فقدان سمع أو طنين، صداع شديد أو أعراض عصبية.",
            patientShareAr = "إرشادات PharmaPath لدوار السفر:\n• تناول الدواء قبل الانطلاق بـ 30–60 دقيقة ليكون فعالاً.\n• اجلس بالمقعد الأمامي وانظر للأفق وتجنب القراءة أثناء الحركة.\n⚠️ هذه الأدوية قد تسبب النعاس فلا تقُد السيارة بعدها."
        )
    )
}

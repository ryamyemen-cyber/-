package com.example.domain

data class DrugFamilyAtlasEntry(
    val id: String,
    val familyNameEn: String,
    val familyNameAr: String,
    val categoryAr: String,
    val prototypeDrugs: String,
    val yemenSaudiTrades: String,
    val chemicalClassAndSarAr: String,
    val chemicalClassAndSarEn: String,
    val moaAr: String,
    val moaEn: String,
    val usesAr: String,
    val dosingRenalAr: String,
    val sideEffectsContraindicationsAr: String,
    val interactionsAr: String
)

data class PharmacognosyPlantEntry(
    val id: String,
    val nameAr: String,
    val latinName: String,
    val family: String,
    val groupAr: String,
    val partUsedAr: String,
    val activeConstituents: String,
    val testOrStructureNote: String,
    val usesAndSafetyAr: String
)

data class ClinicalLabEntry(
    val id: String,
    val testNameEn: String,
    val testNameAr: String,
    val panelAr: String,
    val normalRange: String,
    val unit: String,
    val criticalHighLow: String,
    val drugsRaising: String,
    val drugsLowering: String,
    val pharmacistNoteAr: String
)

data class RxSafetyAbbreviation(
    val abbr: String,
    val intendedMeaningEn: String,
    val intendedMeaningAr: String,
    val hazardReasonAr: String,
    val safeStandard: String
)

data class LasaPairEntry(
    val id: String,
    val tallManA: String,
    val classAAr: String,
    val tallManB: String,
    val classBAr: String,
    val riskNoteAr: String
)

data class RxCaseChallenge(
    val id: String,
    val rxHeaderAr: String,
    val rxBody: String,
    val errorSummaryAr: String,
    val actionAr: String
)

data class VitaminMineralEntry(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val roleAr: String,
    val deficiencyAr: String,
    val toxicityOrInteractionAr: String
)

data class RegulatoryGuideEntry(
    val id: String,
    val regionAr: String,
    val titleAr: String,
    val detailsAr: String
)

/**
 * Comprehensive Offline Bilingual Pharmacy Atlases:
 * - Drug Families (SAR, MOA, Uses, Dosing, ADRs, Contraindications, DDI, Yemen/GCC Brands)
 * - Pharmacognosy & Phytochemistry
 * - Clinical Lab Normal Values & Drug-Lab Reader
 * - Prescription Reading, ISMP Abbreviations, LASA Tall-Man Pairs & Error Challenges
 * - Vitamins, Pregnancy & Regulatory Law Summaries (Yemen 26/2002 + Saudi SPLE)
 */
object PharmacyAtlasesData {

    val drugFamilies: List<DrugFamilyAtlasEntry> = listOf(
        DrugFamilyAtlasEntry(
            id = "fam_acei",
            familyNameEn = "ACE Inhibitors (-pril)",
            familyNameAr = "مثبطات الإنزيم المحول للأنجيوتنسين",
            categoryAr = "القلب والأوعية الدموية",
            prototypeDrugs = "Lisinopril, Enalapril, Ramipril, Captopril, Perindopril",
            yemenSaudiTrades = "Zestril®, Renitec®, Tritace®, Capoten®, Coversyl®",
            chemicalClassAndSarAr = "مشتقات ثنائية الببتيد محاكية لـ Ala-Pro؛ تحتوي مجموعة ربط بالزنك (كربوكسيل في ليزينوبريل، أو سلفهيدريل في كابتوبريل المسؤول عن الطفح وتغير التذوق). أغلبها Prodrugs إسترية عدا Captopril و Lisinopril.",
            chemicalClassAndSarEn = "Zinc-binding peptidomimetics (sulfhydryl in captopril causes rash/dysgeusia; dicarboxylate prodrugs like enalaprilat esters enhance oral bioavailability; lisinopril & captopril are active without ester hydrolysis).",
            moaAr = "تثبط إنزيم ACE فتمنع تحول Ang I إلى Ang II وتمنع تكسير البراديكينين، فتوسع الشرايين وتخفض الألدوستيرون وتحمي الكبيبات الكلوية.",
            moaEn = "Inhibit peptidyl dipeptidase (ACE), lowering Angiotensin II and aldosterone while increasing bradykinin.",
            usesAr = "ارتفاع الضغط، فشل القلب HFrEF، اعتلال الكلية السكري، ما بعد الجلطة القلبية.",
            dosingRenalAr = "تُضبط الجرعة كلوياً (خاصة إنالابريل وليزينوبريل)؛ فوسينوبريل له طرح مزدوج كبدي/كلوي.",
            sideEffectsContraindicationsAr = "سعال جاف (بسبب البراديكينين)، فرط البوتاسيوم، وذمة وعائية Angioedema (ممنوع مع Sacubitril خلال 36 ساعة). ممنوعة قطعياً بالحمل وتضيق الشريان الكلوي الثنائي.",
            interactionsAr = "NSAIDs (تقلل الفعالية وتزيد خطر الفشل الكلوي Triple Whammy)، مدرات البوتاسيوم، الليثيوم (ترفع سميته)."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_arb",
            familyNameEn = "Angiotensin II Receptor Blockers (-sartan)",
            familyNameAr = "حاصرات مستقبلات الأنجيوتنسين (ARBs)",
            categoryAr = "القلب والأوعية الدموية",
            prototypeDrugs = "Losartan, Valsartan, Irbesartan, Candesartan, Telmisartan",
            yemenSaudiTrades = "Cozaar®, Diovan®, Aprovel®, Atacand®, Micardis®",
            chemicalClassAndSarAr = "مشتقات ثنائي الفينيل-تترازول (Biphenyl-tetrazole)؛ حلقة التترازول الحمضية تحاكي كربوكسيلات Ang II. اللوزارتان يتحول في الكبد إلى EXP-3174 الأكثر فعالية.",
            chemicalClassAndSarEn = "Biphenyl-tetrazole non-peptide AT1 antagonists; tetrazole mimics C-terminal carboxylate of Ang II.",
            moaAr = "تغلق مستقبل AT1 انتقائياً دون التأثير على البراديكينين (نسبة السعال الجاف نادرة جداً).",
            moaEn = "Competitive selective AT1 receptor antagonists without inhibiting bradykinin breakdown.",
            usesAr = "الضغط، فشل القلب، حماية الكلى بالسكري، بديل ACEi عند السعال. لوزارتان يطرح حمض اليوريك (يفيد مرضى النقرس).",
            dosingRenalAr = "تلميسارتان يُطرح صفراوياً غالباً؛ تُراقب الكلى والبوتاسيوم بعد أسبوعين.",
            sideEffectsContraindicationsAr = "فرط البوتاسيوم، انخفاض ضغط الجرعة الأولى؛ ممنوعة تماماً بالحمل وتضيق الشريان الكلوي الثنائي.",
            interactionsAr = "الليثيوم، مكملات البوتاسيوم، مثبطات ACE (يُمنع الجمع الروتيني)."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_bb",
            familyNameEn = "Beta-Blockers (-olol)",
            familyNameAr = "حاصرات مستقبلات بيتا",
            categoryAr = "القلب والأوعية الدموية",
            prototypeDrugs = "Bisoprolol, Metoprolol, Carvedilol, Nebivolol, Propranolol, Atenolol",
            yemenSaudiTrades = "Concor®, Betaloc®, Dilatrend®, Nebilet®, Inderal®, Tenormin®",
            chemicalClassAndSarAr = "أريل أوكسي بروبانولامين (Aryloxypropanolamine)؛ الاستبدال بوضع para على الحلقة يعطي انتقائية لبيتا-1 (أتينولول، ميتوبرولول، بيسوبرولول). الإيزومر اليساري S هو الفعال لحصر بيتا.",
            chemicalClassAndSarEn = "Aryloxypropanolamine core; para-aromatic substitution yields beta-1 selectivity; S-enantiomer carries beta-blocking potency.",
            moaAr = "تغلق مستقبلات بيتا-1 القلبية فتخفض نبض القلب وقوة الانقباض وإفراز الرينين؛ Carvedilol يغلق ألفا-1 وبيتا معاً؛ Nebivolol يحرر NO.",
            moaEn = "Antagonize beta-adrenergic receptors reducing HR, contractility, and renin secretion.",
            usesAr = "الذبحة، فشل القلب المزمن المستقر (Carvedilol, Metoprolol succinate, Bisoprolol)، اضطراب النظم، الوقاية من الشقيقة والرعاش (Propranolol).",
            dosingRenalAr = "Atenolol و Nadolol يطرحان كلوياً؛ Propranolol و Carvedilol كبدياً (عبر الدم).",
            sideEffectsContraindicationsAr = "بطء القلب، تعب، برودة أطراف، إخفاء أعراض هبوط السكر عدا التعرق. ممنوعة غير الانتقائية في الربو الحاد وحصار القلب المتقدم، ولا تُوقف فجأة.",
            interactionsAr = "Verapamil/Diltiazem (خطر حصار قلب شديد)، الكلونيدين (ارتداد ضغط عنيف عند السحب)."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_ccb",
            familyNameEn = "Calcium Channel Blockers (DHP & Non-DHP)",
            familyNameAr = "حاصرات قنوات الكالسيوم",
            categoryAr = "القلب والأوعية الدموية",
            prototypeDrugs = "Amlodipine, Nifedipine, Verapamil, Diltiazem",
            yemenSaudiTrades = "Norvasc®, Adalat®, Isoptin®, Tildiem®",
            chemicalClassAndSarAr = "ثنائي هيدروبيريدين (1,4-Dihydropyridine، تنتهي بـ -dipine، انتقائية للأوعية)، مقابل فيراباميل (فينيل ألكيل أمين) وديلتيازيم (بنزوثيازيبين) المؤثرة على القلب.",
            chemicalClassAndSarEn = "1,4-Dihydropyridines (vascular selective; C-4 ortho/meta aryl substituent critical) vs phenylalkylamines/benzothiazepines (cardiac AV-nodal depressants).",
            moaAr = "تغلق قنوات الكالسيوم L-type في العضلات الملساء الوعائية (DHP) أو عقد SA/AV (Non-DHP).",
            moaEn = "Block voltage-gated L-type Ca2+ channels causing arterial vasodilation (DHP) or AV slowing (Non-DHP).",
            usesAr = "الضغط والذبحة (Amlodipine)، ضغط الحمل (Nifedipine XR)، تسارع فوق بطيني (Verapamil/Diltiazem).",
            dosingRenalAr = "Amlodipine كبدي بعمر نصف ~40 ساعة؛ تجنب Nifedipine سريع المفعول في أزمات الضغط.",
            sideEffectsContraindicationsAr = "تورم الكاحلين وصداع وتضخم اللثة (DHP)؛ إمساك شديد وبطء قلب (Verapamil، ممنوع في HFrEF).",
            interactionsAr = "عصير الجريب فروت ومثبطات CYP3A4؛ Simvastatin لا يتجاوز 20 ملغ مع Amlodipine."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_statins",
            familyNameEn = "Statins (HMG-CoA Reductase Inhibitors)",
            familyNameAr = "الستاتينات (خافضات الكوليسترول)",
            categoryAr = "الدهون وتصلب الشرايين",
            prototypeDrugs = "Atorvastatin, Rosuvastatin, Simvastatin, Pravastatin",
            yemenSaudiTrades = "Lipitor®, Crestor®, Zocor®, Lipostat®",
            chemicalClassAndSarAr = "تشابه بنائياً حمض الهيدروكسي ميثيل غلوتاريل (الحلقة المفتوحة ثنائي هيدروكسي هيبتانويك هي الصيغة الفعالة؛ Simvastatin دواء أولي لاكتوني).",
            chemicalClassAndSarEn = "3,5-dihydroxyheptanoic acid pharmacophore mimics HMG-CoA tetrahedral intermediate; simvastatin/lovastatin require lactone hydrolysis.",
            moaAr = "تثبط إنزيم HMG-CoA Reductase بالكبد فترفع مستقبلات LDL وتخفض الكوليسترول والالتهاب الوعائي.",
            moaEn = "Competitively inhibit hepatic HMG-CoA reductase, upregulating LDL receptors.",
            usesAr = "الوقاية الأولية والثانوية من أمراض القلب والجلطات، وفرط الدهون، ومرضى السكري > 40 سنة.",
            dosingRenalAr = "Atorvastatin كبدي لا يحتاج تعديل كلوي غالباً؛ Rosuvastatin يُبدأ بجرعة منخفضة في القصور الكلوي أو شرق آسيا.",
            sideEffectsContraindicationsAr = "ألم عضلي/انحلال الربيدات (افحص CK)، ارتفاع طفيف بالسكري وإنزيمات الكبد؛ ممنوعة بالحمل والرضاعة.",
            interactionsAr = "Simvastatin/Atorvastatin تستقلب بـ CYP3A4 (تجنب Clarithromycin والجريب فروت)؛ Gemfibrozil يضاعف خطر سمية العضلات."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_penicillins",
            familyNameEn = "Penicillins & Beta-Lactamase Inhibitors",
            familyNameAr = "البنسلينات ومثبطات البيتالاكتاماز",
            categoryAr = "المضادات الحيوية",
            prototypeDrugs = "Amoxicillin, Amoxicillin/Clavulanate, Ampicillin, Piperacillin/Tazobactam, Benzathine Penicillin",
            yemenSaudiTrades = "Augmentin®, Megamox®, Julmentin®, Amoxil®, Tazocin®",
            chemicalClassAndSarAr = "حلقة بيتا-لاكتام الرباعية ملتحمة بحلقة ثيازوليدين خماسية (حمض 6-APA)؛ المجموعة الأمينية على السلسلة الجانبية توسع الطيف لسالب الجرام (Aminopenicillins) وتمنح ثباتاً حمضياً.",
            chemicalClassAndSarEn = "Strained 4-membered beta-lactam fused to 5-membered thiazolidine ring; alpha-amino group confers acid stability & Gram-negative porin entry.",
            moaAr = "ترتبط ببروتينات PBP فتمنع تشابك الببتيدوغليكان في جدار الخلية (قاتلة للبكتيريا Time-dependent).",
            moaEn = "Acylate PBPs inhibiting transpeptidation of peptidoglycan cell wall.",
            usesAr = "التهابات الجهاز التنفسي، الأذن، الأسنان، المسالك، وتغطية الزائفة (Piperacillin/Tazobactam).",
            dosingRenalAr = "تُضبط كلوياً عند CrCl < 30 mL/min؛ الأموكسيسيلين كل 8–12 ساعة مع أو بدون طعام.",
            sideEffectsContraindicationsAr = "تحسس فوري IgE (ممنوع في صدمة التآق)، إسهال، يرقان ركودي (نادر مع Clavulanate).",
            interactionsAr = "Probenecid يرفع مستواها؛ Allopurinol يزيد الطفح مع Ampicillin/Amoxicillin؛ تقلل طرح Methotrexate."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_cephalosporins",
            familyNameEn = "Cephalosporins (Generations 1–5)",
            familyNameAr = "السيفالوسبورينات (الأجيال 1–5)",
            categoryAr = "المضادات الحيوية",
            prototypeDrugs = "Cephalexin (1), Cefuroxime (2), Ceftriaxone/Cefixime (3), Cefepime (4), Ceftaroline (5)",
            yemenSaudiTrades = "Keflex®, Zinnat®, Rocephin®, Suprax®, Maxipime®",
            chemicalClassAndSarAr = "حلقة بيتا-لاكتام ملتحمة بحلقة ثنائي هيدروثيازين سداسية (7-ACA)؛ الجيل الثالث يحوي مجموعة aminothiazole-oxime تمنحه مقاومة عالية لبيتالاكتاماز وعبوراً للسائل الدماغي.",
            chemicalClassAndSarEn = "7-ACA cephem core; oxyimino-aminothiazole C-7 side chain confers beta-lactamase resistance & CNS penetration (3rd/4th gen).",
            moaAr = "قاتلة للبكتيريا عبر تثبيط تخليق جدار الخلية (PBP). الجيل الخامس Ceftaroline يغطي MRSA.",
            moaEn = "Bactericidal PBP inhibitors; spectrum shifts from Gram+ (1st) to Gram− & Pseudomonas (ceftazidime/cefepime) to MRSA (5th).",
            usesAr = "الوقاية الجراحية (Cefazolin)، التهاب السحايا والسيلان (Ceftriaxone)، قلة العدلات الحموية (Cefepime).",
            dosingRenalAr = "معظمها يتطلب تعديلاً كلوياً عدا Ceftriaxone (طرح صفراوي/كلوي مزدوج).",
            sideEffectsContraindicationsAr = "تحسس؛ Ceftriaxone يسبب ركوداً صفراوياً وممنوع خلطه بالكالسيوم في حديثي الولادة (يترسب بالرئة والكلى).",
            interactionsAr = "Cefotetan/Cefoperazone يحويان مجموعة NMTT (تفاعل ديسلفرام مع الكحول ونزيف فيتامين K)."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_macrolides",
            familyNameEn = "Macrolides (-thromycin)",
            familyNameAr = "الماكروليدات",
            categoryAr = "المضادات الحيوية",
            prototypeDrugs = "Azithromycin, Clarithromycin, Erythromycin",
            yemenSaudiTrades = "Zithromax®, Zomax®, Klacid®, Erythrocin®",
            chemicalClassAndSarAr = "حلقة لاكتون كبيرة (14 ذرة في إريثرومايسين وكلاريثرومايسين؛ 15 ذرة أزاليد في أزيثرومايسين بإضافة نيتروجين يمنع تكوين الهيمي كيتال الحمضي بالمعدة ويطيل t1/2 ~68 ساعة).",
            chemicalClassAndSarEn = "14-membered lactone vs 15-membered azalide (azithromycin nitrogen stops acid-catalyzed spiroketal inactivation).",
            moaAr = "ترتبط بالوحدة 50S الريبوسومية فتمنع انتقال الببتيد وتُوقف تصنيع البروتين البكتيري.",
            moaEn = "Reversibly bind 50S ribosomal subunit blocking translocation.",
            usesAr = "الالتهاب الرئوي اللانمطي (Mycoplasma, Chlamydia, Legionella)، جرثومة المعدة (Clarithromycin)، بديل البنسلين.",
            dosingRenalAr = "أزيثرومايسين كبدي (مرة يومياً 3–5 أيام)؛ كلاريثرومايسين يُخفض نصف الجرعة عند CrCl < 30.",
            sideEffectsContraindicationsAr = "تطاول QT (مخاطر نظمية)، غثيان، طعم معدني (Clarithromycin)، تضيق البواب عند الرضع (Erythromycin).",
            interactionsAr = "Erythromycin و Clarithromycin مثبطان قويان لـ CYP3A4 (ممنوعان مع Simvastatin)، بينما Azithromycin لا يثبط CYP450."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_fq",
            familyNameEn = "Fluoroquinolones (-floxacin)",
            familyNameAr = "الفلوروكينولونات",
            categoryAr = "المضادات الحيوية",
            prototypeDrugs = "Ciprofloxacin, Levofloxacin, Moxifloxacin, Norfloxacin",
            yemenSaudiTrades = "Ciprobay®, Tavanic®, Avelox®, Noroxin®",
            chemicalClassAndSarAr = "نواة 4-كينولون-3-كربوكسيليك أسيد مع ذرة فلور بالموضع C-6 (تعزز اختراق الخلية ومفعول DNA gyrase) وحلقة بيبرازين بـ C-7 (تغطي الزائفة).",
            chemicalClassAndSarEn = "6-fluoro-4-quinolone-3-carboxylic acid; C-3/C-4 beta-keto acid chelates Mg2+ & divalent cations; C-6 F boosts gyrase potency.",
            moaAr = "قاتلة للبكتيريا بتثبيط DNA Gyrase (Topoisomerase II) و Topoisomerase IV.",
            moaEn = "Bactericidal inhibitors of bacterial DNA gyrase & topoisomerase IV.",
            usesAr = "التهابات المسالك المعقدة والبروستاتا والزائفة (Ciprofloxacin)، التهاب الرئة (Levofloxacin/Moxifloxacin).",
            dosingRenalAr = "تُضبط كلوياً عدا Moxifloxacin (طرح كبدي؛ لا يصلح لالتهاب المسالك UTI!).",
            sideEffectsContraindicationsAr = "تحذير أسود: تمزق الأوتار (خاصة > 60 سنة أو مع الكورتيزون)، اعتلال أعصاب، تطاول QT، تفاقم الوهن العضلي، ممنوعة بالحمل وتحت 18 سنة.",
            interactionsAr = "تتمخلب مع Ca, Fe, Mg, Al, Zn (افصل بساعتين قبل أو 6 ساعات بعد)، وترفع مستوى الثيوفيلين والوارفارين (Ciprofloxacin)."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_ppi",
            familyNameEn = "Proton Pump Inhibitors (-prazole)",
            familyNameAr = "مثبطات مضخة البروتون (PPIs)",
            categoryAr = "الجهاز الهضمي",
            prototypeDrugs = "Omeprazole, Esomeprazole, Pantoprazole, Lansoprazole, Rabeprazole",
            yemenSaudiTrades = "Losec®, Nexium®, Controloc®, Lanzor®, Pariet®",
            chemicalClassAndSarAr = "بنزيميدازول-سلفوكسيد؛ أدوية أولية ضعيفة القاعدية تتجمع في القنيات الحمضية للجدار المعدي وتتحول لحمض السلفيناميد لترتبط تساهمياً بـ Cys813.",
            chemicalClassAndSarEn = "Substituted benzimidazole sulfoxides (acid-activated prodrugs forming cyclic sulfenamide that covalently binds H+/K+-ATPase).",
            moaAr = "تثبط مضخة البروتون H+/K+-ATPase نهائياً، ولذا تُؤخذ قبل الطعام لتنشيط المضخات.",
            moaEn = "Irreversibly inhibit gastric parietal H+/K+-ATPase; require active proton pumps.",
            usesAr = "الارتجاع GERD، القرحة الهضمية، ثلاثي/رباعي جرثومة المعدة، الوقاية من نزيف NSAIDs.",
            dosingRenalAr = "تؤخذ قبل وجبة الإفطار بـ 30–60 دقيقة. لا تحتاج تعديلاً كلوياً.",
            sideEffectsContraindicationsAr = "نقص المغنيسيوم، نقص B12، زيادة خطر C. difficile والكسور بالاستخدام المزمن غير المبرر.",
            interactionsAr = "Omeprazole و Esomeprazole يثبطان CYP2C19 ويضعفان Clopidogrel (يُفضل Pantoprazole أو Rabeprazole)."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_ssri",
            familyNameEn = "SSRIs (Selective Serotonin Reuptake Inhibitors)",
            familyNameAr = "مثبطات استرداد السيروتونين الانتقائية",
            categoryAr = "الجهاز العصبي والنفسي",
            prototypeDrugs = "Sertraline, Escitalopram, Fluoxetine, Paroxetine",
            yemenSaudiTrades = "Lustral®, Cipralex®, Prozac®, Seroxat®",
            chemicalClassAndSarAr = "أمينات أريلية انتقائية لـ SERT دون حصر مستقبلات المسكارين أو الهستامين بشدة (أكثر أماناً من TCAs).",
            chemicalClassAndSarEn = "Aryloxy/phenylalkylamine selective SERT inhibitors lacking TCA tricyclic cardiotoxicity.",
            moaAr = "تمنع إعادة امتصاص السيروتونين 5-HT في المشبك العصبي (يحتاج المفعول 4–6 أسابيع).",
            moaEn = "Selectively inhibit presynaptic serotonin transporter (SERT).",
            usesAr = "الاكتئاب، القلق العام، الهلع، الوسواس القهري. Sertraline المفضل للحمل/الرضاعة والمرضى القلبيين.",
            dosingRenalAr = "Fluoxetine له مستقلَب طويل جداً (~أسبوعين)؛ Paroxetine مضاد كوليني أكثر ويُتجنب بالحمل.",
            sideEffectsContraindicationsAr = "اضطراب هضمي، أرق، خلل جنسي، نقص صوديوم SIADH؛ لا تُوقف فجأة (ما عدا فلوكستين).",
            interactionsAr = "ممنوعة مع MAOIs (فصل أسبوعين — 5 أسابيع بعد Fluoxetine) لخطر متلازمة السيروتونين؛ Fluoxetine/Paroxetine يثبطان CYP2D6 (يضعفان Tamoxifen)."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_biguanide_sglt2",
            familyNameEn = "Antidiabetics: Biguanides, SGLT2i, GLP-1 & Sulfonylureas",
            familyNameAr = "خافضات السكر الفموية والقلبية الكلوية",
            categoryAr = "الغدد الصماء والسكري",
            prototypeDrugs = "Metformin, Empagliflozin, Dapagliflozin, Sitagliptin, Glimepiride, Semaglutide",
            yemenSaudiTrades = "Glucophage®, Jardiance®, Forxiga®, Januvia®, Amaryl®, Ozempic®",
            chemicalClassAndSarAr = "الميتفورمين بيغوانيد قطبي محب للماء؛ SGLT2i غليكوزيدات C-aryl مقاومة للجلوكوزيداز (حماية قلبية وكلوية).",
            chemicalClassAndSarEn = "Polar guanide (metformin) & hydrolysis-resistant C-glucoside phlorizin analogs (SGLT2 inhibitors).",
            moaAr = "ميتفورمين يقلل تصنيع الجلوكوز الكبدي؛ SGLT2i تطرح الجلوكوز والصوديوم بالبول؛ Sulfonylureas تحفز إفراز الأنسولين.",
            moaEn = "AMPK-linked hepatic glucose suppression (metformin); proximal tubule SGLT2 inhibition (cardiorenal benefit); K_ATP closure (SUs).",
            usesAr = "السكري النوع 2؛ SGLT2i معتمدة أيضاً لفشل القلب ومرضى الكلى المزمن CKD حتى بدون سكري.",
            dosingRenalAr = "ميتفورمين ممنوع إذا eGFR < 30 (ونصف الجرعة < 45)؛ يُوقف مع الصبغة الوريدية.",
            sideEffectsContraindicationsAr = "ميتفورمين: إسهال ونقص B12 وحماض لاكتيكي نادر؛ SGLT2i: فطريات تناسلية وحماض سكري طبيعي السكر؛ السلفونيل يوريا: هبوط سكر وزيادة وزن.",
            interactionsAr = "بيتا بلوكر تخفي تسارع نبض هبوط السكر؛ السيميتيدين والدولوتغرافير يرفعان ميتفورمين."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_anticoagulants",
            familyNameEn = "Anticoagulants & Antiplatelets",
            familyNameAr = "مضادات التخثر والصفيحات",
            categoryAr = "الدم والقلب",
            prototypeDrugs = "Warfarin, Apixaban, Rivaroxaban, Enoxaparin, Heparin, Clopidogrel, Aspirin",
            yemenSaudiTrades = "Coumadin®, Eliquis®, Xarelto®, Clexane®, Plavix®, Aspocid®",
            chemicalClassAndSarAr = "الوارفارين 4-هيدروكسي كومارين (متصاوغ S أقوى 4 مرات من R)؛ DOACs مثبطات مباشرة غير ببتيدية للعامل Xa أو الثرومبين.",
            chemicalClassAndSarEn = "4-hydroxycoumarin vitamin K epoxide reductase inhibitor (S-warfarin via CYP2C9) vs direct oral Factor Xa/IIa inhibitors.",
            moaAr = "وارفارين يثبط عوامل II, VII, IX, X؛ هيبارين ينشط مضاد الثرومبين III؛ Apixaban/Rivaroxaban يثبطان Xa مباشرة.",
            moaEn = "VKORC1 inhibition (warfarin); AT-III potentiation (heparins); direct Factor Xa blockade (xabans).",
            usesAr = "الرجفان الأذيني، DVT/PE، الصمامات الميكانيكية (Warfarin حصراً)، الجلطة القلبية الحادة.",
            dosingRenalAr = "Enoxaparin و Dabigatran تتطلب ضبطاً صارماً بـ CrCl؛ Rivaroxaban ≥ 15 mg يجب أخذه مع الطعام.",
            sideEffectsContraindicationsAr = "النزيف؛ الترياق: فيتامين K للوارفارين، بروتامين للهيبارين، Andexanet alfa لـ Xa، Idarucizumab لدابيغاتران.",
            interactionsAr = "الوارفارين شديد التداخل (Metronidazole, Amiodarone, Bactrim, Rifampin, الخضروات الورقية)؛ Clopidogrel مع Omeprazole."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_inhaled_asthma",
            familyNameEn = "Asthma & COPD Inhalers (SABA, ICS/LABA, LAMA)",
            familyNameAr = "بخاخات الربو والسدة الرئوية",
            categoryAr = "الجهاز التنفسي",
            prototypeDrugs = "Salbutamol, Budesonide/Formoterol, Fluticasone, Tiotropium",
            yemenSaudiTrades = "Ventolin®, Symbicort®, Flixotide®, Spiriva®",
            chemicalClassAndSarAr = "سالبيوتامول كاتيكول أمين مقاوم لـ COMT (مجموعة ميثيلول بالميتا + تيرت-بيوتيل لانتقائية بيتا-2)؛ تيوتربيوم أمونيوم رباعي لا يعبر الدم/الدماغ.",
            chemicalClassAndSarEn = "Saligenin beta-2 agonist resistant to COMT; quaternary ammonium anticholinergic (tiotropium) limits systemic absorption.",
            moaAr = "بيتا-2 ترفع cAMP لترخي القصبات؛ ICS تثبط التهاب الشعب؛ LAMA تغلق مستقبلات M3.",
            moaEn = "Beta-2 cAMP bronchodilation + glucocorticoid anti-inflammatory transcription + M3 antimuscarinic blockade.",
            usesAr = "خطة GINA الحديثة تعتمد ICS/Formoterol كعلاج مسيطر ومنقذ معاً في الربو؛ Tiotropium أساسي في COPD.",
            dosingRenalAr = "المضمضة والبصق بعد كل جرعة ICS إجبارية لمنع فطريات الفم وبحة الصوت.",
            sideEffectsContraindicationsAr = "رعاش وخفقان وهبوط بوتاسيوم (SABA)، جفاف فم واحتباس بولي (LAMA).",
            interactionsAr = "ممنوع صرف LABA منفرداً بدون ICS في الربو؛ حاصرات بيتا غير الانتقائية تعاكس السالبيوتامول."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_nsaid",
            familyNameEn = "Analgesics & NSAIDs",
            familyNameAr = "المسكنات ومضادات الالتهاب غير الستيرويدية",
            categoryAr = "الألم والالتهاب",
            prototypeDrugs = "Paracetamol, Ibuprofen, Diclofenac, Naproxen, Celecoxib, Meloxicam",
            yemenSaudiTrades = "Panadol®, Brufen®, Voltaren®, Naprosyn®, Celebrex®, Mobic®",
            chemicalClassAndSarAr = "أحماض كربوكسيلية (أريل أسيتيك/بروبيونيك، الأيون السالب يرتبط بأرجنين COX)، مقابل الكوكسيبات ذات السلفوناميد/ميثيل سلفونيل الضخم المتلائم مع جيب COX-2 الجانبي.",
            chemicalClassAndSarEn = "Acidic COX-1/2 inhibitors vs bulky sulfonamide/methylsulfonyl coxibs fitting COX-2 side pocket.",
            moaAr = "تثبط إنزيمات COX فتمنع تصنيع البروستاجلاندين المسؤول عن الألم والحمى والالتهاب.",
            moaEn = "Inhibit cyclooxygenase enzymes reducing prostaglandin synthesis.",
            usesAr = "تسكين الألم، خفض الحرارة، التهاب المفاصل. Naproxen الأقل خطراً قلبياً نسبياً بين NSAIDs التقليدية.",
            dosingRenalAr = "باراسيتامول حد أقصى 4 غ/يوم (≤ 2–3 غ بأمراض الكبد؛ الترياق NAC). NSAIDs ممنوعة بعد الأسبوع 20 بالحمل وفي القصور الكلوي.",
            sideEffectsContraindicationsAr = "قرحة ونزيف المعدة، أذية كلوية حادة، ارتفاع ضغط واحتباس سوائل؛ حساسية كروس في الكوكسيبات مع السلفا.",
            interactionsAr = "ترفع الليثيوم والميثوتريكسات، وتزيد نزيف الوارفارين، وتشكل خطراً كلوياً مع ACEi + مدر بولي."
        ),
        DrugFamilyAtlasEntry(
            id = "fam_steroids",
            familyNameEn = "Corticosteroids (Systemic & Topical)",
            familyNameAr = "الكورتيكوستيرويدات الجهازية والموضعية",
            categoryAr = "المناعة والالتهاب",
            prototypeDrugs = "Prednisolone, Methylprednisolone, Dexamethasone, Hydrocortisone, Mometasone",
            yemenSaudiTrades = "Predo®, Solu-Medrol®, Decadron®, Solu-Cortef®, Elocom®",
            chemicalClassAndSarAr = "نواة بريغنان ستيرويدية (21 ذرة كربون)؛ وجود مجموعة بيتا-OH في C11 ضروري للفعالية (Prednisone دواء أولي يتحول بالكبد لـ Prednisolone). الفلورة في C9 (Dexamethasone) ترفع الفعالية المضادة للالتهاب وتلغي حبس الملح.",
            chemicalClassAndSarEn = "21-C pregnane skeleton; 11-beta-OH essential for glucocorticoid receptor binding; 9-alpha-F + C16-methyl removes mineralocorticoid retention.",
            moaAr = "تخترق الخلية وترتبط بمستقبلات نووية لتثبط NF-κB و Phospholipase A2.",
            moaEn = "Bind intracellular glucocorticoid receptors suppressing pro-inflammatory cytokine gene transcription.",
            usesAr = "نوبات الربو الحادة، الحساسية المفرطة، الأمراض المناعية، إنضاج رئة الجنين (Betamethasone/Dexamethasone).",
            dosingRenalAr = "الجرعة صباحية مع الطعام؛ يُسحب تدريجياً إذا استمر > 14 يوماً لتفادي قصور الكظر.",
            sideEffectsContraindicationsAr = "ارتفاع السكر والضغط، هشاشة عظام، متلازمة كوشينغ، قرحة معدية، تأخر التئام الجروح وتثبيط مناعي.",
            interactionsAr = "NSAIDs (قرحة)، اللقاحات الحية، مثبطات/محفزات CYP3A4؛ مدرات البول تفاقم نقص البوتاسيوم."
        )
    )

    val pharmacognosyPlants: List<PharmacognosyPlantEntry> = listOf(
        PharmacognosyPlantEntry(
            id = "cog_digitalis",
            nameAr = "الديجيتاليس (قفاز الثعلب)",
            latinName = "Digitalis purpurea / lanata",
            family = "Plantaginaceae (Scrophulariaceae)",
            groupAr = "جليكوزيدات قلبية (Cardiac Glycosides)",
            partUsedAr = "الأوراق المجففة سريعاً عند < 60°م",
            activeConstituents = "Digitoxin, Digoxin, Gitoxin (Cardenolides — 5-membered lactone ring)",
            testOrStructureNote = "اختبار Keller-Kiliani (للسكر ديوكسي 2-deoxy) واختبار Kedde / Legal (لحلقة اللاكتون غير المشبعة).",
            usesAndSafetyAr = "فشل القلب والرجفان الأذيني؛ هامش علاجي ضيق جداً (0.5–0.9 ng/mL)، تزداد سميته بنقص K+ و Mg2+."
        ),
        PharmacognosyPlantEntry(
            id = "cog_senna",
            nameAr = "السنامكي (السنا)",
            latinName = "Cassia acutifolia / angustifolia",
            family = "Fabaceae (Leguminosae)",
            groupAr = "جليكوزيدات أنثراكينونية (Anthraquinones)",
            partUsedAr = "الوريقات والقرون المجففة",
            activeConstituents = "Sennosides A & B (Dianthrone glycosides)",
            testOrStructureNote = "اختبار Borntrager (يعطي لوناً وردياً/أحمر مع الأمونيا؛ Modified Borntrager لثنائيات الأنثرون بإضافة H2O2/FeCl3).",
            usesAndSafetyAr = "ملين منشط لحركة القولون (يعمل خلال 6–12 ساعة). يسبب مغصاً؛ يُمنع للاستخدام المزمن أكثر من أسبوعين (Melanosis coli)."
        ),
        PharmacognosyPlantEntry(
            id = "cog_belladonna",
            nameAr = "ست الحسن (البلادونا)",
            latinName = "Atropa belladonna",
            family = "Solanaceae",
            groupAr = "قلويدات تروبان (Tropane Alkaloids)",
            partUsedAr = "الأوراق والقمم الزهرية والجذور",
            activeConstituents = "Hyoscyamine (يتحول لـ Atropine عند الاستخلاص), Scopolamine",
            testOrStructureNote = "اختبار Vitali-Morin (يعطي لوناً بنفسجياً مميزاً لقلويدات التروبان الإسترية مع حمض التروبيك).",
            usesAndSafetyAr = "مضاد تشنج ومضاد كولين وتوسيع حدقة وترياق التسمم بالفوسفات العضوية. تحذير: جفاف، احتباس بولي، هذيان، ارتفاع ضغط العين."
        ),
        PharmacognosyPlantEntry(
            id = "cog_cinchona",
            nameAr = "الكينا",
            latinName = "Cinchona succirubra / calisaya",
            family = "Rubiaceae",
            groupAr = "قلويدات كينولين (Quinoline Alkaloids)",
            partUsedAr = "لحاء الساق والجذور",
            activeConstituents = "Quinine, Quinidine (مضاد نظم Class IA), Cinchonine, Cinchonidine",
            testOrStructureNote = "اختبار Thalleioquin (أخضر زمردي مع البروم والأمونيا)، وميض أزرق في حمض الكبريتيك المخفف.",
            usesAndSafetyAr = "Quinine للملاريا المقاومة وتشنجات الساق؛ Quinidine لاضطراب النظم القلبي. السمية: Cinchonism (طنين أذن ودوخة وتغيم رؤية)."
        ),
        PharmacognosyPlantEntry(
            id = "cog_opium",
            nameAr = "الخشخاش (الأفيون)",
            latinName = "Papaver somniferum",
            family = "Papaveraceae",
            groupAr = "قلويدات بنزيل أيزوكينولين / فينانثرين",
            partUsedAr = "العصارة اللبنية المجففة من الكبسولة غير الناضجة",
            activeConstituents = "Morphine, Codeine, Thebaine (Phenanthrene) | Papaverine, Noscapine (Benzylisoquinoline)",
            testOrStructureNote = "Marquis test (لون بنفسجي مع المورفين)، و Ferric chloride (أزرق مخضر للفينول في المورفين). حمض الميكونيك علامة مميزة للأفيون.",
            usesAndSafetyAr = "تسكين آلام شديدة (Morphine)، مهدئ سعال (Codeine/Noscapine)، موسع عضلات ملساء (Papaverine). خطر الإدمان وتثبيط التنفس (الترياق Naloxone)."
        ),
        PharmacognosyPlantEntry(
            id = "cog_vinca",
            nameAr = "عناقية مدغشقر (الفينكا)",
            latinName = "Catharanthus roseus (Vinca rosea)",
            family = "Apocynaceae",
            groupAr = "قلويدات إندول ثنائية (Indole Alkaloids)",
            partUsedAr = "النبات الكامل فوق الأرض",
            activeConstituents = "Vincristine, Vinblastine",
            testOrStructureNote = "ترسب بكاشف Dragendorff و Mayer؛ ترتبط بـ Beta-tubulin فتوقف الانقسام الخلوي في الطور M.",
            usesAndSafetyAr = "علاج اللوكيميا واللمفوما. تنبيه خطير: تُعطى وريدياً فقط (الحقن الشوكي Intrathecal قاتل 100%)؛ تسبب اعتلال أعصاب طرفية (Vincristine)."
        ),
        PharmacognosyPlantEntry(
            id = "cog_ergot",
            nameAr = "فطر الإرجوت (مهماز الشيلم)",
            latinName = "Claviceps purpurea",
            family = "Clavicipitaceae",
            groupAr = "قلويدات إندول / إرجولين",
            partUsedAr = "جسم السكليروتيوم المجفف على حبوب الشيلم",
            activeConstituents = "Ergotamine, Ergometrine (Ergonovine)",
            testOrStructureNote = "اختبار Van Urk / Keller (كاشف Ehrlich يعطي لوناً أزرق عميقاً لقلويدات الإرجوت).",
            usesAndSafetyAr = "Ergotamine للشقيقة الحادة؛ Ergometrine لوقف نزيف ما بعد الولادة (قابض رحمي قوي — ممنوع قبل خروج المشيمة وفي الضغط)."
        ),
        PharmacognosyPlantEntry(
            id = "cog_ephedra",
            nameAr = "الإيفيدرا (العلندة)",
            latinName = "Ephedra sinica",
            family = "Ephedraceae",
            groupAr = "قلويدات شبيهة بالإفدرين (Protoalkaloids / Phenylalkylamines)",
            partUsedAr = "السوق الخضراء المجففة",
            activeConstituents = "Ephedrine, Pseudoephedrine",
            testOrStructureNote = "لا يعطي راسباً مع كاشف ماير (سالب مع بعض الكواشف التقليدية)؛ يعطي لوناً بنفسجياً باختبار Chen-Kao (CuSO4 + NaOH).",
            usesAndSafetyAr = "مزيل احتقان وموسع قصبات ورافع ضغط غير مباشر. تحذير: يرفع الضغط وخفقان القلب ويقلل حليب المرضعة (Pseudoephedrine)."
        ),
        PharmacognosyPlantEntry(
            id = "cog_mentha",
            nameAr = "النعناع الفلفلي",
            latinName = "Mentha piperita",
            family = "Lamiaceae (Labiatae)",
            groupAr = "زيوت طيارة (Volatile Oils — Monoterpenes)",
            partUsedAr = "الأوراق والقمم المزهرة",
            activeConstituents = "L-Menthol (≥ 50%), Menthone, Menthyl acetate",
            testOrStructureNote = "يُستخلص بالتقطير البخاري؛ ينشط مستقبلات البرد TRPM8.",
            usesAndSafetyAr = "مضاد تشنج للقولون العصبي (كبسولات معوية)، طارد غازات، مزيل احتقان موضعي. يُمنع تطبيق المنثول المركز قرب أنف الرضع (تشنج حنجري)."
        ),
        PharmacognosyPlantEntry(
            id = "cog_clove",
            nameAr = "القرنفل",
            latinName = "Syzygium aromaticum (Eugenia caryophyllus)",
            family = "Myrtaceae",
            groupAr = "زيوت طيارة فينولية (Phenylpropanoids)",
            partUsedAr = "براعم الأزهار المجففة",
            activeConstituents = "Eugenol (70–90%), Caryophyllene",
            testOrStructureNote = "يُعزل الأوجينول بالهيدروكسيد القلوي (لتكوين فينولات ذائبة ثم تحميضه)؛ يعطي أزرق مخضراً مع FeCl3.",
            usesAndSafetyAr = "مسكن ومطهر موضعي لآلام الأسنان وطارد للغازات. الجرعات العالية من الزيت المركز تسبب تهيج الأغشية وسمية كبدية عند الأطفال."
        ),
        PharmacognosyPlantEntry(
            id = "cog_licorice",
            nameAr = "عرق السوس",
            latinName = "Glycyrrhiza glabra",
            family = "Fabaceae",
            groupAr = "صابونينات ثلاثية التربين (Triterpenoid Saponins)",
            partUsedAr = "الجذور والريزومات المقشرة أو غير المقشرة",
            activeConstituents = "Glycyrrhizin (أحلى من السكروز 50–150 مرة), Liquiritin (Flavonoid)",
            testOrStructureNote = "اختبار الرغوة الثابتة (Foam test) واختبار Liebermann-Burchard.",
            usesAndSafetyAr = "مقشع وملطف للسعال والقرحة (DGL منزوع الجليسيرايزين). تحذير خطير: يثبط 11-beta-HSD فيسبب احتباس صوديوم وارتفاع ضغط ونقص بوتاسيوم شديد (Pseudoaldosteronism)."
        ),
        PharmacognosyPlantEntry(
            id = "cog_ginkgo",
            nameAr = "الجنكة بيلوبا",
            latinName = "Ginkgo biloba",
            family = "Ginkgoaceae",
            groupAr = "تربين لاكتون وفلافونويدات",
            partUsedAr = "الأوراق (توحيد الخلاصة EGb 761)",
            activeConstituents = "Ginkgolides A/B/C, Bilobalide (PAF antagonists), Quercetin/Kaempferol glycosides",
            testOrStructureNote = "Ginkgolides تثبط عامل تفعيل الصفيحات PAF.",
            usesAndSafetyAr = "تحسين التروية المخية والطرفية والطنين. تداخل دوائي مهم: يضاعف خطر النزيف مع Warfarin و Aspirin و Clopidogrel."
        ),
        PharmacognosyPlantEntry(
            id = "cog_stjohns",
            nameAr = "عشبة القديس يوحنا",
            latinName = "Hypericum perforatum",
            family = "Hypericaceae",
            groupAr = "نفثوديانثرونات وفلوروغلوسينول",
            partUsedAr = "القمم المزهرة والأجزاء الهوائية",
            activeConstituents = "Hypericin, Hyperforin",
            testOrStructureNote = "محفز قوي جداً لإنزيمات CYP3A4, CYP2C9 وناقل P-gp.",
            usesAndSafetyAr = "الاكتئاب الخفيف إلى المتوسط. تحذير دوائي حرج: يبطل مفعول موانع الحمل، السيكلوسبورين، الوارفارين، الديجوكسين؛ ويسبب متلازمة سيروتونين مع SSRIs."
        ),
        PharmacognosyPlantEntry(
            id = "cog_colchicum",
            nameAr = "اللحلاح (الكولشيكوم)",
            latinName = "Colchicum autumnale",
            family = "Colchicaceae",
            groupAr = "قلويدات أمينية (Tropolone / Pseudoalkaloids)",
            partUsedAr = "البذور والدرنات (Corms)",
            activeConstituents = "Colchicine",
            testOrStructureNote = "غير قاعدي ولا يذوب في الأحماض المخففة كالقلويدات النمطية؛ يثبط بلمرة الأنيبيبات الدقيقة في العدلات.",
            usesAndSafetyAr = "نوبات النقرس الحادة وحمى البحر المتوسط العائلية. تداخل خطير: ممنوع مع Clarithromycin في القصور الكلوي/الكبدي."
        ),
        PharmacognosyPlantEntry(
            id = "cog_aloe",
            nameAr = "الصبر الطبي (الألوي)",
            latinName = "Aloe vera / Aloe ferox",
            family = "Asphodelaceae",
            groupAr = "جليكوزيدات C-أنثراكينون وميوسيلاج",
            partUsedAr = "الجل الشفاف الداخلي (موضعي) vs العصارة المجففة (ملين)",
            activeConstituents = "Barbaloin (Aloin A — C-glycoside), Acemannan polysaccharides",
            testOrStructureNote = "C-glycoside يقاوم التحلل بالحمض المائي؛ يظهر وميضاً أصفر/بني مع البوراكس (Schoenteten's test).",
            usesAndSafetyAr = "الجل لتهدئة الحروق وترطيب الجلد؛ العصارة المجففة ملين قوي يُمنع بالحمل والإرضاع."
        )
    )

    val labValues: List<ClinicalLabEntry> = listOf(
        ClinicalLabEntry("lab_hb", "Hemoglobin (Hb)", "الهيموغلوبين (فحص الدم CBC)", "أمراض الدم CBC", "ذكر: 13.5–17.5 | أنثى: 12.0–15.5", "g/dL", "< 7.0 g/dL حرج", "Erythropoietin, Androgens", "Chloramphenicol, NSAIDs (نزيف), Methotrexate", "انخفاضه يوجب تقييم نوع فقر الدم (MCV صغير=حديد؛ MCV كبير=B12/فولات)."),
        ClinicalLabEntry("lab_wbc", "White Blood Cells & ANC", "كريات الدم البيضاء والعدلات", "أمراض الدم CBC", "WBC: 4,000–11,000 | ANC > 1,500", "cells/mm³", "ANC < 500 ندرة محببات", "Corticosteroids, Lithium, G-CSF", "Clozapine, Carbimazole/Methimazole, Chemotherapy", "أي حمى أو التهاب حلق مع Clozapine أو Carbimazole يستوجب فحص ANC فوراً."),
        ClinicalLabEntry("lab_plt", "Platelets (PLT)", "الصفائح الدموية", "أمراض الدم CBC", "150,000 – 450,000", "/mm³", "< 50,000 خطر نزيف", "Thrombopoietin agonists", "Heparin (HIT — هبوط >50% خلال 5–10 أيام), Valproate, Linezolid", "انتبه لمتلازمة HIT عند هبوط الصفائح المفاجئ على الهيبارين."),
        ClinicalLabEntry("lab_scr", "Serum Creatinine (SCr)", "كرياتينين المصل", "وظائف الكلى Renal", "0.6 – 1.3", "mg/dL", "> 4.0 أو تضاعف حاد AKI", "Aminoglycosides, Vancomycin, NSAIDs, Amphotericin B, Trimethoprim (ارتفاع كاذب)", "الضمور العضلي الشديد", "تعديل الجرعات يعتمد على CrCl أو eGFR وليس SCr وحده، خاصة عند المسنين."),
        ClinicalLabEntry("lab_bun", "Blood Urea Nitrogen (BUN)", "يوريا الدم", "وظائف الكلى Renal", "7 – 20", "mg/dL", "> 100 يوريمية", "Corticosteroids, Dehydration, GI bleeding, Tetracyclines", "Malnutrition, Severe liver failure", "ارتفاع BUN/SCr > 20:1 يشير غالباً للجفاف أو نقص التروية الكلوية ما قبل الكلى."),
        ClinicalLabEntry("lab_k", "Serum Potassium (K+)", "بوتاسيوم الدم", "الشوارد Electrolytes", "3.5 – 5.0", "mEq/L", "< 2.5 أو > 6.0 (خطر نظم قلبي)", "ACEi, ARBs, Spironolactone, Trimethoprim, Beta-blockers", "Loop/Thiazide diuretics, Insulin, Salbutamol, Amphotericin B", "نقص K+ يفجر سمية الديجوكسين؛ وفرطه الشديد يُعالج بـ IV Calcium Gluconate أولاً."),
        ClinicalLabEntry("lab_na", "Serum Sodium (Na+)", "صوديوم الدم", "الشوارد Electrolytes", "135 – 145", "mEq/L", "< 120 تشنجات / > 160", "Hypertonic saline, Corticosteroids", "Thiazides, SSRIs (SIADH), Carbamazepine, Oxcarbazepine", "لا تُصحح نقص الصوديوم المزمن بسرعة (> 8–10 mEq/L باليوم) لتفادي أذية الميالين ODS."),
        ClinicalLabEntry("lab_ca", "Serum Calcium (Total / Corrected)", "الكالسيوم بالدم", "الشوارد Electrolytes", "8.5 – 10.5", "mg/dL", "< 7.0 أو > 13.0", "Thiazides, Vitamin D toxicity, Lithium", "Loop diuretics, Bisphosphonates, Denosumab", "صحّح الكالسيوم مع الألبومين: Ca_corr = Ca + 0.8 × (4.0 − Albumin)."),
        ClinicalLabEntry("lab_mg", "Serum Magnesium (Mg2+)", "المغنيسيوم", "الشوارد Electrolytes", "1.7 – 2.2", "mg/dL", "< 1.0 خطر Torsades", "Mg-antacids in CKD", "PPIs (مزمن), Loop diuretics, Cisplatin, Aminoglycosides", "علاج Torsades de Pointes في المستشفى هو IV Magnesium Sulfate."),
        ClinicalLabEntry("lab_alt_ast", "ALT & AST (Transaminases)", "إنزيمات الكبد", "وظائف الكبد LFT", "7 – 40 (ALT خاص بالكبد أكثر)", "U/L", "> 3× الحد الأعلى مع اليرقان", "Paracetamol (سمية), Statins, Isoniazid, Rifampin, Valproate, Amiodarone", "نادر (نقص B6)", "ارتفاع ALT/AST > 3× مع ارتفاع البيليروبين (Hy's Law) يستوجب إيقاف الدواء فوراً."),
        ClinicalLabEntry("lab_inr", "INR & PT", "معامل السيولة INR", "التخثر Coagulation", "طبيعي: 0.8–1.1 | وارفارين: 2.0–3.0 (صمام: 2.5–3.5)", "Ratio", "> 5.0 خطر نزيف مرتفع", "Warfarin, Metronidazole, Bactrim, Amiodarone", "Vitamin K, Rifampin, Carbamazepine", "INR 4.5–10 بدون نزيف: أوقف الوارفارين؛ INR > 10: أوقف + Vitamin K فموي."),
        ClinicalLabEntry("lab_a1c", "HbA1c & Fasting Glucose", "السكر التراكمي والصائم", "السكري Glycemic", "HbA1c < 5.7% (سكري ≥ 6.5% | هدف < 7%) | صائم 70–99", "% / mg/dL", "سكر < 70 هبوط | > 250 + كيتونات", "Corticosteroids, Thiazides, Atypical antipsychotics, Protease inhibitors", "Insulin, Sulfonylureas, Beta-blockers (إخفاء الأعراض)", "HbA1c يعكس آخر 3 أشهر؛ كل 1% ارتفاع ≈ +28–30 mg/dL في متوسط السكر."),
        ClinicalLabEntry("lab_tsh", "TSH & Free T4", "هرمونات الغدة الدرقية", "الغدد الصماء", "TSH: 0.4–4.0 mIU/L | Free T4: 0.8–1.8 ng/dL", "mIU/L", "TSH > 10 قصور واضح | < 0.1 فرط", "Amiodarone, Lithium, Tyrosine kinase inhibitors", "Levothyroxine overdose, Dopamine, Steroids", "يُفحص TSH بعد 6–8 أسابيع من تعديل جرعة Levothyroxine."),
        ClinicalLabEntry("lab_uric", "Serum Uric Acid", "حمض اليوريك", "الأيض والمفاصل", "ذكر: 3.5–7.2 | أنثى: 2.6–6.0", "mg/dL", "> 9.0 خطر نقرس/حصوات", "Thiazides, Loop diuretics, Low-dose Aspirin, Niacin, Pyrazinamide, Cyclosporine", "Allopurinol, Febuxostat, Losartan, Fenofibrate", "لا تبدأ Allopurinol ولا توقفه أثناء نوبة النقرس الحادة إلا بتغطية مضاد التهاب."),
        ClinicalLabEntry("lab_lipid", "Lipid Profile (LDL, HDL, TG)", "ملف الدهون", "القلب والدهون", "LDL مثالي < 100 (< 70 عالي الخطورة) | TG < 150 | HDL > 40/50", "mg/dL", "TG > 500 خطر التهاب بنكرياس", "Thiazides, Beta-blockers, Isotretinoin, Protease inhibitors (TG)", "Statins (LDL), Fibrates & Omega-3 (TG)", "إذا تجاوزت الدهون الثلاثية TG 500 mg/dL الأولوية لتخفيضها بالفايبرات لمنع التهاب البنكرياس."),
        ClinicalLabEntry("lab_ck", "Creatine Kinase (CK)", "إنزيم العضلات CK", "العضلات والقلب", "30 – 200", "U/L", "> 10× ULN مع ألم عضلي", "Statins, Fibrates, Daptomycin, Antipsychotics (NMS)", "نادر", "يُفحص فوراً إذا شكا مريض الستاتين من ألم أو ضعف عضلي أو بول داكن."),
        ClinicalLabEntry("lab_digoxin", "Therapeutic Drug Levels (Digoxin / Lithium / Vancomycin)", "تركيزات الأدوية الحرجة TDM", "المراقبة الدوائية", "Digoxin: 0.5–0.9 ng/mL | Lithium: 0.6–1.2 mEq/L | Vanco trough: 10–20 mcg/mL", "TDM", "Dig > 2.0 | Li > 1.5", "Amiodarone/Verapamil (Digoxin) | NSAIDs/Thiazides (Lithium)", "Rifampin (يعجل التخلص)", "تُسحب عينة الديجوكسين بعد ≥ 6–8 ساعات من الجرعة؛ وفانكومايسين قبل الجرعة الرابعة مباشرة (Trough).")
    )

    val rxAbbreviations: List<RxSafetyAbbreviation> = listOf(
        RxSafetyAbbreviation("U (for Units)", "Units (e.g., Insulin 10 Units)", "وحدات (مثل الأنسولين)", "تُقرأ 10U خطأً كـ 100 أو 104 فتسبب جرعة زائدة 10 أضعاف!", "اكتب كلمة 'Units' كاملة"),
        RxSafetyAbbreviation("IU", "International Units", "وحدات دولية", "قد تُقرأ IV (وريدي) أو الرقم 10!", "اكتب 'International Units' كاملة"),
        RxSafetyAbbreviation("QD / QOD", "Once daily / Every other day", "مرة يومياً / يوماً بعد يوم", "النقطة أو الشرطة تجعلها تُقرأ QID (4 مرات يومياً) أو OD (العين اليمنى)!", "اكتب 'Once daily' / 'Every other day'"),
        RxSafetyAbbreviation("Trailing zero (5.0 mg)", "5 mg", "5 ملغ", "الفاصلة العشرية قد تختفي فتُقرأ 50 mg (10 أضعاف)!", "لا تضع صفراً بعد الفاصلة (اكتب 5 mg)"),
        RxSafetyAbbreviation("Naked decimal (.5 mg)", "0.5 mg", "نصف ملغ (0.5)", "بدون صفر بادئ تُقرأ 5 mg (سمية 10 أضعاف)!", "اكتب صفراً قبل الفاصلة دائماً (0.5 mg)"),
        RxSafetyAbbreviation("MS / MSO4 / MgSO4", "Morphine sulfate vs Magnesium sulfate", "كبريتات المورفين مقابل المغنيسيوم", "اختصاران متطابقان يسببان أخطاء قاتلة بين مسكن أفيوني وشوارد!", "اكتب الاسم الكامل 'Morphine sulfate' أو 'Magnesium sulfate'"),
        RxSafetyAbbreviation("µg / mcg", "Micrograms", "ميكروغرام", "الرمز اليوناني µg بخط اليد يُقرأ mg (ألف ضعف الجرعة)!", "اكتب 'mcg' أو 'micrograms'"),
        RxSafetyAbbreviation("OD / OS / OU", "Right eye / Left eye / Both eyes", "العين اليمنى / اليسرى / كلتا العينين", "قد تلتبس OD مع 'مرة يومياً' أو الأذن AD.", "اكتب 'Right eye' أو 'Left eye' أو 'Both eyes' بوضوح")
    )

    val lasaPairs: List<LasaPairEntry> = listOf(
        LasaPairEntry("lasa_1", "hydrALAZINE", "موسع أوعية خافض للضغط", "hydrOXYzine", "مضاد هستامين مهدئ للحكة", "تشابه إملائي ونطقي حاد يؤدي لصرف مضاد هستامين لمريض ارتفاع ضغط أو العكس."),
        LasaPairEntry("lasa_2", "Losec® (Omeprazole)", "مثبط مضخة البروتون للمعدة", "Lasix® (Furosemide)", "مدر بولي عروي قوي", "خطأ شهير بالوصفة المكتوبة بخط اليد يسبب جفافاً وهبوط ضغط أو تفاقم قرحة."),
        LasaPairEntry("lasa_3", "ZyPREXA® (Olanzapine)", "مضاد ذهان للفصام وثنائي القطب", "ZyrTEC® (Cetirizine)", "مضاد هستامين للحساسية", "خطأ شائع يؤدي لحدوث نعاس شديد ومتلازمة أيضية عند صرف أولانزابين بدلاً من زيرتيك."),
        LasaPairEntry("lasa_4", "Amaryl® (Glimepiride)", "سلفونيل يوريا خافض للسكر", "Reminyl® / Razadyne", "علاج الزهايمر (Galantamine)", "صرف Amaryl بالخطأ لمريض غير سكري قد يسبب غيبوبة نقص سكر قاتلة."),
        LasaPairEntry("lasa_5", "DOPamine", "دوبامين (رافع ضغط بالصدمة)", "DOBUTamine", "دوبيوتامين (مقوي عضلة القلب)", "خلط خطير في العناية المركزة بأحرف البداية المتشابهة."),
        LasaPairEntry("lasa_6", "vinBLAStine", "جرعة أعلى للورم اللمفاوي", "vinCRIStine", "الحد الأقصى للجرعة أقل بكثير (سمية عصبية)", "خطأ الجرعة بينهما قاتل؛ يُمنع حقنهما شوكياً."),
        LasaPairEntry("lasa_7", "CefAZolin", "سيفالوسبورين جيل أول", "CefTAZidime / CefTRIaxone", "سيفالوسبورين جيل ثالث", "طيف جرثومي مختلف تماماً (تغطية MRSA/جراحة مقابل الزائفة/السحايا)."),
        LasaPairEntry("lasa_8", "predniSONE", "دواء أولي فموي", "prednisoLONE", "دواء نشط جاهز (مفضل بأمراض الكبد)", "اختلاف في الصياغة للأطفال والمرضى المصابين بقصور كبدي.")
    )

    val rxCaseChallenges: List<RxCaseChallenge> = listOf(
        RxCaseChallenge(
            id = "rxc_1",
            rxHeaderAr = "وصفة #1 — عيادة الروماتيزم",
            rxBody = "Rp/ Methotrexate 10 mg tabs — Sig: 1 tab PO DAILY × 30 days",
            errorSummaryAr = "خطأ قاتل في التكرار! وُصف الميثوتريكسات يومياً (DAILY) بدلاً من مرة أسبوعياً (ONCE WEEKLY).",
            actionAr = "أوقف الصرف فوراً واتصل بالطبيب لتعديل التكرار إلى مرة واحدة أسبوعياً مع إضافة حمض الفوليك 5 ملغ يومياً (عدا يوم الجرعة)."
        ),
        RxCaseChallenge(
            id = "rxc_2",
            rxHeaderAr = "وصفة #2 — مريض جلطة قلبية حديثة (دعامة)",
            rxBody = "Rp/ Plavix (Clopidogrel) 75 mg OD + Losec (Omeprazole) 20 mg AC daily",
            errorSummaryAr = "تداخل دوائي جسيم (Major CYP2C19): الأوميبرازول يثبط تفعيل الكلوبيدوجريل ويرفع خطر انسداد الدعامة القلبية.",
            actionAr = "تواصل مع الطبيب لاستبدال Omeprazole بـ Pantoprazole 40 mg أو Famotidine لحماية المعدة دون إضعاف Plavix."
        ),
        RxCaseChallenge(
            id = "rxc_3",
            rxHeaderAr = "وصفة #3 — قسم الأطفال / حديثي الولادة",
            rxBody = "Rp/ Ceftriaxone 50 mg/kg IV + Ringer's Lactate IV flush (Neonate 12 days old with jaundice)",
            errorSummaryAr = "خطران متزامنان في حديثي الولادة: (1) إزاحة البيليروبين (اليرقان النووي Kernicterus) (2) ترسّب مع الكالسيوم في رينجر لاكتات.",
            actionAr = "أوقف الصرف واستشر طبيب الأطفال فوراً للتحول إلى Cefotaxime الخالي من تداخل الكالسيوم والبيليروبين."
        ),
        RxCaseChallenge(
            id = "rxc_4",
            rxHeaderAr = "وصفة #4 — مريض سكري وقصور كلوي",
            rxBody = "Rp/ Glucophage (Metformin) 1000 mg BID (Patient eGFR = 24 mL/min/1.73m²)",
            errorSummaryAr = "ممنوع صرف الميتفورمين إذا كان eGFR < 30 لارتفاع خطر الحماض اللاكتيكي المميت (MALA).",
            actionAr = "تواصل مع الطبيب لإيقاف الميتفورمين وتعديل الخطة (مثل Linagliptin أو أنسولين ملائم للكلى)."
        ),
        RxCaseChallenge(
            id = "rxc_5",
            rxHeaderAr = "وصفة #5 — خط يد غير واضح واختصار محظور",
            rxBody = "Rp/ Digoxin .25 mg QD + Regular Insulin 10U SC before meals",
            errorSummaryAr = "ثلاث مخالفات ISMP: الفاصلة العارية '.25' (قد تُقرأ 25)، و 'QD' (قد تُقرأ QID)، و '10U' (قد تُقرأ 100 وحدة).",
            actionAr = "أكد الجرعة مع الطبيب ووثّق الصرف بوضوح: 0.25 mg once daily و Insulin 10 Units."
        )
    )

    val vitaminsAndMinerals: List<VitaminMineralEntry> = listOf(
        VitaminMineralEntry("vit_a", "Vitamin A (Retinol)", "فيتامين A", "الرؤية الليلية وتمايز الخلايا الظهارية (Isotretinoin مشتق منه)", "العشى الليلي وجفاف الملتحمة", "سمية الجنين (مشوّه شديد — ممنوع Isotretinoin في الحمل بتاتاً مع برنامج منع حمل مزدوج)"),
        VitaminMineralEntry("vit_b1", "Vitamin B1 (Thiamine)", "فيتامين B1 (ثيامين)", "عامل مساعد لإنزيمات استقلاب الكربوهيدرات (Pyruvate dehydrogenase)", "مرض البيري بيري واعتلال Wernicke-Korsakoff", "يُعطى IV Thiamine دائماً قبل الجلوكوز في مدمني الكحول وسوء التغذية لتفادي اعتلال فيرنيكه"),
        VitaminMineralEntry("vit_b3", "Vitamin B3 (Niacin)", "فيتامين B3 (النياسين)", "تصنيع NAD+/NADP+؛ يخفض TG ويرفع HDL", "البلاغرا (3Ds: التهاب جلد، إسهال، خرف)", "احمرار وحكة الوجه (يُخفف بـ Aspirin قبل 30 د)، يرفع السكر وحمض اليوريك"),
        VitaminMineralEntry("vit_b6", "Vitamin B6 (Pyridoxine)", "فيتامين B6 (بيريدوكسين)", "تخليق النواقل العصبية GABA/السيروتونين والهيم", "اعتلال أعصاب طرفية (خاصة مع Isoniazid)", "يُعطى بجرعة 25–50 ملغ يومياً مع Isoniazid؛ لكنه يضعف مفعول Levodopa المنفرد (دون Carbidopa)"),
        VitaminMineralEntry("vit_b9", "Vitamin B9 (Folic Acid)", "حمض الفوليك", "تخليق البيورينات و DNA وإغلاق الأنبوب العصبي", "فقر دم ضخم الأرومات وتشوهات الأنبوب العصبي", "400–800 mcg للوقاية؛ 5 mg أسبوعياً مع Methotrexate. تحذير: قد يخفي أعراض نقص B12 العصبية"),
        VitaminMineralEntry("vit_b12", "Vitamin B12 (Cyanocobalamin)", "فيتامين B12", "تحويل هوموسيستين لميثيونين وحماية غمد الميالين", "فقر دم خبيث مع أعراض عصبية (تنمل وتدهور توازن)", "ينخفض امتصاصه بالاستخدام المزمن لـ Metformin و PPIs أو استئصال المعدة"),
        VitaminMineralEntry("vit_c", "Vitamin C (Ascorbic Acid)", "فيتامين C", "هيدروكسلة الكولاجين وتعزيز امتصاص الحديد الثنائي", "الأسقربوط (نزيف اللثة وضعف التئام الجروح)", "الجرعات العالية (> 2 g) قد تسبب حصوات أوكسالات الكالسيوم وإسهالاً"),
        VitaminMineralEntry("vit_d", "Vitamin D (Cholecalciferol)", "فيتامين D3", "تعزيز امتصاص الكالسيوم والفوسفات وتقوية العظام", "الكساح عند الأطفال وتلين العظام عند الكبار", "فرط الجرعة يسبب فرط كالسيوم الدم وتكلس الأوعية؛ يقل مع Rifampin و Phenytoin"),
        VitaminMineralEntry("vit_e", "Vitamin E (Tocopherol)", "فيتامين E", "مضاد أكسدة دهني يحمي أغشية الخلايا", "فقر دم انحلالي وضعف عصبي عضلي", "الجرعات العالية (> 400–800 IU) تعزز تأثير الوارفارين وتزيد خطر النزيف"),
        VitaminMineralEntry("vit_k", "Vitamin K (Phytonadione)", "فيتامين K1", "كربوكسلة عوامل التخثر II, VII, IX, X وبروتينات C و S", "نزيف وإطالة PT/INR (المواليد الجدد يتلقون 1 mg IM)", "الترياق النوعي لسمية Warfarin؛ يُتجنب الحقن الوريدي السريع (خطر صدمة تأقية)"),
        VitaminMineralEntry("min_fe", "Iron (Ferrous Sulfate/Fumarate)", "الحديد", "تركيب الهيموغلوبين والميوغلوبين", "فقر دم صغير الكريات (Microcytic)", "أفضل امتصاص على الريق مع فيتامين C؛ يتداخل مع Levothyroxine و Fluoroquinolones و Tetracyclines (افصل 2–4 ساعات)")
    )

    val regulatoryGuides: List<RegulatoryGuideEntry> = listOf(
        RegulatoryGuideEntry(
            id = "reg_yemen_law26",
            regionAr = "الجمهورية اليمنية — قانون 26 لسنة 2002",
            titleAr = "أحكام مزاولة المهن الطبية والصيدلانية (المواد الأساسية للامتحان)",
            detailsAr = "• لا يجوز مزاولة الصيدلة إلا بترخيص ساري من وزارة الصحة والمجلس الطبي.\n• يُشترط أن تكون المسافة بين الصيدليات وفق الضوابط، وتواجد الصيدلي المرخص المسؤول أثناء العمل.\n• يُحظر صرف الأدوية المخدرة أو المؤثرات العقلية إلا بوصفة طبية معتمدة ومختومة وتُحفظ بالسجل المخصص.\n• تُعدّل الصيدلية إلى نظام الجرد وحفظ السجلات والفواتير النظامية ومكافحة الأدوية المهربة أو مجهولة المصدر."
        ),
        RegulatoryGuideEntry(
            id = "reg_ksa_sple",
            regionAr = "المملكة العربية السعودية — البرومترك SPLE (SCFHS)",
            titleAr = "نظام المنشآت والمستحضرات الصيدلانية والدرجة المعيارية",
            detailsAr = "• اختبار SPLE مكون من جزأين (200 سؤال إجمالاً) بمدة إجمالية 240 دقيقة + 30 دقيقة استراحة.\n• الأوزان الرسمية: علوم حيوية 10% | علوم صيدلانية 35% | علوم اجتماعية/إدارية/أنظمة 20% | ممارسة وسريرية 35%.\n• درجة النجاح الرسمية هي 536 على مقياس 200–800 (وليس نسبة مئوية خام).\n• تُشرف الهيئة العامة للغذاء والدواء SFDA على تسجيل الأدوية والتيقظ الدوائي، ويجب تطبيق نظام 'وصفتي' وباركود التتبع الدوائي (رصد)."
        ),
        RegulatoryGuideEntry(
            id = "reg_gcc_usp",
            regionAr = "معايير الخليج والعالم (USP <795>/<797>/<800>)",
            titleAr = "التحضير الصيدلاني المعقم وغير المعقم وسلامة الأدوية الخطرة",
            detailsAr = "• USP <795>: التحضير غير المعقم (مراهم، كبسولات، معلقات) وفترة الصلاحية BUD (التركيبات المائية غير المحفوظة ≤ 14 يوماً مبردة).\n• USP <797>: التحضير المعقم IV في غرفة ISO Class 5 وبروتوكولات التعقيم والملابس.\n• USP <800>: مناولة الأدوية الخطرة (الكيماويات، ميثوتريكسات، فينكريستين) تحت ضغط سلبي ووسائل الوقاية PPE."
        )
    )
}

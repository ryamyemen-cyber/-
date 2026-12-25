package com.example.domain

import com.example.data.local.ReferenceEntryEntity

/**
 * Curated bilingual supplementary MCQs strengthening previously thin/new university subjects
 * (Organic Chemistry, Medical Microbiology, Rx Reading & LASA Safety, Clinical Lab Values,
 * Calculations, and OTC Triage), plus comprehensive Offline Medical References & Gap Registry.
 */
object SupplementarySeedQBank {

    val all: List<QuestionItem> by lazy {
        organicChemQuestions +
            microbiologyQuestions +
            rxReadingQuestions +
            labValuesQuestions +
            extraCalculationsQuestions +
            extraOtcQuestions
    }

    val defaultReferences: List<ReferenceEntryEntity> = listOf(
        ReferenceEntryEntity(
            refId = "ref_sup_lexicomp_bnf",
            subjectAr = "الصيدلة السريرية والمراجع الدوائية",
            title = "BNF 88 / Lexicomp Clinical Dosing & Renal Adjustment Summary",
            descriptionAr = "مرجع الجرعات السريرية وتعديل الجرعات الكلوية والكبدية وإرشادات الصرف الآمن (ملخص مدمج أوفلاين).",
            tag = "مدمج — ملخص سريري",
            isMissingAlert = false
        ),
        ReferenceEntryEntity(
            refId = "ref_sup_dipiro",
            subjectAr = "الصيدلة السريرية والعلاجيات",
            title = "DiPiro’s Pharmacotherapy: A Pathophysiologic Approach (12th Ed) — Key Algorithms",
            descriptionAr = "خوارزميات علاج الضغط والسكري وفشل القلب والربو والإنتانات المعتمدة لاختبارات SPLE والمزاولة.",
            tag = "مدمج — خوارزميات",
            isMissingAlert = false
        ),
        ReferenceEntryEntity(
            refId = "ref_sup_ismp_lasa",
            subjectAr = "قراءة الوصفات والسلامة الدوائية",
            title = "ISMP Error-Prone Abbreviations & High-Alert / LASA Tall-Man Lettering List",
            descriptionAr = "القائمة القياسية لاختصارات الوصفات المحظورة وأزواج الأدوية المتشابهة شكلاً ونطقاً (Tall-Man Lettering).",
            tag = "مدمج بالكامل",
            isMissingAlert = false
        ),
        ReferenceEntryEntity(
            refId = "ref_sup_wilson_gisvold",
            subjectAr = "الكيمياء الدوائية والعضوية",
            title = "Wilson & Gisvold’s Textbook of Organic Medicinal & Pharmaceutical Chemistry",
            descriptionAr = "مرجع العلاقة بين التركيب الكيميائي والفعالية الدوائية (SAR) والتمثيل الأيضي للأدوية.",
            tag = "مدمج — SAR أساسيات",
            isMissingAlert = false
        ),
        ReferenceEntryEntity(
            refId = "ref_sup_trease_evans",
            subjectAr = "علم العقاقير والنباتات الطبية",
            title = "Trease and Evans’ Pharmacognosy (16th Ed) — Alkaloids, Glycosides & Volatile Oils",
            descriptionAr = "مرجع التصنيف النباتي والمواد الفعالة والاختبارات الكيميائية للنباتات الطبية.",
            tag = "مدمج بالكامل",
            isMissingAlert = false
        ),
        ReferenceEntryEntity(
            refId = "ref_sup_ansel",
            subjectAr = "الصيدلانيات والحسابات",
            title = "Ansel’s Pharmaceutical Dosage Forms & Pharmaceutical Calculations (USP <795>/<797>)",
            descriptionAr = "معادلات التساوي التوتري Alligation و E-value وحسابات التحضير المعقم وغير المعقم.",
            tag = "مدمج بالكامل",
            isMissingAlert = false
        ),
        // Explicit Reference Gaps flagged for user provisioning in the Reference Gap Center
        ReferenceEntryEntity(
            refId = "ref_gap_yemen_edl",
            subjectAr = "نواقص المراجع — اليمن",
            title = "الدليل الوطني للأدوية الأساسية في اليمن (Yemen National Essential Medicines List — Latest PDF)",
            descriptionAr = "نحتاج تزويدنا بالنسخة الرسمية الأحدث من الدليل الوطني للأدوية الأساسية وقوائم التسعير والبدائل المسجلة بالهيئة العليا للأدوية (صنعاء/عدن).",
            tag = "ناقص — يُرجى التزويد",
            isMissingAlert = true
        ),
        ReferenceEntryEntity(
            refId = "ref_gap_gcc_formulary",
            subjectAr = "نواقص المراجع — الخليج",
            title = "Saudi SFDA Formulary & GCC Unified Drug Pricing / Law Updates (2025–2026)",
            descriptionAr = "يُوصى بتزويد التطبيق بتحديثات لوائح نظام المنشآت والمستحضرات الصيدلانية السعودي وقوائم الأدوية المراقبة في الخليج.",
            tag = "ناقص — يُرجى التزويد",
            isMissingAlert = true
        ),
        ReferenceEntryEntity(
            refId = "ref_gap_micro_org",
            subjectAr = "نواقص المراجع — المواد التأسيسية",
            title = "Comprehensive Pharmacy Organic Chemistry & Medical Microbiology Full Notes/Banks",
            descriptionAr = "بنك الأسئلة الحالي في العضوية والأحياء الدقيقة يعتمد على ملحق تأسيسي (12–13 سؤالاً/مادة)؛ يُفضّل تزويدنا بمذكرات جامعية أو بنوك إضافية لبلوغ +100 سؤال.",
            tag = "ناقص — للتوسعة",
            isMissingAlert = true
        )
    )

    private fun mcq(
        id: String,
        subject: AcademicSubject,
        stemEn: String,
        stemAr: String,
        a: Pair<String, String>,
        b: Pair<String, String>,
        c: Pair<String, String>,
        d: Pair<String, String>,
        correct: String,
        rationaleEn: String,
        rationaleAr: String,
        citation: String,
        hintAr: String = "",
        tracks: List<String> = listOf("YEMEN_SANAA", "YEMEN_ADEN", "KSA_SPLE")
    ): QuestionItem = QuestionItem(
        id = id,
        subject = subject,
        fipCluster = when (subject) {
            AcademicSubject.RX_READING -> FipCluster.PHARMACEUTICAL_CARE
            AcademicSubject.LAB_VALUES -> FipCluster.PHARMACEUTICAL_CARE
            AcademicSubject.OTC_CASES -> FipCluster.PUBLIC_HEALTH
            else -> FipCluster.PHARMACEUTICAL_CARE
        },
        fipDomain = if (subject == AcademicSubject.RX_READING) "2.2 Safe dispensing" else "1.2 Pharmaceutical sciences",
        examTracks = tracks,
        bloomLevel = "application",
        difficulty = "medium",
        hasCalculation = subject == AcademicSubject.CALCULATIONS,
        stemEn = stemEn,
        stemArSummary = stemAr,
        optionA = a.first,
        optionB = b.first,
        optionC = c.first,
        optionD = d.first,
        correctKey = correct,
        rationaleCorrectEn = rationaleEn,
        rationaleCorrectAr = rationaleAr,
        referenceCitation = citation,
        verificationStatus = ContentReviewStatus.APPROVED,
        options = listOf(
            QuestionOption("A", a.first, a.second),
            QuestionOption("B", b.first, b.second),
            QuestionOption("C", c.first, c.second),
            QuestionOption("D", d.first, d.second)
        ),
        source = citation,
        hintAr = hintAr
    )

    private val organicChemQuestions = listOf(
        mcq(
            id = "SUP-ORG-01",
            subject = AcademicSubject.ORGANIC_CHEM,
            stemEn = "Which hybridization state of carbon produces linear geometry with a 180° bond angle (as in ethinyl estradiol's terminal alkyne)?",
            stemAr = "ما نوع تهجين ذرة الكربون الذي يعطي شكلاً خطياً بزاوية ربط 180° (كما في مجموعة الألكاين الطرفية لإيثينيل إستراديول)؟",
            a = "sp" to "تهجين sp (خطي 180°)",
            b = "sp2" to "تهجين sp2 (مثلث مسطح 120°)",
            c = "sp3" to "تهجين sp3 (رباعي الأوجه 109.5°)",
            d = "dsp3" to "تهجين dsp3",
            correct = "A",
            rationaleEn = "Triple-bonded alkynes contain sp-hybridized carbons with 180° linear geometry, which prevents rapid hepatic 17-alpha oxidation of ethinyl estradiol.",
            rationaleAr = "ذرة الكربون ذات الرابطة الثلاثية تهجينها sp وزاويتها 180°، وهي المسؤولة عن منع أكسدة الإستروجين الكبدية السريعة في إيثينيل إستراديول.",
            citation = "Pharmaceutical Organic Chemistry — Solomons / Wilson & Gisvold",
            hintAr = "تذكّر الرابطة الثلاثية C≡C."
        ),
        mcq(
            id = "SUP-ORG-02",
            subject = AcademicSubject.ORGANIC_CHEM,
            stemEn = "Which functional group makes a drug molecule markedly more acidic than an alcohol because of resonance stabilization of its conjugate base?",
            stemAr = "أي مجموعة وظيفية تجعل الدواء أكثر حمضية بكثير من الكحول بسبب استقرار الرنين لقاعدته المرافقة؟",
            a = "Primary amine (-NH2)" to "أمين أولي",
            b = "Carboxylic acid (-COOH)" to "حمض كربوكسيلي (-COOH)",
            c = "Ether (-O-)" to "إيثر",
            d = "Alkane (-CH3)" to "ألكان",
            correct = "B",
            rationaleEn = "Carboxylate anions (R-COO−) delocalize the negative charge equally over two electronegative oxygen atoms, giving pKa ~3–5 vs ~16 for alcohols.",
            rationaleAr = "أيون الكربوكسيلات يوزع الشحنة السالبة بالرنين على ذرتي أكسجين، مما يعطي pKa حوالي 3–5 مقارنة بـ 16 للكحولات.",
            citation = "Pharmaceutical Organic Chemistry — Acid-Base & pKa"
        ),
        mcq(
            id = "SUP-ORG-03",
            subject = AcademicSubject.ORGANIC_CHEM,
            stemEn = "According to the Cahn-Ingold-Prelog (CIP) priority rules, which substituent has the HIGHEST priority around a chiral center?",
            stemAr = "وفق قواعد أولوية كان-إنغولد-بريلوغ (CIP) لتحديد التماثل الفراغي R/S، أي مجموعة لها الأولوية الأعلى حول المركز الكيرالي؟",
            a = "-OH" to "مجموعة الهيدروكسيل -OH",
            b = "-Cl" to "ذرة الكلور -Cl",
            c = "-Br" to "ذرة البروم -Br",
            d = "-NH2" to "مجموعة الأمين -NH2",
            correct = "C",
            rationaleEn = "CIP assigns priority strictly by atomic number of the atom directly attached to the chiral carbon: Br (35) > Cl (17) > O (8) > N (7).",
            rationaleAr = "الأولوية حسب العدد الذري المباشر: البروم Br (35) > الكلور Cl (17) > الأكسجين O (8) > النيتروجين N (7).",
            citation = "Stereochemistry in Medicinal & Organic Chemistry"
        ),
        mcq(
            id = "SUP-ORG-04",
            subject = AcademicSubject.ORGANIC_CHEM,
            stemEn = "A 50:50 equimolar mixture of two enantiomers (such as R- and S-ibuprofen) that shows zero net optical rotation is called:",
            stemAr = "المزيج المتساوي المولارية (50:50) من إنانتيومرين (مثل R و S إيبوبروفين) الذي لا يسبب أي دوران ضوئي صافي يُسمى:",
            a = "Meso compound" to "مركب ميزو",
            b = "Racemic mixture (racemate)" to "مزيج راسيمي (Racemate)",
            c = "Diastereomeric pair" to "دياستيريومير",
            d = "Structural isomer" to "متصاوغ بنائي",
            correct = "B",
            rationaleEn = "Equal and opposite optical rotations (+α and −α) cancel out in a racemic mixture; biologically, S-ibuprofen is the active enantiomer while R undergoes chiral inversion.",
            rationaleAr = "المزيج الراسيمي يلغي فيه كل متصاوغ الدوران الضوئي للآخر؛ عملياً S-إيبوبروفين هو النشط صيدلانياً.",
            citation = "Organic Stereochemistry — Racemates"
        ),
        mcq(
            id = "SUP-ORG-05",
            subject = AcademicSubject.ORGANIC_CHEM,
            stemEn = "Why do amides resist hydrolysis much more strongly than esters in aqueous pharmaceutical formulations (e.g., lidocaine vs procaine)?",
            stemAr = "لماذا تقاوم الأميدات التحلل المائي أكثر بكثير من الإسترات في المستحضرات المائية (مثل ليدوكائين مقابل بروكائين)؟",
            a = "Nitrogen donates its lone pair better into C=O, reducing carbonyl electrophilicity" to "منح النيتروجين لزوج الإلكترونات يقلل إلكتروفيلية الكربونيل بالرنين",
            b = "Amides have higher molecular weight" to "لأن الأميدات أثقل وزناً",
            c = "Esters have triple bonds" to "لأن الإسترات تحوي روابط ثلاثية",
            d = "Amides cannot form hydrogen bonds" to "لأن الأميدات لا تشكل روابط هيدروجينية",
            correct = "A",
            rationaleEn = "Nitrogen is less electronegative than oxygen, so the amide C-N bond has substantial double-bond character (~40%), stabilizing the carbonyl against nucleophilic water attack.",
            rationaleAr = "النيتروجين أقل كهرسلبية من الأكسجين فيشارك زوجه الإلكتروني بفعالية مع الكربونيل، مما يمنح الرابطة C-N صفة ثنائية ويبطئ التحلل.",
            citation = "Pharmaceutical Organic Chemistry — Carbonyl Reactivity"
        ),
        mcq(
            id = "SUP-ORG-06",
            subject = AcademicSubject.ORGANIC_CHEM,
            stemEn = "Which aromatic ring classification describes pyridine (1 N atom) and pyrimidine (2 N atoms, core of fluorouracil and trimethoprim)?",
            stemAr = "أي وصف ينطبق على حلقة البيريدين (ذرة نيتروجين واحدة) والبيريميدين (ذرتا نيتروجين في الفلورويوراسيل والتريميثوبريم)؟",
            a = "Aliphatic cycloalkanes" to "ألكانات حلقية أليفاتية",
            b = "Pi-deficient 6-membered heteroaromatic rings" to "حلقات عطرية غير متجانسة سداسية فقيرة بالإلكترونات",
            c = "5-membered pyrrole rings" to "حلقات خماسية غنية بالإلكترونات",
            d = "Non-planar steroids" to "ستيرويدات غير مستوية",
            correct = "B",
            rationaleEn = "The sp2 pyridine-like nitrogen withdraws electron density inductively and by resonance, making 6-membered N-heterocycles pi-deficient and resistant to electrophilic aromatic substitution.",
            rationaleAr = "ذرة النيتروجين المهجنة sp2 تسحب الكثافة الإلكترونية فتجعل الحلقات السداسية غير المتجانسة فقيرة بالإلكترونات.",
            citation = "Heterocyclic Organic Chemistry in Drug Design"
        ),
        mcq(
            id = "SUP-ORG-07",
            subject = AcademicSubject.ORGANIC_CHEM,
            stemEn = "Phenolic drugs (such as epinephrine and propofol) readily undergo which degradation reaction upon exposure to light and oxygen?",
            stemAr = "الأدوية الفينولية (مثل الإبينفرين والبروبوفول) تتعرض بسهولة لأي تفاعل تحلل عند التعرض للضوء والأكسجين؟",
            a = "Saponification" to "تصبن",
            b = "Free-radical oxidation forming colored quinones" to "أكسدة جذرية حرة مكونة كينونات ملونة",
            c = "Decarboxylation" to "نزع الكربوكسيل",
            d = "Hydrogenation" to "هدرجة",
            correct = "B",
            rationaleEn = "Electron-rich phenols easily donate an H-atom to form stabilized phenoxy radicals and oxidize to quinones (pink/brown discoloration in adrenaline).",
            rationaleAr = "الفينولات الغنية بالإلكترونات تتأكسد بسهولة إلى كينونات ملونة، لذا تُضاف مضادات الأكسدة مثل ميتابيسلفيت الصوديوم.",
            citation = "Pharmaceutical Stability & Organic Oxidation"
        ),
        mcq(
            id = "SUP-ORG-08",
            subject = AcademicSubject.ORGANIC_CHEM,
            stemEn = "Which reaction converts an acid chloride plus an alcohol into a pharmaceutically useful ester prodrug?",
            stemAr = "أي تفاعل يحوّل كلوريد الحمض مع الكحول إلى دواء أولي إستري (Prodrug Ester)؟",
            a = "Nucleophilic acyl substitution" to "استبدال أسيلي نيوكليوفيلي",
            b = "Electrophilic addition to alkane" to "إضافة إلكتروفيلية للألكان",
            c = "Aldol condensation" to "تكاثف ألدول",
            d = "Diels-Alder cycloaddition" to "تفاعل ديلز-ألدر",
            correct = "A",
            rationaleEn = "Alcohol oxygen attacks the electrophilic acyl chloride carbonyl via nucleophilic acyl substitution, displacing Cl− to form the ester.",
            rationaleAr = "يهاجم الكحول كربونيل كلوريد الحمض في تفاعل استبدال أسيلي نيوكليوفيلي لتكوين الإستر.",
            citation = "Medicinal & Organic Synthesis Basics"
        ),
        mcq(
            id = "SUP-ORG-09",
            subject = AcademicSubject.ORGANIC_CHEM,
            stemEn = "According to Hückel's rule for aromaticity, a planar conjugated monocyclic ring must possess how many pi electrons?",
            stemAr = "وفق قاعدة هوكل (Hückel) للعطرية، كم عدد إلكترونات باي (π) اللازم في الحلقة المستوية المترافقة؟",
            a = "4n pi electrons" to "4n إلكترون باي",
            b = "4n + 2 pi electrons" to "4n + 2 إلكترون باي (مثل 6 أو 10)",
            c = "2n + 1 pi electrons" to "2n + 1 إلكترون باي",
            d = "Always 8 pi electrons" to "دائماً 8 إلكترونات باي",
            correct = "B",
            rationaleEn = "Planar, fully conjugated cyclic rings with (4n + 2) pi electrons (e.g., benzene = 6, naphthalene = 10) satisfy Hückel aromaticity.",
            rationaleAr = "تشترط قاعدة هوكل وجود (4n + 2) إلكترون باي في حلقة مستوية مترافقة بالكامل.",
            citation = "Pharmaceutical Organic Chemistry"
        ),
        mcq(
            id = "SUP-ORG-10",
            subject = AcademicSubject.ORGANIC_CHEM,
            stemEn = "Which intramolecular interaction explains why salicylic acid is ~17x stronger an acid than para-hydroxybenzoic acid?",
            stemAr = "ما التفاعل الجزيئي الداخلي الذي يفسر أن حمض الساليسيليك (أورثو) أقوى حمضية بنحو 17 مرة من نظيره بارا-هيدروكسي بنزويك؟",
            a = "Intramolecular hydrogen bonding stabilizing the salicylate anion" to "رابطة هيدروجينية داخلية تستقر معها أيونات الساليسيلات",
            b = "Covalent dimerization" to "ترابط تساهمي ثنائي",
            c = "Hyperconjugation with a methyl group" to "فرط الترافق مع ميثيل",
            d = "Steric hindrance of the benzene ring" to "إعاقة فراغية للحلقة",
            correct = "A",
            rationaleEn = "The ortho -OH group forms a strong 6-membered intramolecular H-bond with the carboxylate anion, markedly lowering pKa to ~2.97.",
            rationaleAr = "تشكل مجموعة -OH في موضع أورثو رابطة هيدروجينية داخلية مع أنيون الكربوكسيلات فتثبته وترفع الحمضية.",
            citation = "Organic & Physical Pharmacy — Ortho Effect"
        )
    )

    private val microbiologyQuestions = listOf(
        mcq(
            id = "SUP-MIC-01",
            subject = AcademicSubject.MICROBIOLOGY,
            stemEn = "Which structural feature distinguishes Gram-negative bacteria from Gram-positive bacteria and confers intrinsic resistance to vancomycin?",
            stemAr = "ما السمة البنيوية التي تميز البكتيريا سالبة الجرام عن موجبة الجرام وتمنحها مقاومة طبيعية للفانكومايسين؟",
            a = "Thick 40-layer peptidoglycan wall" to "جدار ببتيدوغليكان سميك جداً",
            b = "Outer lipopolysaccharide (LPS) membrane with narrow porins" to "غشاء خارجي من عديد السكاريد الدهني LPS مع مسام ضيقة",
            c = "Teichoic acids in the capsule" to "أحماض التيكويك",
            d = "70S ribosomal subunit" to "ريبوسومات 70S",
            correct = "B",
            rationaleEn = "Large glycopeptides like vancomycin (~1450 Da) cannot cross the Gram-negative outer LPS membrane porins to reach D-Ala-D-Ala peptidoglycan precursors.",
            rationaleAr = "الغشاء الخارجي LPS يمنع مرور جزيئات الفانكومايسين الكبيرة إلى طبقة الببتيدوغليكان.",
            citation = "Jawetz, Melnick & Adelberg's Medical Microbiology"
        ),
        mcq(
            id = "SUP-MIC-02",
            subject = AcademicSubject.MICROBIOLOGY,
            stemEn = "Which immunoglobulin is the FIRST antibody produced during an acute primary infection and forms pentamers efficient at complement activation?",
            stemAr = "أي جسم مضاد (Immunoglobulin) يُفرز أولاً في العدوى الحادة الأولية ويشكل خماسيات نشطة جداً في تفعيل المتممة؟",
            a = "IgG" to "IgG",
            b = "IgA" to "IgA",
            c = "IgM" to "IgM (الخماسي — علامة العدوى الحادة)",
            d = "IgE" to "IgE",
            correct = "C",
            rationaleEn = "Pentameric IgM appears first in primary immune responses and does NOT cross the placenta (unlike monomeric IgG).",
            rationaleAr = "IgM هو أول جسم مضاد ينتجه الجسم في العدوى الحادة ولا يعبر المشيمة، بخلاف IgG الذي يعبرها.",
            citation = "Medical Microbiology & Immunology"
        ),
        mcq(
            id = "SUP-MIC-03",
            subject = AcademicSubject.MICROBIOLOGY,
            stemEn = "Which bacterial toxin cleaves SNARE proteins to block acetylcholine release at the neuromuscular junction, causing flaccid paralysis?",
            stemAr = "أي سم بكتيري يقطع بروتينات SNARE ليمنع إفراز الأستيل كولين في الوصل العصبي العضلي مسبباً شللاً رخواً؟",
            a = "Tetanus toxin (tetanospasmin)" to "سم التيتانوس (شلل تشنجي)",
            b = "Botulinum toxin (Clostridium botulinum)" to "سم البوتولينوم (Clostridium botulinum)",
            c = "Cholera toxin" to "سم الكوليرا",
            d = "Diphtheria toxin" to "سم الدفتيريا",
            correct = "B",
            rationaleEn = "Botulinum toxin blocks excitatory ACh release peripherally (flaccid paralysis), whereas tetanus toxin blocks inhibitory GABA/glycine in the CNS (spastic paralysis).",
            rationaleAr = "سم البوتولينوم يمنع إفراز الأستيل كولين فيسبب شللاً رخواً، بينما التيتانوس يمنع GABA فيسبب تشنجاً.",
            citation = "Medical Microbiology — Bacterial Exotoxins"
        ),
        mcq(
            id = "SUP-MIC-04",
            subject = AcademicSubject.MICROBIOLOGY,
            stemEn = "Which standard moist-heat autoclave sterilization parameters ensure destruction of heat-resistant bacterial endospores (e.g., Geobacillus stearothermophilus)?",
            stemAr = "ما شروط التعقيم القياسية بالبخار المضغوط (الأوتوكلاف) لضمان القضاء على الأبواغ البكتيرية المقاومة للحرارة؟",
            a = "100°C for 10 minutes at 1 atm" to "100°م لمدة 10 دقائق",
            b = "121°C for 15–20 minutes at 15 psi (103 kPa)" to "121°م لمدة 15–20 دقيقة تحت ضغط 15 psi",
            c = "72°C for 15 seconds" to "72°م لمدة 15 ثانية (بسترة)",
            d = "60°C for 30 minutes" to "60°م لمدة 30 دقيقة",
            correct = "B",
            rationaleEn = "Pressurized steam at 121°C (15 psi) for 15–20 minutes denatures proteins and kills endospores; Geobacillus stearothermophilus serves as the biological indicator.",
            rationaleAr = "الأوتوكلاف القياسي يعمل عند 121°م وضغط 15 رطل/بوصة² لمدة 15–20 دقيقة لقتل الأبواغ البكتيرية.",
            citation = "USP <1229> & Pharmaceutical Microbiology"
        ),
        mcq(
            id = "SUP-MIC-05",
            subject = AcademicSubject.MICROBIOLOGY,
            stemEn = "Which organism causes pseudomembranous colitis following broad-spectrum clindamycin or fluoroquinolone therapy and produces Toxins A and B?",
            stemAr = "أي بكتيريا تسبب التهاب القولون الغشائي الكاذب بعد استخدام كليندامايسين أو الفلوروكينولونات وتفرز السموم A و B؟",
            a = "Helicobacter pylori" to "جرثومة المعدة H. pylori",
            b = "Clostridioides difficile" to "المطثية العسيرة C. difficile",
            c = "Salmonella typhi" to "السالمونيلا",
            d = "Campylobacter jejuni" to "كامبيلوباكتر",
            correct = "B",
            rationaleEn = "C. difficile overgrows when normal colonic flora are disrupted; first-line treatment in current guidelines is oral fidaxomicin or oral vancomycin (metronidazole reserved).",
            rationaleAr = "تتكاثر المطثية العسيرة عند القضاء على الفلورا المعوية وتُعالج بالفانكومايسين الفموي أو فيداكسومايسين.",
            citation = "IDSA C. difficile Guidelines & Microbiology"
        ),
        mcq(
            id = "SUP-MIC-06",
            subject = AcademicSubject.MICROBIOLOGY,
            stemEn = "Which cell wall lipid gives Mycobacterium tuberculosis acid-fast staining characteristics (Ziehl-Neelsen positive)?",
            stemAr = "أي مكون دهني في جدار المتفطرة السلية (TB) يمنحها صبغة مقاومة للأحماض في فحص تسيل-نيلسن؟",
            a = "Lipopolysaccharide" to "LPS",
            b = "Mycolic acids" to "أحماض الميكوليك (Mycolic acids)",
            c = "Ergosterol" to "إرغوستيرول (في الفطريات)",
            d = "Chitin" to "كيتين",
            correct = "B",
            rationaleEn = "Long-chain mycolic acids retain carbolfuchsin dye despite acid-alcohol decolorization; isoniazid inhibits mycolic acid synthesis.",
            rationaleAr = "أحماض الميكوليك تجعل جدار بكتيريا السل مقاوماً لإزالة الصبغة بالحمض، ويثبط الأيزونيازيد تصنيعها.",
            citation = "Medical Microbiology — Mycobacteria"
        ),
        mcq(
            id = "SUP-MIC-07",
            subject = AcademicSubject.MICROBIOLOGY,
            stemEn = "Type I immediate hypersensitivity reactions (anaphylaxis to penicillin) are mediated by cross-linking of which antibody on mast cells and basophils?",
            stemAr = "تفاعلات فرط التحسس الفوري من النوع الأول (مثل صدمة البنسلين) تحدث عبر ارتباط أي جسم مضاد بالخلايا البدينة؟",
            a = "IgG" to "IgG",
            b = "IgM" to "IgM",
            c = "IgE" to "IgE (إفراز الهيستامين والليوكوترينات)",
            d = "IgA" to "IgA",
            correct = "C",
            rationaleEn = "Allergen cross-linking of FcεRI-bound IgE triggers rapid mast cell degranulation (histamine, tryptase, leukotrienes); treat anaphylaxis immediately with IM epinephrine.",
            rationaleAr = "تفاعل النوع الأول يعتمد على IgE وإطلاق الهيستامين، وعلاجه الإسعافي الأول هو الإبينفرين العضلي.",
            citation = "Clinical Immunology & Pharmacy Practice"
        ),
        mcq(
            id = "SUP-MIC-08",
            subject = AcademicSubject.MICROBIOLOGY,
            stemEn = "Which enzyme converts viral RNA into double-stranded DNA in HIV replication and is inhibited by tenofovir and lamivudine?",
            stemAr = "أي إنزيم يحوّل الحمض النووي الفيروسي RNA إلى DNA في فيروس HIV وتثبطه أدوية تينوفوفير ولاميفودين؟",
            a = "Neuraminidase" to "نورامينيداز",
            b = "Reverse transcriptase" to "النسخ العكسي (Reverse Transcriptase)",
            c = "Integrase" to "إنتغريز",
            d = "RNA polymerase II" to "بوليميراز RNA",
            correct = "B",
            rationaleEn = "Nucleoside/nucleotide reverse transcriptase inhibitors (NRTIs like tenofovir/lamivudine) act as chain terminators for HIV reverse transcriptase.",
            rationaleAr = "مثبطات إنزيم النسخ العكسي النيوكليوزيدية NRTIs توقف استطالة سلسلة DNA الفيروسية.",
            citation = "Medical Virology — Antiretrovirals"
        ),
        mcq(
            id = "SUP-MIC-09",
            subject = AcademicSubject.MICROBIOLOGY,
            stemEn = "Which fungal cell membrane sterol is targeted by azoles (inhibiting 14-alpha-demethylase) and amphotericin B?",
            stemAr = "أي مركب ستيرولي في غشاء الخلية الفطرية تستهدفه مضادات الأزولات (بتثبيط 14-ألفا ديميثيليز) والأمفوتيريسين ب؟",
            a = "Cholesterol" to "الكوليسترول",
            b = "Ergosterol" to "الإرغوستيرول (Ergosterol)",
            c = "Peptidoglycan" to "ببتيدوغليكان",
            d = "Squalene epoxide" to "إيبوكسيد السكوالين",
            correct = "B",
            rationaleEn = "Fungi utilize ergosterol instead of human cholesterol; azoles inhibit ergosterol synthesis while amphotericin B binds ergosterol to form membrane pores.",
            rationaleAr = "غشاء الفطريات يعتمد على الإرغوستيرول بدلاً من الكوليسترول، ما يمنح انتقائية للأزولات والأمفوتيريسين.",
            citation = "Medical Mycology & Antifungal Pharmacology"
        ),
        mcq(
            id = "SUP-MIC-10",
            subject = AcademicSubject.MICROBIOLOGY,
            stemEn = "Which bacteria lack a rigid peptidoglycan cell wall and are therefore naturally resistant to ALL beta-lactam antibiotics?",
            stemAr = "أي بكتيريا تفتقر تماماً إلى جدار خلوي من الببتيدوغليكان ولذلك فهي مقاومة طبيعياً لجميع مضادات البيتالاكتام؟",
            a = "Streptococcus pneumoniae" to "المكورات الرئوية",
            b = "Mycoplasma pneumoniae" to "المفطورة الرئوية (Mycoplasma)",
            c = "Staphylococcus aureus" to "المكورات العنقودية الذهبية",
            d = "Pseudomonas aeruginosa" to "الزائفة الزنجارية",
            correct = "B",
            rationaleEn = "Mycoplasma species lack a cell wall (membrane contains sterols) and cause atypical pneumonia; treat with macrolides or tetracyclines, NOT penicillins.",
            rationaleAr = "المفطورة الرئوية بلا جدار خلوي، فتُعالج بالماكروليدات أو الدوكسيسيكلين ولا تستجيب للبنسلينات.",
            citation = "Jawetz Medical Microbiology"
        )
    )

    private val rxReadingQuestions = listOf(
        mcq(
            id = "SUP-RX-01",
            subject = AcademicSubject.RX_READING,
            stemEn = "On a prescription, why is the abbreviation 'U' (for units of insulin) prohibited by ISMP and Joint Commission safety standards?",
            stemAr = "لماذا يُحظر استخدام الاختصار 'U' (لوحدات الأنسولين) في الوصفات الطبية وفق معايير السلامة الدوائية ISMP؟",
            a = "It can be misread as '0', '4', or 'cc' causing a 10-fold insulin overdose" to "قد يُقرأ كـ 0 أو 4 فيضاعف الجرعة 10 أضعاف (10U تُقرأ 100)",
            b = "It is only for veterinary prescriptions" to "لأنه خاص بالوصفات البيطرية",
            c = "It means subcutaneous route" to "لأنه يعني تحت الجلد",
            d = "It stands for Micrograms" to "لأنه يعني ميكروغرام",
            correct = "A",
            rationaleEn = "Writing '10U' can easily look like '100' or '104' units, risking fatal hypoglycemia; always write the full word 'units'.",
            rationaleAr = "كتابة 10U قد تُقرأ 100 وحدة وتسبب هبوط سكر مميتاً؛ يجب كتابة كلمة units كاملة.",
            citation = "ISMP Error-Prone Abbreviations List",
            hintAr = "فكّر في أخطاء الجرعة العشرية مع الأنسولين."
        ),
        mcq(
            id = "SUP-RX-02",
            subject = AcademicSubject.RX_READING,
            stemEn = "A handwritten prescription states 'QD' for digoxin. Why should 'QD' be avoided and what does it mean?",
            stemAr = "ورد في وصفة مكتوبة بخط اليد الاختصار 'QD' لدواء الديجوكسين؛ لماذا يُمنع استخدامه وما معناه؟",
            a = "Every 4 hours; misread as Q6H" to "كل 4 ساعات",
            b = "Once daily; easily misread as QID (4 times daily) or OD (right eye)" to "مرة يومياً؛ قد يُقرأ خطأً QID (4 مرات يومياً) أو OD (العين اليمنى)",
            c = "Every other day; misread as once weekly" to "يوماً بعد يوم",
            d = "Before meals; misread as after meals" to "قبل الأكل",
            correct = "B",
            rationaleEn = "QD (once daily) and QOD (every other day) are error-prone abbreviations because dots/strokes look like QID (four times daily); write 'once daily'.",
            rationaleAr = "QD تعني مرة يومياً وقد تتشابه خطياً مع QID فتسبب 4 أضعاف الجرعة (تسمم ديجوكسين خطير).",
            citation = "ISMP Do-Not-Use List & Joint Commission"
        ),
        mcq(
            id = "SUP-RX-03",
            subject = AcademicSubject.RX_READING,
            stemEn = "A pharmacist receives a prescription for Methotrexate 10 mg DAILY for rheumatoid arthritis. What is the immediate mandatory action?",
            stemAr = "استلم الصيدلي وصفة: Methotrexate 10 mg يومياً لالتهاب المفاصل الروماتويدي. ما الإجراء الفوري الإلزامي؟",
            a = "Dispense 30 tablets with meals" to "صرف 30 قرصاً مع الطعام",
            b = "HOLD dispensing and call prescriber immediately — RA dosing is ONCE WEEKLY, daily dosing is a potentially fatal overdose" to "إيقاف الصرف فوراً والاتصال بالطبيب — جرعة الروماتويد أسبوعية واليومية قاتلة",
            c = "Substitute with folic acid alone" to "استبداله بحمض الفوليك فقط",
            d = "Split into 5 mg twice daily" to "تقسيمه إلى مرتين يومياً",
            correct = "B",
            rationaleEn = "For non-oncologic indications (RA, psoriasis), methotrexate MUST be taken ONCE WEEKLY; mistaken daily dispensing is an ISMP Top-10 fatal high-alert medication error.",
            rationaleAr = "الميثوتريكسات في الروماتويد والصدفية يُصرف مرة واحدة أسبوعياً فقط؛ صرفه يومياً يسبب سمية نخاع عظم قاتلة.",
            citation = "ISMP High-Alert Medications & Prescription Verification"
        ),
        mcq(
            id = "SUP-RX-04",
            subject = AcademicSubject.RX_READING,
            stemEn = "Which pair represents a classic Look-Alike Sound-Alike (LASA) confusion between a proton pump inhibitor and an atypical antipsychotic?",
            stemAr = "أي زوج يمثل خطأً شائعاً بين الأدوية المتشابهة في النطق والكتابة (LASA) بين مثبط مضخة البروتون ومضاد ذهان؟",
            a = "Losec (omeprazole) vs Lasix (furosemide)" to "لوسيك (أوميبرازول) مقابل لازيكس (فوروسيميد)",
            b = "Prilosec (omeprazole) vs Prozac (fluoxetine)" to "بريلوسيك مقابل بروزاك",
            c = "ZyPREXA (olanzapine) vs ZyrTEC (cetirizine)" to "زيبريكسا (أولانزابين) مقابل زيرتيك (سيتيريزين)",
            d = "Celebrex vs Celexa" to "سيليبريكس مقابل سيليكسا",
            correct = "C",
            rationaleEn = "ZyPREXA (olanzapine — antipsychotic) and ZyrTEC (cetirizine — antihistamine) are classic Tall-Man LASA look-alikes. Note also Losec/Lasix (diuretic vs PPI) and Celebrex/Celexa/Cerebyx.",
            rationaleAr = "ZyPREXA (مضاد ذهان) و ZyrTEC (مضاد هيستامين) من أشهر أزواج LASA؛ وكذلك Losec و Lasix.",
            citation = "FDA / ISMP Tall-Man Lettering Safety List"
        ),
        mcq(
            id = "SUP-RX-05",
            subject = AcademicSubject.RX_READING,
            stemEn = "What do the Latin prescription abbreviations 'gtt ii OD q4h' instruct the patient to do?",
            stemAr = "ماذا تعني هذه التعليمات اللاتينية في وصفة: 'gtt ii OD q4h'؟",
            a = "2 drops in the LEFT ear every 4 hours" to "قطرتان في الأذن اليسرى كل 4 ساعات",
            b = "2 drops in the RIGHT eye every 4 hours" to "قطرتان في العين اليمنى كل 4 ساعات",
            c = "2 tablets by mouth once daily" to "قرصان فموياً مرة يومياً",
            d = "2 drops in BOTH eyes at bedtime" to "قطرتان في كلتا العينين قبل النوم",
            correct = "B",
            rationaleEn = "gtt = drops (guttae), ii = 2, OD = oculus dexter (right eye; OS = left eye, OU = both eyes; AD/AS/AU = ears), q4h = every 4 hours.",
            rationaleAr = "gtt = قطرة، ii = 2، OD = العين اليمنى (بينما OS اليسرى و OU كلتا العينين؛ و AD للأذن).",
            citation = "Prescription Reading & Sig Codes"
        ),
        mcq(
            id = "SUP-RX-06",
            subject = AcademicSubject.RX_READING,
            stemEn = "A prescription states '.5 mg Digoxin PO daily'. Why is '.5 mg' dangerous under ISMP safety rules?",
            stemAr = "تتضمن الوصفة عبارة '.5 mg Digoxin PO daily'. لماذا تُعد كتابة '.5 mg' خطراً وفق معايير السلامة؟",
            a = "Naked decimal point without a leading zero can be misread as '5 mg' (10-fold lethal overdose)" to "غياب الصفر البادئ (0.5) قد يجعلها تُقرأ 5 ملغ (جرعة مميتة 10 أضعاف)",
            b = "Digoxin cannot be given orally" to "الديجوكسين لا يُعطى فموياً",
            c = "mg should always be written as grams" to "يجب كتابة غرام",
            d = "PO means rectal" to "PO تعني شرجي",
            correct = "A",
            rationaleEn = "NEVER use a naked decimal (.5 mg) — always use a leading zero ('0.5 mg'). Conversely, NEVER use a trailing zero ('5.0 mg' may be read as '50 mg').",
            rationaleAr = "القاعدة: أضف صفراً قبل الفاصلة دائماً (0.5 mg) واحذف الصفر اللاحق (5 mg وليس 5.0 mg).",
            citation = "ISMP Trailing/Leading Zero Policy"
        ),
        mcq(
            id = "SUP-RX-07",
            subject = AcademicSubject.RX_READING,
            stemEn = "Which sig code stands for 'before meals' vs 'at bedtime'?",
            stemAr = "ما رمز الوصفة الذي يعني 'قبل الأكل' مقابل 'عند النوم'؟",
            a = "pc = before meals; prn = at bedtime" to "pc قبل الأكل، prn عند النوم",
            b = "ac = before meals; hs = at bedtime" to "ac قبل الأكل (ante cibum) و hs عند النوم (hora somni)",
            c = "stat = before meals; qid = at bedtime" to "stat قبل الأكل، qid عند النوم",
            d = "bid = before meals; tid = at bedtime" to "bid قبل الأكل، tid عند النوم",
            correct = "B",
            rationaleEn = "ac (ante cibum) = before meals; pc (post cibum) = after meals; hs (hora somni) = at bedtime; prn = as needed.",
            rationaleAr = "ac = قبل الأكل، pc = بعد الأكل، hs = عند النوم، prn = عند اللزوم.",
            citation = "Standard Pharmacy Prescription Abbreviations"
        ),
        mcq(
            id = "SUP-RX-08",
            subject = AcademicSubject.RX_READING,
            stemEn = "Look-alike dispensing error alert: Which drug pair could cause severe hypoglycemia if a non-diabetic patient receives the wrong medication?",
            stemAr = "تنبيه LASA خطير: أي زوج قد يسبب هبوط سكر شديداً إذا صُرف بالخطأ لمريض غير مصاب بالسكري؟",
            a = "Amaryl (glimepiride) vs Reminyl / Razadyne (galantamine)" to "أماريل (غليميبرايد للسكري) مقابل ريمينيل (للزهايمر)",
            b = "Paracetamol vs Ibuprofen" to "باراسيتامول مقابل إيبوبروفين",
            c = "Loratadine vs Cetirizine" to "لوراتادين مقابل سيتيريزين",
            d = "Atorvastatin vs Rosuvastatin" to "أتورفاستاتين مقابل روسوفاستاتين",
            correct = "A",
            rationaleEn = "Amaryl (glimepiride, sulfonylurea) vs Reminyl (galantamine) — and chlorpromazine vs chlorpropamide — are documented fatal LASA dispensing errors.",
            rationaleAr = "الخلط بين Amaryl (خافض سكر) و Reminyl (للزهايمر) من أشهر الحوادث الموثقة في قراءة الروشتات.",
            citation = "ISMP LASA Medication Safety Casebook"
        ),
        mcq(
            id = "SUP-RX-09",
            subject = AcademicSubject.RX_READING,
            stemEn = "A pediatric prescription orders 'Amoxicillin 250 mg/5 mL — give 1 tsp TID × 7 days'. What total volume is needed and what safer counseling applies?",
            stemAr = "وصفة أطفال: Amoxicillin 250 mg/5 mL، الجرعة 1 tsp TID لمدة 7 أيام. ما الحجم الإجمالي المطلوب وما النصيحة الأدق لقياس الجرعة؟",
            a = "105 mL; counsel caregivers to use an oral syringe (5 mL) rather than kitchen teaspoons" to "105 مل؛ توجيه الأهل لاستخدام سرنجة قياس فموية (5 مل) وليس ملعقة المطبخ",
            b = "70 mL; use any household spoon" to "70 مل؛ أي ملعقة منزلية",
            c = "150 mL; give once daily" to "150 مل؛ مرة يومياً",
            d = "35 mL; mix in milk bottle" to "35 مل؛ يخلط بالرضّاعة",
            correct = "A",
            rationaleEn = "5 mL × 3 doses/day × 7 days = 105 mL. Household teaspoons vary from 2.5 to 9 mL, so ISMP/AAP mandate mL-calibrated oral syringes.",
            rationaleAr = "الحجم = 5 × 3 × 7 = 105 مل. تختلف ملاعق المطبخ بشدة لذا يُنصح دائماً بمقياس أو سرنجة مليلترية.",
            citation = "AAP / ISMP Pediatric Liquid Dosing Safety"
        ),
        mcq(
            id = "SUP-RX-10",
            subject = AcademicSubject.RX_READING,
            stemEn = "In 'Tall-Man Lettering', why do pharmacy shelves label Hydralazine and Hydroxyzine as 'hydrALAZINE' and 'hydrOXYzine'?",
            stemAr = "لماذا تُكتب أسماء مثل Hydralazine و Hydroxyzine على رفوف الصيدلية بصيغة 'hydrALAZINE' و 'hydrOXYzine'؟",
            a = "To emphasize the differing syllable and prevent antihypertensive vs antihistamine mix-ups" to "لإبراز المقطع المختلف ومنع الخلط بين خافض الضغط ومضاد الهيستامين",
            b = "To indicate refrigerated storage" to "للدلالة على الحفظ بالثلاجة",
            c = "Because they are controlled narcotics" to "لأنها مواد مخدرة",
            d = "To show generic equivalence" to "للدلالة على التكافؤ الحيوي",
            correct = "A",
            rationaleEn = "Tall-Man lettering capitalizes the unique middle/suffix letters of look-alike drug names (e.g., DOPamine vs DOBUTamine, predniSONE vs prednisoLONE).",
            rationaleAr = "تضخيم الحروف المميزة (Tall-Man Lettering) يقلل أخطاء القراءة السريعة في الصيدلية والمستشفى.",
            citation = "FDA Name Differentiation Project"
        )
    )

    private val labValuesQuestions = listOf(
        mcq(
            id = "SUP-LAB-01",
            subject = AcademicSubject.LAB_VALUES,
            stemEn = "A patient on spironolactone + enalapril presents with serum Potassium (K+) = 6.2 mEq/L (normal 3.5–5.0 mEq/L) and peaked T waves. Which medication protects the myocardium FIRST?",
            stemAr = "مريض يتناول سبيرونولاكتون + إنالابريل أظهر فحصه بوتاسيوم الدم K+ = 6.2 mEq/L (الطبيعي 3.5–5.0) مع ذروة موجة T في التخطيط. ما الدواء الأول لحماية عضلة القلب؟",
            a = "IV Calcium Gluconate" to "غلوكونات الكالسيوم الوريدية (IV Calcium Gluconate)",
            b = "Oral Sodium Polystyrene Sulfonate alone" to "مبادل أيوني فموي فقط",
            c = "Oral Potassium Chloride" to "كلوريد البوتاسيوم",
            d = "Double the enalapril dose" to "مضاعفة الإنالابريل",
            correct = "A",
            rationaleEn = "IV Calcium Gluconate stabilizes cardiac myocyte membrane threshold immediately (within 1–3 min) without lowering serum K+, followed by insulin+dextrose to shift K+ intracellularly.",
            rationaleAr = "غلوكونات الكالسيوم الوريدية تحمي غشاء عضلة القلب فوراً، يتبعها الأنسولين + الدكستروز لإدخال البوتاسيوم للخلايا.",
            citation = "Clinical Lab Interpretation & Acute Hyperkalemia"
        ),
        mcq(
            id = "SUP-LAB-02",
            subject = AcademicSubject.LAB_VALUES,
            stemEn = "What is the standard target INR range for a patient taking warfarin for atrial fibrillation or DVT/PE?",
            stemAr = "ما النطاق الطبيعي المستهدف لفحص INR لمريض يتناول الوارفارين بسبب الرجفان الأذيني أو الجلطة الوريدية DVT/PE؟",
            a = "0.8 – 1.1" to "0.8 – 1.1 (الشخص السليم)",
            b = "2.0 – 3.0" to "2.0 – 3.0",
            c = "4.5 – 6.0" to "4.5 – 6.0",
            d = "0.2 – 0.5" to "0.2 – 0.5",
            correct = "B",
            rationaleEn = "Normal non-anticoagulated INR is ~0.8–1.1; standard warfarin target for AFib/DVT/PE is 2.0–3.0 (mechanical mitral valve is 2.5–3.5).",
            rationaleAr = "النطاق العلاجي القياسي للوارفارين هو INR 2.0–3.0 (وللصمام الميترالي الصناعي 2.5–3.5).",
            citation = "CHEST Antithrombotic Guidelines & Lab Values"
        ),
        mcq(
            id = "SUP-LAB-03",
            subject = AcademicSubject.LAB_VALUES,
            stemEn = "Which biomarker reflects average blood glucose over the past 2–3 months (normal < 5.7%; diabetes diagnosis ≥ 6.5%)?",
            stemAr = "أي فحص مخبري يعكس متوسط سكر الدم خلال آخر شهرين إلى ثلاثة أشهر (الطبيعي < 5.7% وتشخيص السكري ≥ 6.5%)؟",
            a = "Fasting Serum Insulin" to "الأنسولين الصائم",
            b = "Hemoglobin A1c (HbA1c)" to "الهيموغلوبين السكري التراكمي (HbA1c)",
            c = "Serum Amylase" to "الأميليز",
            d = "Uric Acid" to "حمض اليوريك",
            correct = "B",
            rationaleEn = "Glycated hemoglobin (HbA1c) mirrors ~90–120 day RBC lifespan glycemic exposure; note false lows in hemolytic anemia or recent transfusion.",
            rationaleAr = "الهيموغلوبين السكري التراكمي HbA1c يقيس السكر المرتبط بالهيموغلوبين خلال عمر كريات الدم الحمراء (~120 يوماً).",
            citation = "ADA Standards of Care in Diabetes — Diagnostics"
        ),
        mcq(
            id = "SUP-LAB-04",
            subject = AcademicSubject.LAB_VALUES,
            stemEn = "Which drug classically elevates BOTH AST/ALT liver transaminases AND requires baseline/symptom monitoring of LFTs (and CK if myopathy occurs)?",
            stemAr = "أي دواء قد يرفع إنزيمات الكبد AST/ALT ويتطلب مراقبة وظائف الكبد عند البدء، وفحص إنزيم العضلات CK عند حدوث ألم عضلي؟",
            a = "Atorvastatin (Statins)" to "أتورفاستاتين (الستاتينات)",
            b = "Loperamide" to "لوبيراميد",
            c = "Omeprazole" to "أوميبرازول",
            d = "Salbutamol inhaler" to "بخاخ سالبيوتامول",
            correct = "A",
            rationaleEn = "Statins require baseline ALT/AST; check Creatine Kinase (CK) if unexplained muscle pain/weakness develops (risk of rhabdomyolysis, especially with CYP3A4 inhibitors like clarithromycin).",
            rationaleAr = "الستاتينات تتطلب فحص إنزيمات الكبد مبدئياً وفحص CK عند ظهور آلام عضلية شديدة (خطر انحلال الربيدات).",
            citation = "ACC/AHA Lipid Guidelines & Drug-Induced Lab Changes"
        ),
        mcq(
            id = "SUP-LAB-05",
            subject = AcademicSubject.LAB_VALUES,
            stemEn = "A patient with hypertension develops hyperuricemia (Uric acid > 7.5 mg/dL) and an acute gout attack after starting a new medication. Which drug is the most likely culprit?",
            stemAr = "أصيب مريض ضغط بارتفاع حمض اليوريك (> 7.5 mg/dL) ونوبة نقرس حادة بعد بدء علاج جديد. أي دواء هو المتهم الأرجح؟",
            a = "Losartan" to "لوزارتان (يخفض اليوريك)",
            b = "Hydrochlorothiazide (Thiazide diuretic)" to "هيدروكلوروثيازيد (مدر ثيازيدي)",
            c = "Amlodipine" to "أملوديبين",
            d = "Allopurinol" to "ألوبيورينول",
            correct = "B",
            rationaleEn = "Thiazide and loop diuretics compete with uric acid tubular secretion, raising serum uric acid (hyperuricemia/gout), whereas losartan is uricosuric.",
            rationaleAr = "مدرات الثيازيد والعروة تنافس إفراز حمض اليوريك الكلوي فترفع مستواه بالدم وتثير نوبات النقرس.",
            citation = "Drug-Induced Laboratory Abnormalities"
        ),
        mcq(
            id = "SUP-LAB-06",
            subject = AcademicSubject.LAB_VALUES,
            stemEn = "A newborn develops unconjugated hyperbilirubinemia. Which lab panel + clinical threshold warns of sulfonamide or ceftriaxone displacement toxicity (kernicterus)?",
            stemAr = "ارتفاع البيليروبين غير المباشر في حديثي الولادة يحذر من صرف أي مضادات حيوية تزيح البيليروبين عن الألبومين مسببة اليرقان النووي (Kernicterus)؟",
            a = "Sulfamethoxazole (Co-trimoxazole) and Ceftriaxone" to "سلفاميثوكسازول وسيفترياكسون",
            b = "Amoxicillin and Cefuroxime" to "أموكسيسيلين وسيفوروكسيم",
            c = "Paracetamol" to "باراسيتامول",
            d = "Nystatin oral drops" to "نيستاتين",
            correct = "A",
            rationaleEn = "Both sulfonamides and ceftriaxone displace bilirubin from albumin binding sites in hyperbilirubinemic neonates, risking kernicterus (plus ceftriaxone-calcium precipitation).",
            rationaleAr = "السلفوناميدات والسيفترياكسون تزيح البيليروبين عن الألبومين في حديثي الولادة فيزداد خطر اليرقان النووي.",
            citation = "Pediatric Pharmacotherapy & Lab Safety"
        ),
        mcq(
            id = "SUP-LAB-07",
            subject = AcademicSubject.LAB_VALUES,
            stemEn = "What is the normal adult TSH (Thyroid-Stimulating Hormone) range, and what does an ELEVATED TSH with LOW Free T4 indicate?",
            stemAr = "ما النطاق الطبيعي لهرمون TSH لدى البالغين، وماذا يعني ارتفاع TSH مع انخفاض Free T4؟",
            a = "0.4 – 4.0 mIU/L; Primary Hypothyroidism (treat with levothyroxine)" to "0.4 – 4.0 mIU/L؛ قصور غدة درقية أولي (يُعالج بالليفوثيروكسين)",
            b = "10 – 20 mIU/L; Hyperthyroidism" to "10 – 20؛ فرط نشاط",
            c = "0.01 – 0.05 mIU/L; Normal" to "0.01 – 0.05؛ طبيعي",
            d = "0.4 – 4.0 mIU/L; Primary Hyperthyroidism" to "0.4 – 4.0؛ فرط نشاط أولي",
            correct = "A",
            rationaleEn = "Normal TSH is ~0.4–4.0 mIU/L. High TSH + low Free T4 = primary hypothyroidism (thyroid gland failure). Low TSH + high Free T4 = hyperthyroidism.",
            rationaleAr = "الطبيعي 0.4–4.0؛ ارتفاع TSH مع انخفاض T4 الحر يدل على قصور الدرقية الأولي.",
            citation = "ATA Thyroid Lab Interpretation"
        ),
        mcq(
            id = "SUP-LAB-08",
            subject = AcademicSubject.LAB_VALUES,
            stemEn = "Which lab abnormality (WBC/ANC) requires IMMEDIATE discontinuation of Clozapine (or Carbimazole/Methimazole with sore throat/fever)?",
            stemAr = "أي نتيجة فحص دم (WBC/ANC) تستوجب الإيقاف الفوري لدواء كلوزابين أو كاربيمازول عند ظهور حمى والتهاب حلق؟",
            a = "Mild thrombocytosis" to "ارتفاع طفيف بالصفائح",
            b = "Severe neutropenia / Agranulocytosis (ANC < 500–1000/mm³)" to "ندرة المحببات الحادة Agranulocytosis (انخفاض شديد في العدلات ANC)",
            c = "High HDL cholesterol" to "ارتفاع الكوليسترول النافع",
            d = "Normal hemoglobin 14 g/dL" to "هيموغلوبين طبيعي 14",
            correct = "B",
            rationaleEn = "Clozapine, methimazole/carbimazole, and deferiprone carry agranulocytosis warnings; monitor CBC/ANC and stop immediately if ANC drops severely or neutropenic fever appears.",
            rationaleAr = "كلوزابين وكاربيمازول قد يسببان ندرة المحببات المهددة للحياة؛ يجب فحص CBC عند ظهور حمى أو التهاب حلق وإيقاف الدواء فوراً.",
            citation = "FDA REMS & Hematology Lab Monitoring"
        ),
        mcq(
            id = "SUP-LAB-09",
            subject = AcademicSubject.LAB_VALUES,
            stemEn = "What is the normal adult Serum Creatinine (SCr) range and why must eGFR/CrCl be checked BEFORE dispensing metformin?",
            stemAr = "ما المدى الطبيعي للكرياتينين بالدم (SCr)، ولماذا يجب فحص وظائف الكلى eGFR قبل صرف الميتفورمين؟",
            a = "0.6 – 1.3 mg/dL; Metformin is contraindicated if eGFR < 30 mL/min/1.73m² due to lactic acidosis risk" to "0.6 – 1.3 mg/dL؛ يُمنع الميتفورمين إذا هبط eGFR دون 30 لخطر الحماض اللاكتيكي",
            b = "5.0 – 8.0 mg/dL; Causes hyperkalemia" to "5.0 – 8.0؛ يسبب فرط بوتاسيوم",
            c = "0.1 – 0.3 mg/dL; Causes hypertension" to "0.1 – 0.3؛ يرفع الضغط",
            d = "2.5 – 4.0 mg/dL; Causes hypoglycemia" to "2.5 – 4.0؛ يسبب هبوط سكر",
            correct = "A",
            rationaleEn = "Metformin is renally cleared unchanged; accumulation when eGFR < 30 mL/min/1.73m² markedly elevates risk of fatal metformin-associated lactic acidosis (MALA).",
            rationaleAr = "يُطرح الميتفورمين كلوياً؛ وعند هبوط eGFR تحت 30 يُمنع استخدامه لتجنب الحماض اللاكتيكي.",
            citation = "KDIGO / FDA Metformin Renal Dosing Labels"
        ),
        mcq(
            id = "SUP-LAB-10",
            subject = AcademicSubject.LAB_VALUES,
            stemEn = "Which serum electrolytes are depleted by loop diuretics (furosemide) and thiazides, risking arrhythmias especially with digoxin?",
            stemAr = "أي شوارد دموية تنخفض بفعل مدرات العروة (فوروسيميد) والثيازيدات مما يزيد سمية الديجوكسين واضطراب النظم؟",
            a = "Hyperkalemia & Hypermagnesemia" to "ارتفاع البوتاسيوم والمغنيسيوم",
            b = "Hypokalemia (K+ < 3.5 mEq/L) and Hypomagnesemia (Mg2+ < 1.7 mg/dL)" to "انخفاض البوتاسيوم (K+ < 3.5) والمغنيسيوم (Mg2+ < 1.7)",
            c = "Hypercalcemia with loop diuretics" to "ارتفاع الكالسيوم مع مدرات العروة",
            d = "Hypernatremia exclusively" to "ارتفاع الصوديوم فقط",
            correct = "B",
            rationaleEn = "Hypokalemia and hypomagnesemia sensitize cardiac Na+/K+-ATPase to digoxin binding, precipitating life-threatening digitalis arrhythmias.",
            rationaleAr = "نقص البوتاسيوم والمغنيسيوم يرفع ارتباط الديجوكسين بمضخة Na+/K+-ATPase ويضاعف سميته القلبية.",
            citation = "Clinical Lab Electrolytes & Cardiology"
        )
    )

    private val extraCalculationsQuestions = listOf(
        mcq(
            id = "SUP-CAL-01",
            subject = AcademicSubject.CALCULATIONS,
            stemEn = "Using Henderson-Hasselbalch (pH = pKa + log([A−]/[HA])), what fraction of a weak acid drug (pKa = 4.4) is unionized in gastric fluid at pH = 2.4?",
            stemAr = "باستخدام معادلة هندرسون-هاسلبالخ لدواء حمضي ضعيف (pKa = 4.4) في المعدة عند pH = 2.4، ما النسبة التقريبية للشكل غير المتأين؟",
            a = "About 50%" to "حوالي 50%",
            b = "About 99% (100:1 unionized:ionized)" to "حوالي 99% (نسبة غير المتأين للمتأين 100:1)",
            c = "About 1%" to "حوالي 1%",
            d = "About 10%" to "حوالي 10%",
            correct = "B",
            rationaleEn = "pH − pKa = 2.4 − 4.4 = −2, so [A−]/[HA] = 10^(−2) = 0.01 (1 ionized : 100 unionized → ~99% unionized, readily absorbed across lipid membranes).",
            rationaleAr = "الفرق −2 يعني نسبة المتأين لغير المتأين 1 إلى 100، أي 99% غير متأين يمتص بسهولة في المعدة.",
            citation = "Physical Pharmacy & Biopharmaceutics"
        ),
        mcq(
            id = "SUP-CAL-02",
            subject = AcademicSubject.CALCULATIONS,
            stemEn = "Prepare 100 g of an oil-in-water (O/W) emulsion requiring HLB = 12 using Tween 80 (HLB = 15) and Span 80 (HLB = 4.3). Approximately what % of the surfactant blend should be Tween 80?",
            stemAr = "لتحضير مستحلب O/W يتطلب HLB = 12 باستخدام Tween 80 (HLB=15) و Span 80 (HLB=4.3)، ما النسبة التقريبية المطلوبة من Tween 80؟",
            a = "28%" to "28%",
            b = "72%" to "72%",
            c = "50%" to "50%",
            d = "85%" to "85%",
            correct = "B",
            rationaleEn = "%Tween = (12 − 4.3) / (15 − 4.3) × 100 = 7.7 / 10.7 × 100 ≈ 72% Tween 80 and 28% Span 80.",
            rationaleAr = "نسبة Tween 80 = (12 − 4.3) ÷ (15 − 4.3) × 100 = 72% تقريباً.",
            citation = "Ansel's Pharmaceutical Calculations — HLB System"
        ),
        mcq(
            id = "SUP-CAL-03",
            subject = AcademicSubject.CALCULATIONS,
            stemEn = "A first-order antibiotic solution degrades with rate constant k = 0.00525 /month. What is its shelf life (t90, time to retain 90% potency)?",
            stemAr = "يتحلل محلول مضاد حيوي وفق الرتبة الأولى بثابت تحلل k = 0.00525 /شهر. ما مدة الصلاحية t90 (الزمن لبقاء 90% من الفعالية)؟",
            a = "10 months" to "10 أشهر",
            b = "20 months (t90 = 0.105 / k)" to "20 شهراً (t90 = 0.105 / k)",
            c = "50 months" to "50 شهراً",
            d = "132 months" to "132 شهراً",
            correct = "B",
            rationaleEn = "For first-order degradation, t90 = 0.105 / k = 0.105 / 0.00525 = 20 months.",
            rationaleAr = "معادلة عمر الصلاحية للرتبة الأولى: t90 = 0.105 ÷ k = 0.105 ÷ 0.00525 = 20 شهراً.",
            citation = "Pharmaceutical Kinetics & Stability"
        ),
        mcq(
            id = "SUP-CAL-04",
            subject = AcademicSubject.CALCULATIONS,
            stemEn = "Using Beer-Lambert Law (A = ε·b·c), if an analgesic solution has absorbance A = 0.60 in a 1 cm cuvette and absorptivity ε = 30 L/(g·cm), what is its concentration (g/L)?",
            stemAr = "وفق قانون بير-لامبرت (A = ε·b·c)، إذا كانت الامتصاصية A = 0.60 في خلية 1 سم ومعامل الامتصاص ε = 30، فما التركيز (g/L)؟",
            a = "0.02 g/L" to "0.02 غرام/لتر",
            b = "0.20 g/L" to "0.20 غرام/لتر",
            c = "18.0 g/L" to "18 غرام/لتر",
            d = "5.0 g/L" to "5 غرام/لتر",
            correct = "A",
            rationaleEn = "c = A / (ε × b) = 0.60 / (30 × 1) = 0.02 g/L (equivalent to 2 mg/100 mL).",
            rationaleAr = "التركيز c = A ÷ (ε × b) = 0.60 ÷ 30 = 0.02 g/L.",
            citation = "Pharmaceutical Analytical Chemistry — UV-Vis Spectroscopy"
        )
    )

    private val extraOtcQuestions = listOf(
        mcq(
            id = "SUP-OTC-01",
            subject = AcademicSubject.OTC_CASES,
            stemEn = "A breastfeeding mother requests an OTC medication for acute allergic rhinitis. Which oral decongestant should be avoided because it suppresses lactation?",
            stemAr = "أم مرضعة تطلب دواءً لاحتقان الأنف الحاد. أي مزيل احتقان فموي يجب تجنبه لأنه يقلل إدرار الحليب؟",
            a = "Saline nasal spray" to "بخاخ محلول ملحي",
            b = "Pseudoephedrine (single-dose drops breast milk production ~24%)" to "سودوإيفيدرين الفموي (يخفض إدرار الحليب)",
            c = "Loratadine" to "لوراتادين",
            d = "Cetirizine" to "سيتيريزين",
            correct = "B",
            rationaleEn = "Oral pseudoephedrine decreases prolactin and milk supply by ~24%; prefer saline nasal spray or short-term topical oxymetazoline (≤3 days) + loratadine/cetirizine.",
            rationaleAr = "السودوإيفيدرين الفموي يخفض البرولاكتين وإدرار الحليب، لذا يُفضل البخاخ الملحي أو لوراتادين.",
            citation = "LactMed & OTC Community Pharmacy Practice"
        ),
        mcq(
            id = "SUP-OTC-02",
            subject = AcademicSubject.OTC_CASES,
            stemEn = "A patient uses topical oxymetazoline (Afrin/Otrivin) nasal spray continuously for 10 days and complains of worsening nasal blockage. What is this condition and its management?",
            stemAr = "استخدم مريض بخاخ الأنف مزيل الاحتقان (Otrivin / Oxymetazoline) لمدة 10 أيام متواصلة واشتكى من زيادة انسداد الأنف. ما الحالة وما العلاج؟",
            a = "Allergic asthma; increase dose" to "ربو؛ زيادة الجرعة",
            b = "Rhinitis medicamentosa (rebound congestion); taper/stop decongestant and switch to saline + intranasal steroid" to "التهاب الأنف الدوائي المرتد؛ إيقاف البخاخ والانتقال لمحلول ملحي + بخاخ كورتيزون أنفي",
            c = "Sinus bacterial sepsis" to "إنتان بكتيري",
            d = "Normal response; continue 30 days" to "استجابة طبيعية",
            correct = "B",
            rationaleEn = "Topical alpha-agonists must be limited to 3–5 days max to prevent receptor downregulation and rebound rhinitis medicamentosa.",
            rationaleAr = "الاستخدام لأكثر من 3–5 أيام يسبب احتقاناً ارتدادياً؛ الحل هو إيقافه تدريجياً واستخدام بخاخ ملحي وستيرويد أنفي.",
            citation = "WWHAM / OTC Pharmacy Handbook"
        ),
        mcq(
            id = "SUP-OTC-03",
            subject = AcademicSubject.OTC_CASES,
            stemEn = "Which red-flag symptom in a patient asking for OTC heartburn relief (antacids/PPIs) mandates URGENT physician referral rather than self-care?",
            stemAr = "أي عرض تحذيري لدى مريض يطلب علاجاً لحرقة المعدة يستوجب الإحالة الفورية للطبيب وعدم الاكتفاء بصرف دواء OTC؟",
            a = "Mild post-meal heartburn twice a week" to "حرقة خفيفة بعد وجبة دسمة مرتين أسبوعياً",
            b = "Dysphagia (difficulty swallowing), unintentional weight loss, or black tarry stools (melena)" to "صعوبة البلع، فقدان الوزن غير المبرر، أو براز أسود قاتم",
            c = "Relief after calcium carbonate tablets" to "تحسن بعد مضغ حبوب الكالسيوم",
            d = "Mild bloating after carbonated drinks" to "انتفاخ خفيف",
            correct = "B",
            rationaleEn = "Alarm symptoms (dysphagia, odynophagia, GI bleeding/melena, unexplained weight loss, age >55–60 new onset) require urgent endoscopy/physician referral to rule out ulcer bleeding or malignancy.",
            rationaleAr = "صعوبة البلع، القيء الدموي، البراز الأسود، ونقص الوزن علامات خطر تستدعي تقييماً طبياً فورياً.",
            citation = "APhA Handbook of Nonprescription Drugs"
        ),
        mcq(
            id = "SUP-OTC-04",
            subject = AcademicSubject.OTC_CASES,
            stemEn = "For acute watery diarrhea in a 2-year-old child (with no blood/high fever), what is the cornerstone WHO/UNICEF OTC management?",
            stemAr = "ما حجر الأساس المعتمد من منظمة الصحة العالمية OTC لعلاج الإسهال المائي الحاد لدى طفل عمره سنتان (دون دم أو حمى شديدة)؟",
            a = "Loperamide capsules" to "كبسولات لوبيراميد (ممنوع للأطفال الصغار)",
            b = "Oral Rehydration Salts (low-osmolarity ORS) + Oral Zinc 20 mg/day × 10–14 days" to "أملاح الإماهة الفموية ORS + شراب الزنك 20 ملغ يومياً لمدة 10–14 يوماً",
            c = "Ciprofloxacin suspension" to "سيبروفلوكساسين",
            d = "Withholding fluids for 24 hours" to "منع السوائل",
            correct = "B",
            rationaleEn = "Loperamide is contraindicated in young children (paralytic ileus/CNS depression); WHO mandates low-osmolarity ORS + zinc supplementation (10 mg <6 mo; 20 mg ≥6 mo).",
            rationaleAr = "اللوبيراميد ممنوع لصغار الأطفال؛ العلاج الأساسي هو محلول الإماهة ORS + الزنك 20 ملغ يومياً لمدة 10–14 يوماً.",
            citation = "WHO / UNICEF Acute Diarrhea Guidelines"
        )
    )
}

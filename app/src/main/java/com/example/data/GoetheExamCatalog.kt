package com.example.data

enum class ExamSection(val titleGerman: String, val titleArabic: String) {
    LESEN("Lesen", "فهم المقروء"),
    GRAMMATIK("Grammatik", "القواعد والتراكيب"),
    KOMMUNIKATION("Alltag", "المواقف والتواصل")
}

data class GoetheExamQuestion(
    val id: String,
    val level: CefrLevel,
    val section: ExamSection,
    val promptGerman: String,
    val promptArabicHint: String,
    val options: List<String>,
    val correctOption: String,
    val arabicExplanation: String
)

object GoetheExamCatalog {

    fun questionsForLevel(level: CefrLevel): List<GoetheExamQuestion> {
        val targetLevel = if (level == CefrLevel.B1_PLUS) CefrLevel.B1 else level
        return allQuestions.filter { it.level == targetLevel }
    }

    val allQuestions: List<GoetheExamQuestion> = listOf(
        // ==================== A1 (12 questions) ====================
        GoetheExamQuestion(
            id = "a1_1",
            level = CefrLevel.A1,
            section = ExamSection.LESEN,
            promptGerman = "Schild in der Bäckerei: 'Sonntags geöffnet von 8:00 bis 11:30 Uhr.' Wann kann man hier am Sonntag Brot kaufen?",
            promptArabicHint = "لافتة في المخبز: مفتوح أيام الأحد من 8:00 إلى 11:30. متى يمكنك شراء الخبز؟",
            options = listOf("Am Vormittag", "Am Abend um 20 Uhr", "Am Sonntag geschlossen", "Nur um Mitternacht"),
            correctOption = "Am Vormittag",
            arabicExplanation = "الساعة 8:00 إلى 11:30 صباحاً تقع في فترة قبل الظهر (am Vormittag)."
        ),
        GoetheExamQuestion(
            id = "a1_2",
            level = CefrLevel.A1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Ich fahre jeden Morgen ___ dem Bus zur Arbeit.",
            promptArabicHint = "أذهب كل صباح ___ الحافلة إلى العمل.",
            options = listOf("mit", "nach", "bei", "ohne"),
            correctOption = "mit",
            arabicExplanation = "مع وسائل المواصلات نستخدم حرف الجر (mit) متبوعاً بالـ Dativ: mit dem Bus."
        ),
        GoetheExamQuestion(
            id = "a1_3",
            level = CefrLevel.A1,
            section = ExamSection.KOMMUNIKATION,
            promptGerman = "Im Café fragt der Kellner: 'Was möchten Sie trinken?' Was antworten Sie höflich?",
            promptArabicHint = "في المقهى يسأل النادل: ماذا تود أن تشرب؟ كيف تجيب بأدب؟",
            options = listOf("Ich hätte gern einen Kaffee, bitte.", "Wo ist das Haus?", "Ich bin neununddreißig.", "Das Buch ist groß."),
            correctOption = "Ich hätte gern einen Kaffee, bitte.",
            arabicExplanation = "صيغة (Ich hätte gern...) هي الأسلوب المهذب لطلب المشروبات أو الطعام."
        ),
        GoetheExamQuestion(
            id = "a1_4",
            level = CefrLevel.A1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Meine Schwester ___ in Berlin und ___ Medizin.",
            promptArabicHint = "أختي ___ في برلين و ___ الطب.",
            options = listOf("wohnt / studiert", "wohne / studiere", "wohnen / studieren", "wohnst / studierst"),
            correctOption = "wohnt / studiert",
            arabicExplanation = "الضمير الغائب المفرد (sie = meine Schwester) يأخذ نهاية (-t) مع الفعل المضارع."
        ),
        GoetheExamQuestion(
            id = "a1_5",
            level = CefrLevel.A1,
            section = ExamSection.LESEN,
            promptGerman = "SMS von Karim: 'Hallo! Der Zug hat zwanzig Minuten Verspätung. Ich komme erst um 18:20 Uhr.' Wann kommt Karim an?",
            promptArabicHint = "رسالة من كريم: القطار متأخر 20 دقيقة. سأصل فقط الساعة 18:20.",
            options = listOf("Um zwanzig nach sechs abends", "Um sechs Uhr morgens", "Um zwanzig vor sechs", "Er kommt gar nicht"),
            correctOption = "Um zwanzig nach sechs abends",
            arabicExplanation = "الساعة 18:20 هي السادسة وعشرون دقيقة مساءً (zwanzig nach sechs abends)."
        ),
        GoetheExamQuestion(
            id = "a1_6",
            level = CefrLevel.A1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Ich esse jeden Tag ___ Apfel zum Frühstück.",
            promptArabicHint = "آكل كل يوم تفاحة واحدة على الفطور.",
            options = listOf("einen", "ein", "eine", "einer"),
            correctOption = "einen",
            arabicExplanation = "كلمة (der Apfel) مذكرة، ومع الفعل (essen) تقع في حالة المفعول به (Akkusativ) فتتحول إلى (einen Apfel)."
        ),
        GoetheExamQuestion(
            id = "a1_7",
            level = CefrLevel.A1,
            section = ExamSection.KOMMUNIKATION,
            promptGerman = "Jemand sagt: 'Vielen Dank für Ihre Hilfe!' Was antworten Sie?",
            promptArabicHint = "شخص يقول لك: شكراً جزيلاً على مساعدتك! ماذا ترد؟",
            options = listOf("Bitte, gern geschehen!", "Entschuldigung, wie spät ist es?", "Guten Abend!", "Auf Wiedersehen!"),
            correctOption = "Bitte, gern geschehen!",
            arabicExplanation = "العبارة المناسبة للرد على الشكر هي (Bitte, gern geschehen! = على الرحب والسعة)."
        ),
        GoetheExamQuestion(
            id = "a1_8",
            level = CefrLevel.A1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Der Deutschkurs beginnt ___ Montag ___ neun Uhr.",
            promptArabicHint = "تبدأ دورة الألمانية ___ يوم الاثنين ___ الساعة التاسعة.",
            options = listOf("am / um", "um / am", "im / an", "nach / bei"),
            correctOption = "am / um",
            arabicExplanation = "مع أيام الأسبوع نستخدم (am Montag) ومع الساعات نستخدم دائماً (um neun Uhr)."
        ),
        GoetheExamQuestion(
            id = "a1_9",
            level = CefrLevel.A1,
            section = ExamSection.LESEN,
            promptGerman = "Anzeige: 'Suche gebrauchten Schreibtisch, maximal 40 Euro.' Was sucht die Person?",
            promptArabicHint = "إعلان: أبحث عن مكتب مستعمل، بحد أقصى 40 يورو.",
            options = listOf("Ein Möbelstück zum Arbeiten", "Ein neues Auto", "Eine Wohnung mit Garten", "Einen Flug nach München"),
            correctOption = "Ein Möbelstück zum Arbeiten",
            arabicExplanation = "كلمة (der Schreibtisch) تعني طاولة المكتب للدراسة أو العمل."
        ),
        GoetheExamQuestion(
            id = "a1_10",
            level = CefrLevel.A1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Heute ist Dienstag. Übermorgen ist ___.",
            promptArabicHint = "اليوم هو الثلاثاء. بعد غد هو ___.",
            options = listOf("Donnerstag", "Mittwoch", "Montag", "Freitag"),
            correctOption = "Donnerstag",
            arabicExplanation = "غداً (morgen) الأربعاء (Mittwoch)، وبعد غد (übermorgen) هو الخميس (Donnerstag)."
        ),
        GoetheExamQuestion(
            id = "a1_11",
            level = CefrLevel.A1,
            section = ExamSection.KOMMUNIKATION,
            promptGerman = "Sie verstehen ein deutsches Wort nicht. Was fragen Sie?",
            promptArabicHint = "لم تفهم كلمة ألمانية. ماذا تسأل؟",
            options = listOf("Können Sie das bitte wiederholen?", "Ich gehe nach Hause.", "Das Wasser ist kalt.", "Wie viele Brüder haben Sie?"),
            correctOption = "Können Sie das bitte wiederholen?",
            arabicExplanation = "عبارة (Können Sie das bitte wiederholen?) تعني: هل يمكنك إعادة ذلك من فضلك؟"
        ),
        GoetheExamQuestion(
            id = "a1_12",
            level = CefrLevel.A1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Wir ___ morgen mit unseren Freunden ins Kino gehen.",
            promptArabicHint = "نحن نريد غداً الذهاب مع أصدقائنا إلى السينما.",
            options = listOf("wollen", "will", "willst", "wollt"),
            correctOption = "wollen",
            arabicExplanation = "الضمير (wir = نحن) يأخذ دائماً صيغة الفعل الأساسية (wollen)."
        ),

        // ==================== A2 (12 questions) ====================
        GoetheExamQuestion(
            id = "a2_1",
            level = CefrLevel.A2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Gestern ___ ich mit meiner Familie im Park spazieren ___.",
            promptArabicHint = "أمس ذهبتُ للتنزه في الحديقة مع عائلتي.",
            options = listOf("bin / gegangen", "habe / gegangen", "bin / gehen", "war / geht"),
            correctOption = "bin / gegangen",
            arabicExplanation = "الفعل (gehen) يدل على حركة انتقال، لذلك يأخذ الفعل المساعد (sein -> bin) في الماضي (Perfekt)."
        ),
        GoetheExamQuestion(
            id = "a2_2",
            level = CefrLevel.A2,
            section = ExamSection.LESEN,
            promptGerman = "Hinweis am Bahnhof: 'Gleis 4 gesperrt. Der Regionalexpress nach Köln fährt heute von Gleis 7 ab.' Was müssen Reisende nach Köln tun?",
            promptArabicHint = "تنبيه في المحطة: الرصيف 4 مغلق. القطار الإقليمي إلى كولن ينطلق اليوم من الرصيف 7.",
            options = listOf("Zum Gleis 7 gehen", "Auf Gleis 4 warten", "Ein Taxi rufen", "Morgen wiederkommen"),
            correctOption = "Zum Gleis 7 gehen",
            arabicExplanation = "تم تغيير رصيف المغادرة من 4 إلى 7، لذلك يجب التوجه إلى الرصيف 7."
        ),
        GoetheExamQuestion(
            id = "a2_3",
            level = CefrLevel.A2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Ich lerne jeden Tag Deutsch, ___ ich in Deutschland arbeiten möchte.",
            promptArabicHint = "أتعلم الألمانية كل يوم، لأنني أريد العمل في ألمانيا.",
            options = listOf("weil", "aber", "oder", "und"),
            correctOption = "weil",
            arabicExplanation = "أداة الربط (weil = لأن) توضع لتقديم السبب وتدفع الفعل المصرف إلى نهاية الجملة."
        ),
        GoetheExamQuestion(
            id = "a2_4",
            level = CefrLevel.A2,
            section = ExamSection.KOMMUNIKATION,
            promptGerman = "Sie müssen einen Arzttermin absagen. Was schreiben Sie der Praxis?",
            promptArabicHint = "عليك إلغاء موعد طبيب. ماذا تكتب للعيادة؟",
            options = listOf(
                "Leider muss ich meinen Termin am Donnerstag absagen. Können wir ihn verschieben?",
                "Ich komme jeden Tag ohne Termin.",
                "Ihre Speisekarte schmeckt gut.",
                "Bitte unterschreiben Sie meinen Pass."
            ),
            correctOption = "Leider muss ich meinen Termin am Donnerstag absagen. Können wir ihn verschieben?",
            arabicExplanation = "الإلغاء المهذب يستخدم (Leider muss ich ... absagen) وطلب التأجيل بـ (verschieben)."
        ),
        GoetheExamQuestion(
            id = "a2_5",
            level = CefrLevel.A2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Der Zug ist schneller ___ das Auto, aber das Flugzeug ist am ___.",
            promptArabicHint = "القطار أسرع من السيارة، لكن الطائرة هي الأسرع.",
            options = listOf("als / schnellsten", "wie / schneller", "als / schnell", "wie / schnellsten"),
            correctOption = "als / schnellsten",
            arabicExplanation = "للمقارنة بين شيئين نستخدم (als) ومع التفضيل المطلق نستخدم (am + -sten)."
        ),
        GoetheExamQuestion(
            id = "a2_6",
            level = CefrLevel.A2,
            section = ExamSection.LESEN,
            promptGerman = "E-Mail der Firma: 'Bitte denken Sie an das Gespräch morgen um 10 Uhr im Raum 204 und bringen Sie Ihren Lebenslauf mit.' Was muss mitgebracht werden?",
            promptArabicHint = "بريد من الشركة: يرجى تذكر المقابلة غداً الساعة 10 في القاعة 204 وإحضار السيرة الذاتية.",
            options = listOf("Der Lebenslauf", "Nur der Schlüssel", "Eine Fahrkarte", "Die Rechnung"),
            correctOption = "Der Lebenslauf",
            arabicExplanation = "عبارة (bringen Sie Ihren Lebenslauf mit) تعني أحضر سيرتك الذاتية."
        ),
        GoetheExamQuestion(
            id = "a2_7",
            level = CefrLevel.A2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Wem gehört die Tasche? — Sie gehört ___ Kollegen aus Marokko.",
            promptArabicHint = "لمن تعود هذه الحقيبة؟ — إنها تخص الزميل من المغرب.",
            options = listOf("dem", "den", "der", "das"),
            correctOption = "dem",
            arabicExplanation = "الفعل (gehören = يخص) يطلب دائماً حالة الـ Dativ، والمذكر (der Kollege) يصبح (dem Kollegen)."
        ),
        GoetheExamQuestion(
            id = "a2_8",
            level = CefrLevel.A2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Könntest du bitte das Fenster ___? Es ist ziemlich kalt hier.",
            promptArabicHint = "هل يمكنك إغلاق النافذة من فضلك؟ الجو بارد هنا نوعاً ما.",
            options = listOf("zumachen", "aufmachen", "anmachen", "abfahren"),
            correctOption = "zumachen",
            arabicExplanation = "الفعل المنفصل (zumachen) يعني يُغلق، أما (aufmachen) فيعني يفتح."
        ),
        GoetheExamQuestion(
            id = "a2_9",
            level = CefrLevel.A2,
            section = ExamSection.KOMMUNIKATION,
            promptGerman = "Ein Freund hat eine Prüfung bestanden. Was sagen Sie?",
            promptArabicHint = "صديقك نجح في امتحان. ماذا تقول له؟",
            options = listOf("Herzlichen Glückwunsch!", "Gute Besserung!", "Guten Appetit!", "Schade, vielleicht nächstes Mal."),
            correctOption = "Herzlichen Glückwunsch!",
            arabicExplanation = "للتهنئة بالنجاح نقول (Herzlichen Glückwunsch! = ألف مبروك!)، بينما (Gute Besserung) للمريض."
        ),
        GoetheExamQuestion(
            id = "a2_10",
            level = CefrLevel.A2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Wenn ich Zeit ___, besuche ich meine Großeltern.",
            promptArabicHint = "عندما يكون لدي وقت، أزور أجدادي.",
            options = listOf("habe", "hat", "haben", "hattest"),
            correctOption = "habe",
            arabicExplanation = "في جملة (wenn) يأتي الفعل المصرف في نهاية الجملة الفرعية ويوافق الضمير (ich -> habe)."
        ),
        GoetheExamQuestion(
            id = "a2_11",
            level = CefrLevel.A2,
            section = ExamSection.LESEN,
            promptGerman = "Hausordnung: 'Bitte stellen Sie keine Fahrräder im Treppenhaus ab.' Was ist verboten?",
            promptArabicHint = "قانون العمارة: يرجى عدم ترك الدراجات في ممر الدرج.",
            options = listOf("Fahrräder auf die Treppe zu stellen", "Im Keller zu parken", "Die Fenster zu öffnen", "Im Garten zu sitzen"),
            correctOption = "Fahrräder auf die Treppe zu stellen",
            arabicExplanation = "كلمة (abstellen) تعني ركن أو وضع شيء، و(das Treppenhaus) هو بيت الدرج."
        ),
        GoetheExamQuestion(
            id = "a2_12",
            level = CefrLevel.A2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Seit einem Jahr ___ ich in einer deutschen Firma.",
            promptArabicHint = "منذ سنة وأنا أعمل في شركة ألمانية.",
            options = listOf("arbeite", "arbeitete", "gearbeitet", "arbeiten"),
            correctOption = "arbeite",
            arabicExplanation = "مع (seit) لحدث بدأ في الماضي ولا يزال مستمراً نستخدم الفعل المضارع (Präsens): ich arbeite."
        ),

        // ==================== B1 / B1+ (12 questions) ====================
        GoetheExamQuestion(
            id = "b1_1",
            level = CefrLevel.B1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "___ des schlechten Wetters sind viele Menschen zum Konzert gekommen.",
            promptArabicHint = "رغم الطقس السيئ، حضر كثير من الناس إلى الحفل.",
            options = listOf("Trotz", "Weil", "Obwohl", "Für"),
            correctOption = "Trotz",
            arabicExplanation = "حرف الجر (Trotz + Genitiv) يعني (رغم) ويأتي بعده اسم (des schlechten Wetters)، بينما (obwohl) تأخذ جملة فعلية."
        ),
        GoetheExamQuestion(
            id = "b1_2",
            level = CefrLevel.B1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Er lernt intensiv Deutsch, ___ er eine gute Ausbildung beginnen kann.",
            promptArabicHint = "يدرس الألمانية بجد لكي يستطيع بدء تدريب مهني جيد.",
            options = listOf("damit", "obwohl", "seitdem", "bevor"),
            correctOption = "damit",
            arabicExplanation = "الأداة (damit = لكي) تعبر عن الغاية والهدف عندما يتبعها فاعل وفعل في النهاية."
        ),
        GoetheExamQuestion(
            id = "b1_3",
            level = CefrLevel.B1,
            section = ExamSection.LESEN,
            promptGerman = "Zeitungsartikel: 'Immer mehr Betriebe bieten flexible Arbeitszeiten an, damit Familien Beruf und Kinder besser verbinden können.' Warum gibt es flexible Zeiten?",
            promptArabicHint = "مقال: المزيد من الشركات تقدم أوقات عمل مرنة حتى تتمكن العائلات من التوفيق بين العمل والأطفال.",
            options = listOf(
                "Zur besseren Vereinbarkeit von Familie und Beruf",
                "Weil alle Mitarbeiter weniger Geld wollen",
                "Damit die Büros sonntags öffnen",
                "Weil niemand mehr arbeitet"
            ),
            correctOption = "Zur besseren Vereinbarkeit von Familie und Beruf",
            arabicExplanation = "النص يوضح أن الهدف هو تمكين العائلات من الجمع بين العمل ورعاية الأطفال."
        ),
        GoetheExamQuestion(
            id = "b1_4",
            level = CefrLevel.B1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Das ist die Kollegin, ___ ich gestern die Unterlagen geschickt habe.",
            promptArabicHint = "هذه هي الزميلة التي أرسلتُ لها الوثائق أمس.",
            options = listOf("der", "die", "den", "dem"),
            correctOption = "der",
            arabicExplanation = "الفعل (schicken) يأخذ Dativ للمتلقي (لمن؟)، واسم الموصول للمفرد المؤنث في الـ Dativ هو (der)."
        ),
        GoetheExamQuestion(
            id = "b1_5",
            level = CefrLevel.B1,
            section = ExamSection.KOMMUNIKATION,
            promptGerman = "In einem formellen Beschwerdebrief an eine Firma passt welcher Abschluss am besten?",
            promptArabicHint = "في رسالة شكوى رسمية إلى شركة، أي خاتمة هي الأنسب؟",
            options = listOf(
                "Ich bitte um eine baldige Rückmeldung. Mit freundlichen Grüßen",
                "Bis morgen, tschüss!",
                "Schreib mir auf WhatsApp, mein Freund",
                "Guten Tag und viel Spaß"
            ),
            correctOption = "Ich bitte um eine baldige Rückmeldung. Mit freundlichen Grüßen",
            arabicExplanation = "في الرسائل الرسمية نطلب الرد بـ (Ich bitte um eine baldige Rückmeldung) ونختم بـ (Mit freundlichen Grüßen)."
        ),
        GoetheExamQuestion(
            id = "b1_6",
            level = CefrLevel.B1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Wenn ich mehr Zeit hätte, ___ ich noch eine Sprache lernen.",
            promptArabicHint = "لو كان لدي وقت أكثر، لتعلمت لغة أخرى.",
            options = listOf("würde", "werde", "bin", "habe"),
            correctOption = "würde",
            arabicExplanation = "في صيغة التمني والشرط الافتراضي (Konjunktiv II) نستخدم (würde + المصدر في النهاية)."
        ),
        GoetheExamQuestion(
            id = "b1_7",
            level = CefrLevel.B1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Das neue Krankenhaus ___ im letzten Jahr fertiggestellt.",
            promptArabicHint = "المستشفى الجديد تم الانتهاء من بنائه في العام الماضي.",
            options = listOf("wurde", "wird", "hat", "sei"),
            correctOption = "wurde",
            arabicExplanation = "صيغة المبني للمجهول في الماضي البسيط (Passiv Präteritum) تتكون من (wurde + Partizip II)."
        ),
        GoetheExamQuestion(
            id = "b1_8",
            level = CefrLevel.B1,
            section = ExamSection.LESEN,
            promptGerman = "Hinweis: 'Eine Stornierung der Hotelbuchung ist bis 48 Stunden vor Anreise kostenlos möglich.' Was gilt drei Tage vor der Reise?",
            promptArabicHint = "تنبيه: يمكن إلغاء حجز الفندق مجاناً حتى 48 ساعة قبل الوصول.",
            options = listOf("Man zahlt keine Stornokosten", "Man muss den vollen Preis zahlen", "Die Buchung ist automatisch gelöscht", "Man darf nur bar zahlen"),
            correctOption = "Man zahlt keine Stornokosten",
            arabicExplanation = "ثلاثة أيام = 72 ساعة، وهي أكثر من 48 ساعة، إذن الإلغاء مجاني (kostenlos)."
        ),
        GoetheExamQuestion(
            id = "b1_9",
            level = CefrLevel.B1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Wir freuen uns sehr ___ Ihren Besuch am kommenden Wochenende.",
            promptArabicHint = "نحن سعداء جداً بزيارتكم في عطلة نهاية الأسبوع القادمة.",
            options = listOf("auf", "an", "mit", "bei"),
            correctOption = "auf",
            arabicExplanation = "(sich freuen auf + Akkusativ) يعني يتطلع بسعادة لشيء سيحدث في المستقبل."
        ),
        GoetheExamQuestion(
            id = "b1_10",
            level = CefrLevel.B1,
            section = ExamSection.KOMMUNIKATION,
            promptGerman = "Wie drücken Sie in einer Diskussion höflich aus, dass Sie anderer Meinung sind?",
            promptArabicHint = "كيف تعبر بأدب في نقاش عن اختلافك في الرأي؟",
            options = listOf(
                "Ich verstehe Ihren Punkt, sehe das aber etwas anders.",
                "Das ist total falsch und dumm!",
                "Ich möchte nicht sprechen.",
                "Sie haben keine Ahnung."
            ),
            correctOption = "Ich verstehe Ihren Punkt, sehe das aber etwas anders.",
            arabicExplanation = "الاعتراف برأي الطرف الآخر أولاً ثم المخالفة بلطف (sehe das aber etwas anders) أساسي في امتحان B1."
        ),
        GoetheExamQuestion(
            id = "b1_11",
            level = CefrLevel.B1,
            section = ExamSection.GRAMMATIK,
            promptGerman = "___ ich nach Deutschland gekommen bin, habe ich sofort einen Sprachkurs besucht.",
            promptArabicHint = "عندما جئتُ إلى ألمانيا (حدث واحد في الماضي)، التحقتُ فوراً بدورة لغة.",
            options = listOf("Als", "Wenn", "Ob", "Während"),
            correctOption = "Als",
            arabicExplanation = "للإشارة إلى حدث وقع مرة واحدة في الماضي نستخدم (als) وليس (wenn)."
        ),
        GoetheExamQuestion(
            id = "b1_12",
            level = CefrLevel.B1,
            section = ExamSection.LESEN,
            promptGerman = "Mitteilung: 'Aufgrund technischer Wartung ist das Online-Portal heute zwischen 22:00 und 24:00 Uhr nicht erreichbar.' Was bedeutet das?",
            promptArabicHint = "إشعار: بسبب الصيانة التقنية لن تكون البوابة الإلكترونية متاحة اليوم بين 22:00 و 24:00.",
            options = listOf("Zwei Stunden lang funktioniert die Website nicht", "Das Portal ist für immer geschlossen", "Ab morgen kostet die Nutzung Geld", "Nur neue Nutzer haben Zugang"),
            correctOption = "Zwei Stunden lang funktioniert die Website nicht",
            arabicExplanation = "بين العاشرة ومنتصف الليل لمدة ساعتين سيتوقف الموقع للصيانة."
        ),

        // ==================== B2 (12 questions) ====================
        GoetheExamQuestion(
            id = "b2_1",
            level = CefrLevel.B2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "___ der zunehmenden Digitalisierung gewinnen Weiterbildungen immer mehr an Bedeutung.",
            promptArabicHint = "في ظل الرقمنة المتزايدة تكتسب الدورات التطويرية أهمية متنامية.",
            options = listOf("Angesichts", "Währenddessen", "Obwohl", "Sondern"),
            correctOption = "Angesichts",
            arabicExplanation = "حرف الجر الأكاديمي (Angesichts + Genitiv) يعني (نظراً لـ / في ظل) وهو مهم جداً في مستوى B2."
        ),
        GoetheExamQuestion(
            id = "b2_2",
            level = CefrLevel.B2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Je intensiver man sich mit der Grammatik beschäftigt, ___ sicherer spricht man im Alltag.",
            promptArabicHint = "كلما تعمقتَ أكثر في القواعد، تحدثتَ بثقة أكبر في الحياة اليومية.",
            options = listOf("desto", "als", "damit", "sodass"),
            correctOption = "desto",
            arabicExplanation = "التركيب المزدوج (Je + صفة مقارنة ... desto/umso + صفة مقارنة) يعبر عن (كلما ... كلما)."
        ),
        GoetheExamQuestion(
            id = "b2_3",
            level = CefrLevel.B2,
            section = ExamSection.LESEN,
            promptGerman = "Kommentar: 'Homeoffice steigert zwar die Zufriedenheit vieler Beschäftigter, erschwert jedoch manchmal den spontanen Austausch im Team.' Wie bewertet der Autor Homeoffice?",
            promptArabicHint = "تعليق: العمل عن بُعد يرفع رضا الكثير من الموظفين، لكنه قد يصعّب التبادل التلقائي داخل الفريق.",
            options = listOf(
                "Er sieht sowohl Vorteile als auch Herausforderungen",
                "Er lehnt Homeoffice grundsätzlich ab",
                "Er hält Teamarbeit für überflüssig",
                "Er fordert ein gesetzliches Verbot"
            ),
            correctOption = "Er sieht sowohl Vorteile als auch Herausforderungen",
            arabicExplanation = "استخدام (zwar ... jedoch) يدل على نظرة متوازنة تذكر الإيجابيات والصعوبات معاً."
        ),
        GoetheExamQuestion(
            id = "b2_4",
            level = CefrLevel.B2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Das Projekt konnte erfolgreich abgeschlossen werden, ___ alle Abteilungen eng zusammenarbeiteten.",
            promptArabicHint = "أمكن إنهاء المشروع بنجاح من خلال تعاون جميع الأقسام بشكل وثيق.",
            options = listOf("indem", "trotzdem", "obgleich", "ohne dass"),
            correctOption = "indem",
            arabicExplanation = "أداة الربط (indem) تشرح الوسيلة أو الكيفية (من خلال / عبر القيام بـ...)."
        ),
        GoetheExamQuestion(
            id = "b2_5",
            level = CefrLevel.B2,
            section = ExamSection.KOMMUNIKATION,
            promptGerman = "Welcher Satz passt in ein professionelles Verhandlungsgespräch über einen Kompromiss?",
            promptArabicHint = "أي جملة مناسبة في مفاوضات مهنية للوصول إلى حل وسط؟",
            options = listOf(
                "Unter dieser Voraussetzung könnten wir Ihnen bei der Lieferzeit entgegenkommen.",
                "Machen Sie einfach, was ich sage!",
                "Das interessiert mich überhaupt nicht.",
                "Ich bin zu müde für eine Antwort."
            ),
            correctOption = "Unter dieser Voraussetzung könnten wir Ihnen bei der Lieferzeit entgegenkommen.",
            arabicExplanation = "تعبير (entgegenkommen = يُبدي مرونة وتنازلاً متبادلاً) و(unter dieser Voraussetzung = بهذا الشرط) تعابير B2 احترافية."
        ),
        GoetheExamQuestion(
            id = "b2_6",
            level = CefrLevel.B2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Hätten wir den Vertrag genauer geprüft, ___ dieses Missverständnis nicht entstanden.",
            promptArabicHint = "لو أننا فحصنا العقد بدقة أكبر، لما نشأ هذا سوء الفهم.",
            options = listOf("wäre", "würde", "hatte", "ist"),
            correctOption = "wäre",
            arabicExplanation = "الفعل (entstehen) يأخذ (sein)، وفي الشرط الماضي الافتراضي (Konjunktiv II Vergangenheit) تصبح (wäre ... entstanden)."
        ),
        GoetheExamQuestion(
            id = "b2_7",
            level = CefrLevel.B2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Die Studie weist darauf ___, dass Schlafmangel die Konzentration deutlich beeinträchtigt.",
            promptArabicHint = "تشير الدراسة إلى أن قلة النوم تؤثر سلباً وبوضوح على التركيز.",
            options = listOf("hin", "ab", "vor", "aus"),
            correctOption = "hin",
            arabicExplanation = "الفعل المنفصل (hinweisen auf) يعني يشير إلى أو ينبّه إلى."
        ),
        GoetheExamQuestion(
            id = "b2_8",
            level = CefrLevel.B2,
            section = ExamSection.LESEN,
            promptGerman = "Wirtschaftsbericht: 'Trotz Fachkräftemangels verzeichnet die Logistikbranche ein stabiles Wachstum, investiert aber verstärkt in Weiterbildung.' Was tut die Branche?",
            promptArabicHint = "تقرير اقتصادي: رغم نقص العمالة المؤهلة يسجل قطاع اللوجستيك نمواً مستقراً، لكنه يستثمر بقوة في التكوين المستمر.",
            options = listOf(
                "Sie qualifiziert Mitarbeiter weiter, um dem Mangel zu begegnen",
                "Sie entlässt alle Fahrer",
                "Sie stellt keine neuen Investitionen mehr bereit",
                "Sie schließt alle Lagerhäuser"
            ),
            correctOption = "Sie qualifiziert Mitarbeiter weiter, um dem Mangel zu begegnen",
            arabicExplanation = "القطاع يواجه نقص الكفاءات بالاستثمار المكثف في التدريب والتطوير المهني."
        ),
        GoetheExamQuestion(
            id = "b2_9",
            level = CefrLevel.B2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Der Bewerber verfügt über langjährige Erfahrung, ___ er auch komplexe Teams leiten kann.",
            promptArabicHint = "يمتلك المتقدم خبرة طويلة، بحيث يستطيع أيضاً قيادة فرق عمل معقدة.",
            options = listOf("sodass", "obgleich", "weder", "anstatt"),
            correctOption = "sodass",
            arabicExplanation = "الأداة (sodass = بحيث / مما يؤدي إلى) تربط النتيجة المنطقية بالسبب."
        ),
        GoetheExamQuestion(
            id = "b2_10",
            level = CefrLevel.B2,
            section = ExamSection.KOMMUNIKATION,
            promptGerman = "Wie leiten Sie eine strukturierte Präsentation im B2-Format ein?",
            promptArabicHint = "كيف تبدأ عرضاً تقديمياً منظماً على مستوى B2؟",
            options = listOf(
                "In meinem Vortrag möchte ich zunächst die Ursachen erläutern und anschließend Lösungsansätze vorstellen.",
                "Hallo Leute, ich rede kurz über irgendwas.",
                "Lesen Sie das Papier selbst.",
                "Ich habe keine Zeit für Fragen."
            ),
            correctOption = "In meinem Vortrag möchte ich zunächst die Ursachen erläutern und anschließend Lösungsansätze vorstellen.",
            arabicExplanation = "الهيكلة الواضحة باستخدام (zunächst ... und anschließend) ضرورية في الجزء الشفوي لامتحان B2."
        ),
        GoetheExamQuestion(
            id = "b2_11",
            level = CefrLevel.B2,
            section = ExamSection.GRAMMATIK,
            promptGerman = "Diese Regelung gilt sowohl für Festangestellte ___ für Auszubildende.",
            promptArabicHint = "يسري هذا النظام على كل من الموظفين الدائمين وكذلك المتدربين.",
            options = listOf("als auch", "oder auch", "noch", "sondern"),
            correctOption = "als auch",
            arabicExplanation = "الرابط المزدوج الثابت هو (sowohl ... als auch = كل من ... و... على حد سواء)."
        ),
        GoetheExamQuestion(
            id = "b2_12",
            level = CefrLevel.B2,
            section = ExamSection.LESEN,
            promptGerman = "Fachartikel: 'Künstliche Intelligenz kann Routineaufgaben übernehmen, ersetzt jedoch nicht menschliche Empathie und Urteilskraft.' Was ist die Kernaussage?",
            promptArabicHint = "مقال: يمكن للذكاء الاصطناعي تولي المهام الروتينية، لكنه لا يعوض التعاطف البشري والقدرة على التقدير.",
            options = listOf(
                "Technologie unterstützt den Menschen, ersetzt ihn aber nicht vollständig",
                "Menschen werden ab sofort nicht mehr gebraucht",
                "Routineaufgaben sollen verboten werden",
                "Empathie spielt im Beruf keine Rolle"
            ),
            correctOption = "Technologie unterstützt den Menschen, ersetzt ihn aber nicht vollständig",
            arabicExplanation = "الفكرة المحورية هي التكامل بين التقنية والمهارات الإنسانية."
        )
    )
}

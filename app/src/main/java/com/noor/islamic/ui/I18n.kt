package com.noor.islamic.ui

/**
 * واجهة التطبيق بثماني لغات: عربية وإنجليزية وأردو وفرنسية وإسبانية
 * وبرتغالية وروسية وصينية. الترجمة تشمل التنقل والرئيسية والأقسام
 * وعناوين الشاشات؛ نصوص القرآن والأحاديث والأذكار تبقى عربية كما هي،
 * وبعض نصوص الشاشات الداخلية التفصيلية ما زالت عربية.
 */
object I18n {
    val languages = listOf(
        "ar" to "العربية",
        "en" to "English",
        "ur" to "اردو",
        "fr" to "Français",
        "es" to "Español",
        "pt" to "Português",
        "ru" to "Русский",
        "zh" to "中文"
    )

    fun isRtl(lang: String) = lang == "ar" || lang == "ur"

    // المفتاح بالإنجليزية، والقيم: ur, fr, es, pt, ru, zh
    private val table: Map<String, List<String>> = mapOf(
        "Home" to listOf("ہوم", "Accueil", "Inicio", "Início", "Главная", "首页"),
        "Quran" to listOf("قرآن", "Coran", "Corán", "Alcorão", "Коран", "古兰经"),
        "Tafsir" to listOf("تفسیر", "Tafsir", "Tafsir", "Tafsir", "Тафсир", "经注"),
        "Prayer" to listOf("نماز", "Prière", "Oración", "Oração", "Намаз", "礼拜"),
        "Qibla" to listOf("قبلہ", "Qibla", "Qibla", "Qibla", "Кибла", "朝向"),
        "Hadith" to listOf("حدیث", "Hadith", "Hadiz", "Hadith", "Хадисы", "圣训"),
        "Adhkar" to listOf("اذکار", "Adhkar", "Adhkar", "Adhkar", "Азкары", "记主词"),
        "فارس" to listOf("فارس", "Fares", "Fares", "Fares", "Фарес", "法雷斯"),
        "The Holy Quran" to listOf("قرآن مجید", "Le Saint Coran", "El Sagrado Corán", "O Alcorão Sagrado", "Священный Коран", "古兰经"),
        "Tafsir Al-Muyassar" to listOf("تفسیر میسر", "Tafsir Al-Muyassar", "Tafsir Al-Muyassar", "Tafsir Al-Muyassar", "Тафсир аль-Муяссар", "简明经注"),
        "Prayer Times & Adhan" to listOf("نماز کے اوقات اور اذان", "Horaires de prière et adhan", "Horarios de oración y adhan", "Horários de oração e adhan", "Время намаза и азан", "礼拜时间与宣礼"),
        "Qibla Direction" to listOf("قبلے کی سمت", "Direction de la Qibla", "Dirección de la Qibla", "Direção da Qibla", "Направление киблы", "朝向方向"),
        "Authentic Hadith" to listOf("صحیح احادیث", "Hadiths authentiques", "Hadices auténticos", "Hadiths autênticos", "Достоверные хадисы", "可靠圣训"),
        "Adhkar & Duas" to listOf("اذکار اور دعائیں", "Adhkar et invocations", "Adhkar y súplicas", "Adhkar e súplicas", "Азкары и дуа", "记主词与祈祷"),
        "Settings" to listOf("ترتیبات", "Paramètres", "Ajustes", "Configurações", "Настройки", "设置"),
        "Language" to listOf("زبان", "Langue", "Idioma", "Idioma", "Язык", "语言"),
        "Hijri Calendar" to listOf("ہجری کیلنڈر", "Calendrier hégirien", "Calendario hiyri", "Calendário hijri", "Календарь хиджры", "伊斯兰历"),
        "Hijri Calendar & Events" to listOf("ہجری کیلنڈر اور مناسبات", "Calendrier hégirien et événements", "Calendario hiyri y eventos", "Calendário hijri e eventos", "Календарь хиджры и события", "伊斯兰历与节日"),
        "Fasting" to listOf("روزے", "Jeûne", "Ayuno", "Jejum", "Пост", "斋戒"),
        "Fasting Calendar" to listOf("روزوں کا کیلنڈر", "Calendrier du jeûne", "Calendario de ayuno", "Calendário de jejum", "Календарь поста", "斋戒日历"),
        "Ramadan" to listOf("رمضان", "Ramadan", "Ramadán", "Ramadã", "Рамадан", "斋月"),
        "Zakat" to listOf("زکاۃ", "Zakat", "Zakat", "Zakat", "Закят", "天课"),
        "Zakat Calculator" to listOf("زکاۃ کیلکولیٹر", "Calculateur de zakat", "Calculadora de zakat", "Calculadora de zakat", "Калькулятор закята", "天课计算器"),
        "Tasbih" to listOf("تسبیح", "Tasbih", "Tasbih", "Tasbih", "Тасбих", "赞珠"),
        "Allah Names" to listOf("اسمائے حسنیٰ", "Noms d'Allah", "Nombres de Alá", "Nomes de Allah", "Имена Аллаха", "真主的美名"),
        "Names of Allah" to listOf("اسمائے حسنیٰ", "Noms d'Allah", "Nombres de Alá", "Nomes de Allah", "Имена Аллаха", "真主的美名"),
        "Duas" to listOf("دعائیں", "Invocations", "Súplicas", "Súplicas", "Дуа", "祈祷词"),
        "Ruqyah" to listOf("رقیہ", "Ruqyah", "Ruqyah", "Ruqyah", "Рукья", "驱邪祈祷"),
        "Kids" to listOf("بچے", "Enfants", "Niños", "Crianças", "Дети", "儿童"),
        "Nearest Mosque" to listOf("قریب ترین مسجد", "Mosquée la plus proche", "Mezquita más cercana", "Mesquita mais próxima", "Ближайшая мечеть", "最近的清真寺"),
        "Adhan" to listOf("اذان", "Adhan", "Adhan", "Adhan", "Азан", "宣礼"),
        "Time until Adhan" to listOf("اذان میں باقی وقت", "Temps avant l'adhan", "Tiempo hasta el adhan", "Tempo até o adhan", "До азана осталось", "距宣礼时间"),
        "Times" to listOf("اوقات", "Horaires", "Horarios", "Horários", "Время", "时间"),
        "Continue reading" to listOf("تلاوت جاری رکھیں", "Continuer la lecture", "Seguir leyendo", "Continuar a leitura", "Продолжить чтение", "继续阅读"),
        "Quran pages" to listOf("قرآن کے صفحات", "Pages du Coran", "Páginas del Corán", "Páginas do Alcorão", "Страницы Корана", "古兰经页数"),
        "Translation of meanings below the Arabic original • Source: fawazahmed0/hadith-api editions" to listOf(
            "معانی کا ترجمہ عربی اصل کے نیچے • ماخذ: fawazahmed0/hadith-api",
            "Traduction des sens sous l'original arabe • Source : fawazahmed0/hadith-api",
            "Traducción de los significados bajo el original árabe • Fuente: fawazahmed0/hadith-api",
            "Tradução dos significados abaixo do original árabe • Fonte: fawazahmed0/hadith-api",
            "Перевод смыслов под арабским оригиналом • Источник: fawazahmed0/hadith-api",
            "阿拉伯原文下方的含义翻译 • 来源：fawazahmed0/hadith-api"),
        "No verified translation edition is available for this language/collection in our source yet; the Arabic original remains. No machine translation is used." to listOf(
            "اس زبان/مجموعے کے لیے ہمارے ماخذ میں ابھی کوئی مستند ترجمہ دستیاب نہیں؛ عربی اصل باقی ہے۔ مشینی ترجمہ استعمال نہیں ہوتا۔",
            "Aucune édition de traduction vérifiée n'est encore disponible pour cette langue/collection dans notre source ; l'original arabe demeure. Aucune traduction automatique n'est utilisée.",
            "Aún no hay una edición de traducción verificada para este idioma/colección en nuestra fuente; permanece el original árabe. No se usa traducción automática.",
            "Ainda não há edição de tradução verificada para este idioma/coleção em nossa fonte; o original árabe permanece. Não usamos tradução automática.",
            "Проверенного издания перевода для этого языка/сборника в нашем источнике пока нет; арабский оригинал сохраняется. Машинный перевод не используется.",
            "我们的来源中尚无此语言/文集的可靠翻译版本；保留阿拉伯原文。不使用机器翻译。"),
        "Translation could not be loaded (internet needed first time, then cached). The Arabic original remains." to listOf(
            "ترجمہ لوڈ نہیں ہو سکا (پہلی بار انٹرنیٹ درکار ہے، پھر محفوظ ہو جاتا ہے)۔ عربی اصل باقی ہے۔",
            "La traduction n'a pas pu être chargée (internet requis la première fois, puis mise en cache). L'original arabe demeure.",
            "No se pudo cargar la traducción (se necesita internet la primera vez y luego se guarda). Permanece el original árabe.",
            "Não foi possível carregar a tradução (internet necessária na primeira vez, depois fica guardada). O original árabe permanece.",
            "Не удалось загрузить перевод (в первый раз нужен интернет, затем сохраняется). Арабский оригинал сохраняется.",
            "无法加载翻译（首次需要联网，之后会缓存）。保留阿拉伯原文。"),
        "Texts remain Arabic" to listOf(
            "قرآن، حدیث اور اذکار کے متن عربی میں ہی رہتے ہیں۔",
            "Les textes du Coran, des hadiths et des adhkar restent en arabe.",
            "Los textos del Corán, los hadices y los adhkar permanecen en árabe.",
            "Os textos do Alcorão, dos hadiths e dos adhkar permanecem em árabe.",
            "Тексты Корана, хадисов и азкаров остаются на арабском.",
            "古兰经、圣训和记主词文本保留阿拉伯语原文。")
    )

    private val index = mapOf("ur" to 0, "fr" to 1, "es" to 2, "pt" to 3, "ru" to 4, "zh" to 5)

    /** ترجمة مفتاح إنجليزي؛ العربية تُمرر من موضع النداء. */
    fun tr(lang: String, en: String, ar: String = en): String = when (lang) {
        "ar" -> ar
        "en" -> en
        else -> index[lang]?.let { table[en]?.getOrNull(it) } ?: en
    }
}

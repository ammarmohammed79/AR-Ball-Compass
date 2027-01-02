package com.arballcompass.ui

import com.arballcompass.model.AppLanguage

/**
 * 30-Language UI Localization Table for AR Ball Compass.
 *
 * English ("en") and Arabic ("ar") are supplied directly via [AppStrings.pick].
 * This table supplies authentic native translations for the other 28 languages
 * across all Settings headers, Quick Dock tools, HUD controls, Dialogs, Profiles,
 * Map Ruler, Barometer, 360° Horizon Strip, Rangefinder, and Backup/Restore UI.
 */
object AppLocalization {

    // English key -> Map<isoCode, localizedString>
    private val translations: Map<String, Map<String, String>> = mapOf(
        "Compass Settings" to mapOf(
            "ckb" to "ڕێکخستنەکانی قیبلەنما", "tr" to "Pusula Ayarları", "fa" to "تنظیمات قطب‌نما",
            "fr" to "Paramètres de la boussole", "es" to "Ajustes de la brújula", "de" to "Kompass-Einstellungen",
            "it" to "Impostazioni bussola", "pt" to "Configurações da bússola", "ru" to "Настройки компаса",
            "zh" to "指南针设置", "zh-TW" to "指南針設定", "ja" to "コンパス設定", "ko" to "나침반 설정",
            "hi" to "कंपास सेटिंग्स", "ur" to "کمپاس کی ترتیبات", "bn" to "কম্পাস সেটিংস",
            "id" to "Pengaturan Kompas", "ms" to "Tetapan Kompas", "vi" to "Cài đặt La bàn",
            "th" to "การตั้งค่าเข็มทิศ", "nl" to "Kompasinstellingen", "pl" to "Ustawienia kompasu",
            "uk" to "Налаштування компаса", "el" to "Ρυθμίσεις πυξίδας", "sv" to "Kompassinställningar",
            "ro" to "Setări busolă", "cs" to "Nastavení kompasu", "sw" to "Mipangilio ya Dira"
        ),
        "Settings" to mapOf(
            "ckb" to "ڕێکخستن", "tr" to "Ayarlar", "fa" to "تنظیمات", "fr" to "Paramètres",
            "es" to "Ajustes", "de" to "Einstellungen", "it" to "Impostazioni", "pt" to "Ajustes",
            "ru" to "Настройки", "zh" to "设置", "zh-TW" to "設定", "ja" to "設定", "ko" to "설정",
            "hi" to "सेटिंग्स", "ur" to "ترتیبات", "bn" to "সেটিংস", "id" to "Pengaturan",
            "ms" to "Tetapan", "vi" to "Cài đặt", "th" to "ตั้งค่า", "nl" to "Instellingen",
            "pl" to "Ustawienia", "uk" to "Налаштування", "el" to "Ρυθμίσεις", "sv" to "Inställningar",
            "ro" to "Setări", "cs" to "Nastavení", "sw" to "Mipangilio"
        ),
        "NORTH REFERENCE" to mapOf(
            "ckb" to "سەرچاوەی باکوور", "tr" to "KUZEY REFERANSI", "fa" to "مرجع شمال", "fr" to "RÉFÉRENCE NORD",
            "es" to "REFERENCIA NORTE", "de" to "NORDREFERENZ", "it" to "RIFERIMENTO NORD", "pt" to "REFERÊNCIA NORTE",
            "ru" to "ОРИЕНТИР СЕВЕРА", "zh" to "北方基准", "zh-TW" to "北方基準", "ja" to "北の基準", "ko" to "북쪽 기준",
            "hi" to "उत्तर संदर्भ", "ur" to "شمال کا حوالہ", "bn" to "উত্তর রেফারেন্স", "id" to "REFERENSI UTARA",
            "ms" to "RUJUKAN UTARA", "vi" to "THAM CHIẾU HƯỚNG BẮC", "th" to "อ้างอิงทิศเหนือ", "nl" to "NOORDREFERENTIE",
            "pl" to "ODNIESIENIE PÓŁNOCY", "uk" to "ОРІЄНТИР ПІВНОЧІ", "el" to "ΑΝΑΦΟΡΑ ΒΟΡΡΑ", "sv" to "NORRREFERENS",
            "ro" to "REFERINȚĂ NORD", "cs" to "REFERENCE SEVERU", "sw" to "REJEA YA KASKAZINI"
        ),
        "True North" to mapOf(
            "ckb" to "باکووری ڕاستەقینە", "tr" to "Gerçek Kuzey", "fa" to "شمال جغرافیایی", "fr" to "Nord géographique",
            "es" to "Norte verdadero", "de" to "Geografisch Nord", "it" to "Nord vero", "pt" to "Norte verdadeiro",
            "ru" to "Истинный север", "zh" to "真北", "zh-TW" to "真北", "ja" to "真北", "ko" to "진북",
            "hi" to "सच्चा उत्तर", "ur" to "حقیقی شمال", "bn" to "সঠিক উত্তর", "id" to "Utara Sejati",
            "ms" to "Utara Sebenar", "vi" to "Bắc thực", "th" to "ทิศเหนือจริง", "nl" to "Ware Noorden",
            "pl" to "Północ rzeczywista", "uk" to "Істинна північ", "el" to "Αληθής Βορράς", "sv" to "Sant norr",
            "ro" to "Nord adevărat", "cs" to "Skutečný sever", "sw" to "Kaskazini Halisi"
        ),
        "Magnetic North" to mapOf(
            "ckb" to "باکووری موگناتیسی", "tr" to "Manyetik Kuzey", "fa" to "شمال مغناطیسی", "fr" to "Nord magnétique",
            "es" to "Norte magnético", "de" to "Magnetisch Nord", "it" to "Nord magnetico", "pt" to "Norte magnético",
            "ru" to "Магнитный север", "zh" to "磁北", "zh-TW" to "磁北", "ja" to "磁北", "ko" to "자북",
            "hi" to "चुंबकीय उत्तर", "ur" to "مقناطیسی شمال", "bn" to "চৌম্বক উত্তর", "id" to "Utara Magnetik",
            "ms" to "Utara Magnet", "vi" to "Bắc từ", "th" to "ทิศเหนือแม่เหล็ก", "nl" to "Magnetisch Noorden",
            "pl" to "Północ magnetyczna", "uk" to "Магнітна північ", "el" to "Μαγνητικός Βορράς", "sv" to "Magnetiskt norr",
            "ro" to "Nord magnetic", "cs" to "Magnetický sever", "sw" to "Kaskazini ya Sumaku"
        ),
        "Calibrate" to mapOf(
            "ckb" to "پێوانەکردن", "tr" to "Kalibre Et", "fa" to "کالیبراسیون", "fr" to "Calibrer",
            "es" to "Calibrar", "de" to "Kalibrieren", "it" to "Calibra", "pt" to "Calibrar",
            "ru" to "Калибровка", "zh" to "校准", "zh-TW" to "校準", "ja" to "校正", "ko" to "보정",
            "hi" to "कैलिब्रेट", "ur" to "کیلیبریٹ", "bn" to "ক্যালিব্রেট", "id" to "Kalibrasi",
            "ms" to "Kalibrasi", "vi" to "Hiệu chuẩn", "th" to "ปรับเทียบ", "nl" to "Kalibreren",
            "pl" to "Kalibruj", "uk" to "Калібрування", "el" to "Βαθμονόμηση", "sv" to "Kalibrera",
            "ro" to "Calibrare", "cs" to "Kalibrovat", "sw" to "Rekebisha"
        ),
        "AR Camera" to mapOf(
            "ckb" to "کامێرای AR", "tr" to "AR Kamera", "fa" to "دوربین AR", "fr" to "Caméra AR",
            "es" to "Cámara AR", "de" to "AR-Kamera", "it" to "Fotocamera AR", "pt" to "Câmera AR",
            "ru" to "AR Камера", "zh" to "AR 相机", "zh-TW" to "AR 相機", "ja" to "ARカメラ", "ko" to "AR 카메라",
            "hi" to "AR कैमरा", "ur" to "AR کیمرہ", "bn" to "AR ক্যামেরা", "id" to "Kamera AR",
            "ms" to "Kamera AR", "vi" to "Camera AR", "th" to "กล้อง AR", "nl" to "AR-camera",
            "pl" to "Kamera AR", "uk" to "AR Камера", "el" to "Κάμερα AR", "sv" to "AR-kamera",
            "ro" to "Cameră AR", "cs" to "AR Kamera", "sw" to "Kamera ya AR"
        ),
        "More" to mapOf(
            "ckb" to "زیاتر", "tr" to "Daha Fazla", "fa" to "بیشتر", "fr" to "Plus",
            "es" to "Más", "de" to "Mehr", "it" to "Altro", "pt" to "Mais",
            "ru" to "Ещё", "zh" to "更多", "zh-TW" to "更多", "ja" to "その他", "ko" to "더보기",
            "hi" to "अधिक", "ur" to "مزید", "bn" to "আরও", "id" to "Lainnya",
            "ms" to "Lagi", "vi" to "Thêm", "th" to "เพิ่มเติม", "nl" to "Meer",
            "pl" to "Więcej", "uk" to "Ще", "el" to "Περισσότερα", "sv" to "Mer",
            "ro" to "Mai mult", "cs" to "Více", "sw" to "Zaidi"
        ),
        "Quick Dock Tools" to mapOf(
            "ckb" to "ئامرازە خێراکان", "tr" to "Hızlı Araçlar", "fa" to "ابزارهای سریع", "fr" to "Outils rapides",
            "es" to "Herramientas rápidas", "de" to "Schnellwerkzeuge", "it" to "Strumenti rapidi", "pt" to "Ferramentas rápidas",
            "ru" to "Быстрые инструменты", "zh" to "快捷工具", "zh-TW" to "快捷工具", "ja" to "クイックツール", "ko" to "빠른 도구",
            "hi" to "त्वरित उपकरण", "ur" to "فوری آلات", "bn" to "দ্রুত টুলস", "id" to "Alat Cepat",
            "ms" to "Alat Pantas", "vi" to "Công cụ nhanh", "th" to "เครื่องมือด่วน", "nl" to "Snelle tools",
            "pl" to "Szybkie narzędzia", "uk" to "Швидкі інструменти", "el" to "Γρήγορα εργαλεία", "sv" to "Snabbverktyg",
            "ro" to "Instrumente rapide", "cs" to "Rychlé nástroje", "sw" to "Zana za Haraka"
        ),
        "Contrast" to mapOf(
            "ckb" to "کۆنتراست", "tr" to "Kontrast", "fa" to "کنتراست", "fr" to "Contraste",
            "es" to "Contraste", "de" to "Kontrast", "it" to "Contrasto", "pt" to "Contraste",
            "ru" to "Контраст", "zh" to "高对比度", "zh-TW" to "高對比", "ja" to "コントラスト", "ko" to "대비",
            "hi" to "कंट्रास्ट", "ur" to "کنٹراسٹ", "bn" to "কনট্রাস্ট", "id" to "Kontras",
            "ms" to "Kontras", "vi" to "Tương phản", "th" to "คอนทราสต์", "nl" to "Contrast",
            "pl" to "Kontrast", "uk" to "Контраст", "el" to "Αντίθεση", "sv" to "Kontrast",
            "ro" to "Contrast", "cs" to "Kontrast", "sw" to "Tofauti"
        ),
        "Search" to mapOf(
            "ckb" to "گەڕان", "tr" to "Ara", "fa" to "جستجو", "fr" to "Rechercher",
            "es" to "Buscar", "de" to "Suchen", "it" to "Cerca", "pt" to "Buscar",
            "ru" to "Поиск", "zh" to "搜索", "zh-TW" to "搜尋", "ja" to "検索", "ko" to "검색",
            "hi" to "खोजें", "ur" to "تلاش", "bn" to "খুঁজুন", "id" to "Cari",
            "ms" to "Cari", "vi" to "Tìm kiếm", "th" to "ค้นหา", "nl" to "Zoeken",
            "pl" to "Szukaj", "uk" to "Пошук", "el" to "Αναζήτηση", "sv" to "Sök",
            "ro" to "Căutare", "cs" to "Hledat", "sw" to "Tafuta"
        ),
        "Map" to mapOf(
            "ckb" to "نەخشە", "tr" to "Harita", "fa" to "نقشه", "fr" to "Carte",
            "es" to "Mapa", "de" to "Karte", "it" to "Mappa", "pt" to "Mapa",
            "ru" to "Карта", "zh" to "地图", "zh-TW" to "地圖", "ja" to "地図", "ko" to "지도",
            "hi" to "नक्शा", "ur" to "نقشہ", "bn" to "মানচিত্র", "id" to "Peta",
            "ms" to "Peta", "vi" to "Bản đồ", "th" to "แผนที่", "nl" to "Kaart",
            "pl" to "Mapa", "uk" to "Карта", "el" to "Χάρτης", "sv" to "Karta",
            "ro" to "Hartă", "cs" to "Mapa", "sw" to "Ramani"
        ),
        "Route" to mapOf(
            "ckb" to "ڕێگا", "tr" to "Rota", "fa" to "مسیر", "fr" to "Itinéraire",
            "es" to "Ruta", "de" to "Route", "it" to "Percorso", "pt" to "Rota",
            "ru" to "Маршрут", "zh" to "路线", "zh-TW" to "路線", "ja" to "ルート", "ko" to "경로",
            "hi" to "मार्ग", "ur" to "راستہ", "bn" to "রুট", "id" to "Rute",
            "ms" to "Laluan", "vi" to "Lộ trình", "th" to "เส้นทาง", "nl" to "Route",
            "pl" to "Trasa", "uk" to "Маршрут", "el" to "Διαδρομή", "sv" to "Rutt",
            "ro" to "Rută", "cs" to "Trasa", "sw" to "Njia"
        ),
        "Qibla" to mapOf(
            "ckb" to "قیبلە", "tr" to "Kıble", "fa" to "قبله", "fr" to "Qibla",
            "es" to "Alquibla", "de" to "Qibla", "it" to "Qibla", "pt" to "Qibla",
            "ru" to "Кибла", "zh" to "朝向", "zh-TW" to "朝向", "ja" to "キブラ", "ko" to "키블라",
            "hi" to "क़िबला", "ur" to "قبلہ", "bn" to "কিবলা", "id" to "Kiblat",
            "ms" to "Kiblat", "vi" to "Qibla", "th" to "กิบลัต", "nl" to "Qibla",
            "pl" to "Kibla", "uk" to "Кібла", "el" to "Κίμπλα", "sv" to "Qibla",
            "ro" to "Qibla", "cs" to "Qibla", "sw" to "Qibla"
        ),
        "Layers" to mapOf(
            "ckb" to "چینەکان", "tr" to "Katmanlar", "fa" to "لایه‌ها", "fr" to "Calques",
            "es" to "Capas", "de" to "Ebenen", "it" to "Livelli", "pt" to "Camadas",
            "ru" to "Слои", "zh" to "图层", "zh-TW" to "圖層", "ja" to "レイヤー", "ko" to "레이어",
            "hi" to "परतें", "ur" to "تہیں", "bn" to "স্তর", "id" to "Lapisan",
            "ms" to "Lapisan", "vi" to "Lớp", "th" to "เลเยอร์", "nl" to "Lagen",
            "pl" to "Warstwy", "uk" to "Шари", "el" to "Επίπεδα", "sv" to "Lager",
            "ro" to "Straturi", "cs" to "Vrstvy", "sw" to "Tabaka"
        ),
        "Profiles" to mapOf(
            "ckb" to "دۆخەکان", "tr" to "Profiller", "fa" to "پروفایل‌ها", "fr" to "Profils",
            "es" to "Perfiles", "de" to "Profile", "it" to "Profili", "pt" to "Perfis",
            "ru" to "Профили", "zh" to "场景模式", "zh-TW" to "場景模式", "ja" to "プロファイル", "ko" to "프로필",
            "hi" to "प्रोफ़ाइल", "ur" to "پروفائلز", "bn" to "প্রোফাইল", "id" to "Profil",
            "ms" to "Profil", "vi" to "Hồ sơ", "th" to "โปรไฟล์", "nl" to "Profielen",
            "pl" to "Profile", "uk" to "Профілі", "el" to "Προφίλ", "sv" to "Profiler",
            "ro" to "Profiluri", "cs" to "Profily", "sw" to "Wasifu"
        ),
        "Smart Profiles" to mapOf(
            "ckb" to "دۆخە زیرەکەکان", "tr" to "Akıllı Profiller", "fa" to "پروفایل‌های هوشمند", "fr" to "Profils intelligents",
            "es" to "Perfiles inteligentes", "de" to "Intelligente Profile", "it" to "Profili intelligenti", "pt" to "Perfis inteligentes",
            "ru" to "Умные профили", "zh" to "智能场景模式", "zh-TW" to "智慧場景模式", "ja" to "スマートプロファイル", "ko" to "스마트 프로필",
            "hi" to "स्मार्ट प्रोफ़ाइल", "ur" to "سمارٹ پروفائلز", "bn" to "স্মার্ট প্রোফাইল", "id" to "Profil Cerdas",
            "ms" to "Profil Pintar", "vi" to "Hồ sơ thông minh", "th" to "โปรไฟล์อัจฉริยะ", "nl" to "Slimme profielen",
            "pl" to "Inteligentne profile", "uk" to "Розумні профілі", "el" to "Έξυπνα προφίλ", "sv" to "Smarta profiler",
            "ro" to "Profiluri inteligente", "cs" to "Chytré profily", "sw" to "Wasifu Mahiri"
        ),
        "Barometer" to mapOf(
            "ckb" to "پەستانی هەوا", "tr" to "Barometre", "fa" to "فشارسنج", "fr" to "Baromètre",
            "es" to "Barómetro", "de" to "Barometer", "it" to "Barometro", "pt" to "Barômetro",
            "ru" to "Барометр", "zh" to "气压计", "zh-TW" to "氣壓計", "ja" to "気圧計", "ko" to "기압계",
            "hi" to "बैरोमीटर", "ur" to "بیرومیٹر", "bn" to "ব্যারোমিটার", "id" to "Barometer",
            "ms" to "Barometer", "vi" to "Khí áp kế", "th" to "บารอมิเตอร์", "nl" to "Barometer",
            "pl" to "Barometr", "uk" to "Барометр", "el" to "Βαρόμετρο", "sv" to "Barometer",
            "ro" to "Barometru", "cs" to "Barometr", "sw" to "Baromita"
        ),
        "Barometric Altimeter & Weather" to mapOf(
            "ckb" to "بەرزیپێوی هەوا و کەشوهەوا", "tr" to "Barometrik Altimetre ve Hava", "fa" to "ارتفاع‌سنج و فشار هوا",
            "fr" to "Altimètre barométrique & Météo", "es" to "Altímetro barométrico y Clima", "de" to "Barometrischer Höhenmesser",
            "it" to "Altimetro barometrico e Meteo", "pt" to "Altímetro barométrico e Clima", "ru" to "Барометрический высотомер",
            "zh" to "气压高度计与天气趋势", "zh-TW" to "氣壓高度計與天氣趨勢", "ja" to "気圧高度計・天気傾向", "ko" to "기압 고도계 및 날씨 추세",
            "hi" to "बैरोमेट्रिक अल्टीमीटर और मौसम", "ur" to "بیرومیٹرک الٹی میٹر اور موسم", "bn" to "ব্যারোমেট্রিক অল্টিমিটার",
            "id" to "Altimeter Barometrik & Cuaca", "ms" to "Altimeter Barometrik & Cuaca", "vi" to "Độ cao khí áp & Thời tiết",
            "th" to "วัดความสูงด้วยความกดอากาศ", "nl" to "Barometrische hoogtemeter", "pl" to "Wysokościomierz barometryczny",
            "uk" to "Барометричний висотомір", "el" to "Βαρομετρικό υψόμετρο", "sv" to "Barometrisk höjdmätare",
            "ro" to "Altimetru barometric & Vreme", "cs" to "Barometrický výškoměr", "sw" to "Kipima Mwinuko cha Hewa"
        ),
        "360° Strip" to mapOf(
            "ckb" to "شریتی 360°", "tr" to "360° Şerit", "fa" to "نوار 360°", "fr" to "Bande 360°",
            "es" to "Franja 360°", "de" to "360°-Band", "it" to "Striscia 360°", "pt" to "Faixa 360°",
            "ru" to "Лента 360°", "zh" to "360°全景", "zh-TW" to "360°全景", "ja" to "360°帯", "ko" to "360° 파노라마",
            "hi" to "360° पट्टी", "ur" to "360° پٹی", "bn" to "360° প্যানোরামা", "id" to "Strip 360°",
            "ms" to "Jalur 360°", "vi" to "Dải 360°", "th" to "แถบ 360°", "nl" to "360°-strip",
            "pl" to "Pasek 360°", "uk" to "Смуга 360°", "el" to "Λωρίδα 360°", "sv" to "360°-remsa",
            "ro" to "Bandă 360°", "cs" to "360° pás", "sw" to "Ukanda 360°"
        ),
        "360° Horizon Panorama" to mapOf(
            "ckb" to "پانۆرامای ئاسۆی 360°", "tr" to "360° Ufuk Panoraması", "fa" to "پانورامای افق 360°",
            "fr" to "Panorama d'horizon 360°", "es" to "Panorama del horizonte 360°", "de" to "360°-Horizontpanorama",
            "it" to "Panorama orizzonte 360°", "pt" to "Panorama do horizonte 360°", "ru" to "Панорама горизонта 360°",
            "zh" to "360° 地平线全景", "zh-TW" to "360° 地平線全景", "ja" to "360° 地平線パノラマ", "ko" to "360° 지평선 파노라마",
            "hi" to "360° क्षितिज पैनोरमा", "ur" to "360° افق پینوراما", "bn" to "360° দিগন্ত প্যানোরামা",
            "id" to "Panorama Cakrawala 360°", "ms" to "Panorama Horizon 360°", "vi" to "Toàn cảnh chân trời 360°",
            "th" to "พาโนรามาเส้นขอบฟ้า 360°", "nl" to "360° Horizonpanorama", "pl" to "Panorama horyzontu 360°",
            "uk" to "Панорама горизонту 360°", "el" to "Πανόραμα ορίζοντα 360°", "sv" to "360° horisontpanorama",
            "ro" to "Panoramă orizont 360°", "cs" to "360° panorama horizontu", "sw" to "Mandhari ya Upeo 360°"
        ),
        "Rangefinder" to mapOf(
            "ckb" to "مەوداپێو", "tr" to "Mesafe Ölçer", "fa" to "فاصله‌یاب", "fr" to "Télémètre",
            "es" to "Telémetro", "de" to "Entfernungsmesser", "it" to "Telemetro", "pt" to "Telêmetro",
            "ru" to "Дальномер", "zh" to "测距仪", "zh-TW" to "測距儀", "ja" to "距離計", "ko" to "거리 측정기",
            "hi" to "रेंजफाइंडर", "ur" to "رینج فائنڈر", "bn" to "রেঞ্জফাইন্ডার", "id" to "Pengukur Jarak",
            "ms" to "Pengukur Jarak", "vi" to "Máy đo khoảng cách", "th" to "วัดระยะทาง", "nl" to "Afstandsmeter",
            "pl" to "Dalmierz", "uk" to "Далекомір", "el" to "Αποστασιόμετρο", "sv" to "Avståndsmätare",
            "ro" to "Telemetru", "cs" to "Dálkoměr", "sw" to "Kipima Umbali"
        ),
        "AR Stadia Rangefinder" to mapOf(
            "ckb" to "مەوداپێوی بینراوی AR", "tr" to "AR Optik Mesafe Ölçer", "fa" to "فاصله‌یاب بصری AR",
            "fr" to "Télémètre optique AR", "es" to "Telémetro visual AR", "de" to "Optischer AR-Entfernungsmesser",
            "it" to "Telemetro visivo AR", "pt" to "Telêmetro visual AR", "ru" to "AR Оптический дальномер",
            "zh" to "AR 光学测距/测高仪", "zh-TW" to "AR 光學測距/測高儀", "ja" to "AR 光学距離・高さ計", "ko" to "AR 광학 거리·높이 측정기",
            "hi" to "AR विज़ुअल रेंजफाइंडर", "ur" to "AR بصری رینج فائنڈر", "bn" to "AR ভিজ্যুয়াল রেঞ্জফাইন্ডার",
            "id" to "Pengukur Jarak Visual AR", "ms" to "Pengukur Jarak Visual AR", "vi" to "Đo khoảng cách quang học AR",
            "th" to "วัดระยะและสูงด้วยกล้อง AR", "nl" to "AR Visuele Afstandsmeter", "pl" to "Wizualny dalmierz AR",
            "uk" to "AR Оптичний далекомір", "el" to "Οπτικό αποστασιόμετρο AR", "sv" to "AR optisk avståndsmätare",
            "ro" to "Telemetru vizual AR", "cs" to "AR optický dálkoměr", "sw" to "Kipima Umbali cha AR"
        ),
        "Ruler & Area" to mapOf(
            "ckb" to "پێوەر و ڕووبەر", "tr" to "Cetvel ve Alan", "fa" to "خط‌کش و مساحت", "fr" to "Règle & Surface",
            "es" to "Regla y Área", "de" to "Lineal & Fläche", "it" to "Righello e Area", "pt" to "Régua e Área",
            "ru" to "Линейка и площадь", "zh" to "测距与面积", "zh-TW" to "測距與面積", "ja" to "距離・面積測定", "ko" to "거리 및 면적",
            "hi" to "दूरी और क्षेत्रफल", "ur" to "فاصلہ اور رقبہ", "bn" to "দূরত্ব ও ক্ষেত্রফল", "id" to "Penggaris & Luas",
            "ms" to "Pembaris & Luas", "vi" to "Thước đo & Diện tích", "th" to "วัดระยะและพื้นที่", "nl" to "Liniaal & Oppervlakte",
            "pl" to "Linijka i powierzchnia", "uk" to "Лінійка і площа", "el" to "Χάρακας & Εμβαδόν", "sv" to "Linjal & Area",
            "ro" to "Riglă & Suprafață", "cs" to "Pravítko a plocha", "sw" to "Rula na Eneo"
        ),
        "Drop Pin" to mapOf(
            "ckb" to "دانانی خاڵ", "tr" to "İğne Bırak", "fa" to "نشان‌گذاری", "fr" to "Placer un repère",
            "es" to "Colocar pin", "de" to "Pin setzen", "it" to "Metti segnaposto", "pt" to "Marcar ponto",
            "ru" to "Поставить точку", "zh" to "放置标记", "zh-TW" to "放置標記", "ja" to "ピンを置く", "ko" to "핀 놓기",
            "hi" to "पिन लगाएं", "ur" to "پن لگائیں", "bn" to "পিন দিন", "id" to "Letakkan Pin",
            "ms" to "Letak Pin", "vi" to "Thả ghim", "th" to "ปักหมุด", "nl" to "Speld plaatsen",
            "pl" to "Postaw pinezkę", "uk" to "Поставити мітку", "el" to "Τοποθέτηση πινέζας", "sv" to "Släpp nål",
            "ro" to "Plasează pin", "cs" to "Umístit špendlík", "sw" to "Weka Pini"
        ),
        "App Language (30 Languages)" to mapOf(
            "ckb" to "زمانی بەرنامە (30 زمان)", "tr" to "Uygulama Dili (30 Dil)", "fa" to "زبان برنامه (30 زبان)",
            "fr" to "Langue de l'application (30)", "es" to "Idioma de la app (30 idiomas)", "de" to "App-Sprache (30 Sprachen)",
            "it" to "Lingua dell'app (30 lingue)", "pt" to "Idioma do app (30 idiomas)", "ru" to "Язык приложения (30 языков)",
            "zh" to "应用语言（30种语言）", "zh-TW" to "應用程式語言（30種語言）", "ja" to "アプリの言語（30言語）", "ko" to "앱 언어 (30개 언어)",
            "hi" to "ऐप भाषा (30 भाषाएँ)", "ur" to "ایپ کی زبان (30 زبانیں)", "bn" to "অ্যাপের ভাষা (৩০টি ভাষা)",
            "id" to "Bahasa Aplikasi (30 Bahasa)", "ms" to "Bahasa Aplikasi (30 Bahasa)", "vi" to "Ngôn ngữ ứng dụng (30)",
            "th" to "ภาษาของแอป (30 ภาษา)", "nl" to "App-taal (30 talen)", "pl" to "Język aplikacji (30 języków)",
            "uk" to "Мова додатку (30 мов)", "el" to "Γλώσσα εφαρμογής (30)", "sv" to "Appspråk (30 språk)",
            "ro" to "Limba aplicației (30 limbi)", "cs" to "Jazyk aplikace (30 jazyků)", "sw" to "Lugha ya Programu (30)"
        ),
        "City & Place Names Language (30)" to mapOf(
            "ckb" to "زمانی ناوی شار و شوێنەکان (30)", "tr" to "Şehir ve Yer Adları Dili (30)", "fa" to "زبان نام شهرها و مکان‌ها (30)",
            "fr" to "Langue des villes et lieux (30)", "es" to "Idioma de ciudades y lugares (30)", "de" to "Sprache für Städte & Orte (30)",
            "it" to "Lingua città e luoghi (30)", "pt" to "Idioma de cidades e locais (30)", "ru" to "Язык городов и мест (30)",
            "zh" to "城市与地名语言（30种）", "zh-TW" to "城市與地名語言（30種）", "ja" to "都市・地名の言語（30言語）", "ko" to "도시 및 지명 언어 (30개)",
            "hi" to "शहर और स्थान भाषा (30)", "ur" to "شہروں اور مقامات کی زبان (30)", "bn" to "শহর ও স্থানের ভাষা (৩০)",
            "id" to "Bahasa Nama Kota & Tempat (30)", "ms" to "Bahasa Nama Bandar & Tempat (30)", "vi" to "Ngôn ngữ tên thành phố (30)",
            "th" to "ภาษาชื่อเมืองและสถานที่ (30)", "nl" to "Taal voor steden & plaatsen (30)", "pl" to "Język nazw miast i miejsc (30)",
            "uk" to "Мова назв міст і місць (30)", "el" to "Γλώσσα πόλεων & τόπων (30)", "sv" to "Språk för städer & platser (30)",
            "ro" to "Limba orașelor și locurilor (30)", "cs" to "Jazyk názvů měst a míst (30)", "sw" to "Lugha ya Miji na Maeneo (30)"
        ),
        "FULL BACKUP & RESTORE" to mapOf(
            "ckb" to "پاشەکەوت و گێڕانەوەی تەواو", "tr" to "TAM YEDEKLEME VE GERİ YÜKLEME", "fa" to "پشتیبان‌گیری و بازیابی کامل",
            "fr" to "SAUVEGARDE ET RESTAURATION", "es" to "COPIA DE SEGURIDAD Y RESTAURACIÓN", "de" to "SICHERUNG & WIEDERHERSTELLUNG",
            "it" to "BACKUP E RIPRISTINO COMPLETO", "pt" to "BACKUP E RESTAURAÇÃO COMPLETOS", "ru" to "РЕЗЕРВНОЕ КОПИРОВАНИЕ",
            "zh" to "完整备份与恢复", "zh-TW" to "完整備份與還原", "ja" to "完全バックアップと復元", "ko" to "전체 백업 및 복원",
            "hi" to "पूर्ण बैकअप और पुनर्स्थापना", "ur" to "مکمل بیک اپ اور بحالی", "bn" to "সম্পূর্ণ ব্যাকআপ ও রিস্টোর",
            "id" to "CADANGAN & PEMULIHAN PENUH", "ms" to "SANDARAN & PULIHAN PENUH", "vi" to "SAO LƯU & KHÔI PHỤC TOÀN BỘ",
            "th" to "สำรองและกู้คืนข้อมูลทั้งหมด", "nl" to "VOLLEDIGE BACK-UP & HERSTEL", "pl" to "PEŁNA KOPIA ZAPASOWA",
            "uk" to "РЕЗЕРВНЕ КОПІЮВАННЯ", "el" to "ΑΝΤΙΓΡΑΦΟ ΑΣΦΑΛΕΙΑΣ & ΕΠΑΝΑΦΟΡΑ", "sv" to "SÄKERHETSKOPIA & ÅTERSTÄLL",
            "ro" to "BACKUP ȘI RESTAURARE COMPLETĂ", "cs" to "ÚPLNÁ ZÁLOHA A OBNOVA", "sw" to "HIFADHI NA REJESHA DATA"
        ),
        "Export Full Backup" to mapOf(
            "ckb" to "پاشەکەوتکردنی هەموو داتاکان", "tr" to "Tam Yedeği Dışa Aktar", "fa" to "خروجی پشتیبان کامل",
            "fr" to "Exporter la sauvegarde", "es" to "Exportar copia completa", "de" to "Vollständiges Backup exportieren",
            "it" to "Esporta backup completo", "pt" to "Exportar backup completo", "ru" to "Экспорт резервной копии",
            "zh" to "导出完整备份", "zh-TW" to "匯出完整備份", "ja" to "完全バックアップを保存", "ko" to "전체 백업 내보내기",
            "hi" to "पूर्ण बैकअप निर्यात करें", "ur" to "مکمل بیک اپ محفوظ کریں", "bn" to "সম্পূর্ণ ব্যাকআপ এক্সপোর্ট",
            "id" to "Ekspor Cadangan Penuh", "ms" to "Eksport Sandaran Penuh", "vi" to "Xuất bản sao lưu",
            "th" to "ส่งออกข้อมูลสำรองทั้งหมด", "nl" to "Volledige back-up exporteren", "pl" to "Eksportuj pełną kopię",
            "uk" to "Експорт резервної копії", "el" to "Εξαγωγή αντιγράφου", "sv" to "Exportera säkerhetskopia",
            "ro" to "Exportă backup complet", "cs" to "Exportovat zálohu", "sw" to "Hamisha Nakala Kamili"
        ),
        "Restore Backup" to mapOf(
            "ckb" to "گێڕانەوەی پاشەکەوت", "tr" to "Yedeği Geri Yükle", "fa" to "بازیابی پشتیبان",
            "fr" to "Restaurer la sauvegarde", "es" to "Restaurar copia", "de" to "Backup wiederherstellen",
            "it" to "Ripristina backup", "pt" to "Restaurar backup", "ru" to "Восстановить копию",
            "zh" to "恢复备份", "zh-TW" to "還原備份", "ja" to "バックアップを復元", "ko" to "백업 복원",
            "hi" to "बैकअप पुनर्स्थापित करें", "ur" to "بیک اپ بحال کریں", "bn" to "ব্যাকআপ রিস্টোর করুন",
            "id" to "Pulihkan Cadangan", "ms" to "Pulihkan Sandaran", "vi" to "Khôi phục bản sao lưu",
            "th" to "กู้คืนข้อมูลสำรอง", "nl" to "Back-up herstellen", "pl" to "Przywróć kopię",
            "uk" to "Відновити копію", "el" to "Επαναφορά αντιγράφου", "sv" to "Återställ kopia",
            "ro" to "Restaurează backup", "cs" to "Obnovit zálohu", "sw" to "Rejesha Nakala"
        ),
        "ABOUT" to mapOf(
            "ckb" to "دەربارە", "tr" to "HAKKINDA", "fa" to "درباره", "fr" to "À PROPOS",
            "es" to "ACERCA DE", "de" to "ÜBER", "it" to "INFO", "pt" to "SOBRE",
            "ru" to "О ПРОГРАММЕ", "zh" to "关于", "zh-TW" to "關於", "ja" to "アプリについて", "ko" to "정보",
            "hi" to "परिचय", "ur" to "تعارف", "bn" to "সম্পর্কে", "id" to "TENTANG",
            "ms" to "PERIHAL", "vi" to "GIỚI THIỆU", "th" to "เกี่ยวกับ", "nl" to "OVER",
            "pl" to "O APLIKACJI", "uk" to "ПРО ПРОГРАМУ", "el" to "ΣΧΕΤΙΚΑ", "sv" to "OM",
            "ro" to "DESPRE", "cs" to "O APLIKACI", "sw" to "KUHUSU"
        ),
        "Check for Updates" to mapOf(
            "ckb" to "پشکنین بۆ نوێکردنەوە", "tr" to "Güncellemeleri Kontrol Et", "fa" to "بررسی به‌روزرسانی",
            "fr" to "Vérifier les mises à jour", "es" to "Buscar actualizaciones", "de" to "Nach Updates suchen",
            "it" to "Controlla aggiornamenti", "pt" to "Verificar atualizações", "ru" to "Проверить обновления",
            "zh" to "检查更新", "zh-TW" to "檢查更新", "ja" to "アップデートを確認", "ko" to "업데이트 확인",
            "hi" to "अपडेट जांचें", "ur" to "اپ ڈیٹس چیک کریں", "bn" to "আপডেট পরীক্ষা করুন",
            "id" to "Periksa Pembaruan", "ms" to "Semak Kemas Kini", "vi" to "Kiểm tra cập nhật",
            "th" to "ตรวจสอบการอัปเดต", "nl" to "Controleren op updates", "pl" to "Sprawdź aktualizacje",
            "uk" to "Перевірити оновлення", "el" to "Έλεγχος ενημερώσεων", "sv" to "Sök efter uppdateringar",
            "ro" to "Verifică actualizări", "cs" to "Zkontrolovat aktualizace", "sw" to "Angalia Sasisho"
        ),
        "Source Code" to mapOf(
            "ckb" to "کۆدی سەرچاوە", "tr" to "Kaynak Kodu", "fa" to "کد منبع", "fr" to "Code source",
            "es" to "Código fuente", "de" to "Quellcode", "it" to "Codice sorgente", "pt" to "Código-fonte",
            "ru" to "Исходный код", "zh" to "源代码", "zh-TW" to "原始碼", "ja" to "ソースコード", "ko" to "소스 코드",
            "hi" to "स्रोत कोड", "ur" to "سورس کوڈ", "bn" to "সোর্স কোড", "id" to "Kode Sumber",
            "ms" to "Kod Sumber", "vi" to "Mã nguồn", "th" to "ซอร์สโค้ด", "nl" to "Broncode",
            "pl" to "Kod źródłowy", "uk" to "Вихідний код", "el" to "Πηγαίος κώδικας", "sv" to "Källkod",
            "ro" to "Cod sursă", "cs" to "Zdrojový kód", "sw" to "Msimbo Chanzo"
        ),
        "Coordinate Format" to mapOf(
            "ckb" to "شێوازی پۆتانەکان", "tr" to "Koordinat Formatı", "fa" to "قالب مختصات", "fr" to "Format des coordonnées",
            "es" to "Formato de coordenadas", "de" to "Koordinatenformat", "it" to "Formato coordinate", "pt" to "Formato de coordenadas",
            "ru" to "Формат координат", "zh" to "坐标格式", "zh-TW" to "座標格式", "ja" to "座標形式", "ko" to "좌표 형식",
            "hi" to "निर्देशांक प्रारूप", "ur" to "کوآرڈینیٹ فارمیٹ", "bn" to "স্থানাঙ্ক ফর্ম্যাট", "id" to "Format Koordinat",
            "ms" to "Format Koordinat", "vi" to "Định dạng tọa độ", "th" to "รูปแบบพิกัด", "nl" to "Coördinaatnotatie",
            "pl" to "Format współrzędnych", "uk" to "Формат координат", "el" to "Μορφή συντεταγμένων", "sv" to "Koordinatformat",
            "ro" to "Format coordonate", "cs" to "Formát souřadnic", "sw" to "Muundo wa Majira"
        ),
        "HORIZON CITIES & PEAKS" to mapOf(
            "ckb" to "شار و لوتکەکانی ئاسۆ", "tr" to "UFUK ŞEHİRLERİ VE ZİRVELER", "fa" to "شهرها و قله‌های افق",
            "fr" to "VILLES ET SOMMETS", "es" to "CIUDADES Y CUMBRES", "de" to "STÄDTE & GIPFEL AM HORIZONT",
            "it" to "CITTÀ E VETTE", "pt" to "CIDADES E PICOS", "ru" to "ГОРОДА И ВЕРШИНЫ",
            "zh" to "地平线城市与山峰", "zh-TW" to "地平線城市與山峰", "ja" to "都市と山頂", "ko" to "지평선 도시 및 봉우리",
            "hi" to "क्षितिज शहर और चोटियाँ", "ur" to "افق کے شہر اور چوٹیاں", "bn" to "দিগন্তের শহর ও শৃঙ্গ",
            "id" to "KOTA & PUNCAK CAKRAWALA", "ms" to "BANDAR & PUNCAK", "vi" to "THÀNH PHỐ & ĐỈNH NÚI",
            "th" to "เมืองและยอดเขาบนเส้นขอบฟ้า", "nl" to "STEDEN & TOPPEN", "pl" to "MIASTA I SZCZYTY",
            "uk" to "МІСТА ТА ВЕРШИНИ", "el" to "ΠΟΛΕΙΣ & ΚΟΡΥΦΕΣ", "sv" to "STÄDER & TOPPAR",
            "ro" to "ORAȘE ȘI VÂRFURI", "cs" to "MĚSTA A VRCHOLY", "sw" to "MIJI NA VILELE"
        ),
        "Show Horizon Cities" to mapOf(
            "ckb" to "پیشاندانی شارەکانی ئاسۆ", "tr" to "Ufuk Şehirlerini Göster", "fa" to "نمایش شهرهای افق",
            "fr" to "Afficher les villes", "es" to "Mostrar ciudades", "de" to "Städte anzeigen",
            "it" to "Mostra città", "pt" to "Mostrar cidades", "ru" to "Показывать города",
            "zh" to "显示地平线城市", "zh-TW" to "顯示地平線城市", "ja" to "都市を表示", "ko" to "도시 표시",
            "hi" to "शहर दिखाएं", "ur" to "شہر دکھائیں", "bn" to "শহর দেখান", "id" to "Tampilkan Kota",
            "ms" to "Papar Bandar", "vi" to "Hiện thành phố", "th" to "แสดงเมือง", "nl" to "Steden tonen",
            "pl" to "Pokaż miasta", "uk" to "Показувати міста", "el" to "Εμφάνιση πόλεων", "sv" to "Visa städer",
            "ro" to "Arată orașele", "cs" to "Zobrazit města", "sw" to "Onyesha Miji"
        ),
        "Show Mountain Peaks" to mapOf(
            "ckb" to "پیشاندانی لوتکە چیاکان", "tr" to "Dağ Zirvelerini Göster", "fa" to "نمایش قله‌های کوه",
            "fr" to "Afficher les sommets", "es" to "Mostrar picos", "de" to "Berggipfel anzeigen",
            "it" to "Mostra vette", "pt" to "Mostrar picos", "ru" to "Показывать вершины",
            "zh" to "显示山峰", "zh-TW" to "顯示山峰", "ja" to "山頂を表示", "ko" to "산봉우리 표시",
            "hi" to "पर्वत चोटियाँ दिखाएं", "ur" to "پہاڑی چوٹیاں دکھائیں", "bn" to "পর্বতশৃঙ্গ দেখান",
            "id" to "Tampilkan Puncak Gunung", "ms" to "Papar Puncak Gunung", "vi" to "Hiện đỉnh núi",
            "th" to "แสดงยอดเขา", "nl" to "Bergtoppen tonen", "pl" to "Pokaż szczyty", "uk" to "Показувати вершини",
            "el" to "Εμφάνιση κορυφών", "sv" to "Visa bergstoppar", "ro" to "Arată vârfurile", "cs" to "Zobrazit vrcholy", "sw" to "Onyesha Vilele"
        ),
        "Ball Style" to mapOf(
            "ckb" to "شێوازی تۆپ", "tr" to "Küre Stili", "fa" to "سبک کره", "fr" to "Style sphère",
            "es" to "Estilo esfera", "de" to "Kugel-Stil", "it" to "Stile sfera", "pt" to "Estilo esfera",
            "ru" to "Стиль сферы", "zh" to "球体样式", "zh-TW" to "球體樣式", "ja" to "球体スタイル", "ko" to "구체 스타일",
            "hi" to "बॉल शैली", "ur" to "بال اسٹائل", "bn" to "বল স্টাইল", "id" to "Gaya Bola",
            "ms" to "Gaya Bola", "vi" to "Kiểu cầu", "th" to "สไตล์ทรงกลม", "nl" to "Bolstijl",
            "pl" to "Styl kuli", "uk" to "Стиль сфери", "el" to "Στυλ σφαίρας", "sv" to "Klotstil",
            "ro" to "Stil sferă", "cs" to "Styl koule", "sw" to "Mtindo wa Mpira"
        ),
        "Close" to mapOf(
            "ckb" to "داخستن", "tr" to "Kapat", "fa" to "بستن", "fr" to "Fermer",
            "es" to "Cerrar", "de" to "Schließen", "it" to "Chiudi", "pt" to "Fechar",
            "ru" to "Закрыть", "zh" to "关闭", "zh-TW" to "關閉", "ja" to "閉じる", "ko" to "닫기",
            "hi" to "बंद करें", "ur" to "بند کریں", "bn" to "বন্ধ করুন", "id" to "Tutup",
            "ms" to "Tutup", "vi" to "Đóng", "th" to "ปิด", "nl" to "Sluiten",
            "pl" to "Zamknij", "uk" to "Закрити", "el" to "Κλείσιμο", "sv" to "Stäng",
            "ro" to "Închide", "cs" to "Zavřít", "sw" to "Funga"
        ),
        "Done" to mapOf(
            "ckb" to "تەواو", "tr" to "Bitti", "fa" to "انجام شد", "fr" to "Terminé",
            "es" to "Listo", "de" to "Fertig", "it" to "Fatto", "pt" to "Concluído",
            "ru" to "Готово", "zh" to "完成", "zh-TW" to "完成", "ja" to "完了", "ko" to "완료",
            "hi" to "पूर्ण", "ur" to "مکمل", "bn" to "সম্পন্ন", "id" to "Selesai",
            "ms" to "Selesai", "vi" to "Xong", "th" to "เสร็จสิ้น", "nl" to "Klaar",
            "pl" to "Gotowe", "uk" to "Готово", "el" to "Τέλος", "sv" to "Klar",
            "ro" to "Gata", "cs" to "Hotovo", "sw" to "Imekamilika"
        ),
        "Off" to mapOf(
            "ckb" to "کوژاوە", "tr" to "Kapalı", "fa" to "خاموش", "fr" to "Désactivé",
            "es" to "Desactivado", "de" to "Aus", "it" to "Disattivato", "pt" to "Desligado",
            "ru" to "Выкл", "zh" to "关闭", "zh-TW" to "關閉", "ja" to "オフ", "ko" to "끄기",
            "hi" to "बंद", "ur" to "بند", "bn" to "বন্ধ", "id" to "Mati",
            "ms" to "Mati", "vi" to "Tắt", "th" to "ปิด", "nl" to "Uit",
            "pl" to "Wył.", "uk" to "Вимк", "el" to "Ανενεργό", "sv" to "Av",
            "ro" to "Oprit", "cs" to "Vypnuto", "sw" to "Zima"
        ),
        "Clear" to mapOf(
            "ckb" to "سڕینەوە", "tr" to "Temizle", "fa" to "پاک کردن", "fr" to "Effacer",
            "es" to "Limpiar", "de" to "Löschen", "it" to "Pulisci", "pt" to "Limpar",
            "ru" to "Очистить", "zh" to "清除", "zh-TW" to "清除", "ja" to "クリア", "ko" to "지우기",
            "hi" to "साफ़ करें", "ur" to "صاف کریں", "bn" to "মুছুন", "id" to "Hapus",
            "ms" to "Kosongkan", "vi" to "Xóa", "th" to "ล้าง", "nl" to "Wissen",
            "pl" to "Wyczyść", "uk" to "Очистити", "el" to "Καθαρισμός", "sv" to "Rensa",
            "ro" to "Șterge", "cs" to "Vymazat", "sw" to "Futa"
        ),
        "Undo" to mapOf(
            "ckb" to "گەڕانەوە", "tr" to "Geri Al", "fa" to "واگرد", "fr" to "Annuler",
            "es" to "Deshacer", "de" to "Rückgängig", "it" to "Annulla", "pt" to "Desfazer",
            "ru" to "Отменить", "zh" to "撤销", "zh-TW" to "復原", "ja" to "戻す", "ko" to "실행 취소",
            "hi" to "पूर्ववत करें", "ur" to "واپس", "bn" to "পূর্বাবস্থায়", "id" to "Urungkan",
            "ms" to "Buat Asal", "vi" to "Hoàn tác", "th" to "เลิกทำ", "nl" to "Ongedaan maken",
            "pl" to "Cofnij", "uk" to "Скасувати", "el" to "Αναίρεση", "sv" to "Ångra",
            "ro" to "Anulează", "cs" to "Zpět", "sw" to "Tendua"
        ),
        "Save" to mapOf(
            "ckb" to "پاشەکەوت", "tr" to "Kaydet", "fa" to "ذخیره", "fr" to "Enregistrer",
            "es" to "Guardar", "de" to "Speichern", "it" to "Salva", "pt" to "Salvar",
            "ru" to "Сохранить", "zh" to "保存", "zh-TW" to "儲存", "ja" to "保存", "ko" to "저장",
            "hi" to "सहेजें", "ur" to "محفوظ کریں", "bn" to "সংরক্ষণ", "id" to "Simpan",
            "ms" to "Simpan", "vi" to "Lưu", "th" to "บันทึก", "nl" to "Opslaan",
            "pl" to "Zapisz", "uk" to "Зберегти", "el" to "Αποθήκευση", "sv" to "Spara",
            "ro" to "Salvează", "cs" to "Uložit", "sw" to "Hifadhi"
        ),
        "Track Red Line" to mapOf(
            "ckb" to "شوێنکەوتن بە هێڵی سوور", "tr" to "Kırmızı Çizgiyle İzle", "fa" to "ردیابی خط قرمز",
            "fr" to "Suivre ligne rouge", "es" to "Seguir línea roja", "de" to "Rote Linie folgen",
            "it" to "Segui linea rossa", "pt" to "Seguir linha vermelha", "ru" to "Красная линия цели",
            "zh" to "红线追踪", "zh-TW" to "紅線追蹤", "ja" to "赤線で追跡", "ko" to "빨간 선 추적",
            "hi" to "लाल रेखा से ट्रैक करें", "ur" to "سرخ لکیر سے ٹریک کریں", "bn" to "লাল রেখায় ট্র্যাক",
            "id" to "Lacak Garis Merah", "ms" to "Jejak Garis Merah", "vi" to "Theo dõi đường đỏ",
            "th" to "ติดตามด้วยเส้นสีแดง", "nl" to "Volg rode lijn", "pl" to "Śledź czerwoną linią",
            "uk" to "Червона лінія цілі", "el" to "Κόκκινη γραμμή", "sv" to "Följ röd linje",
            "ro" to "Urmărește linia roșie", "cs" to "Sledovat červenou čarou", "sw" to "Fuatilia Mstari Mwekundu"
        ),
        "Sync Live" to mapOf(
            "ckb" to "هاوکاتکردنی ڕاستەوخۆ", "tr" to "Canlı Eşitle", "fa" to "همگام‌سازی زنده", "fr" to "Synchro direct",
            "es" to "Sincronizar", "de" to "Live-Sync", "it" to "Sincronizza", "pt" to "Sincronizar",
            "ru" to "Синхр. компас", "zh" to "同步实时方向", "zh-TW" to "同步即時方向", "ja" to "現在方位へ同期", "ko" to "실시간 동기화",
            "hi" to "लाइव सिंक", "ur" to "لائیو سنک", "bn" to "লাইভ সিঙ্ক", "id" to "Sinkron Langsung",
            "ms" to "Segerak Langsung", "vi" to "Đồng bộ trực tiếp", "th" to "ซิงค์ทิศปัจจุบัน", "nl" to "Live synchroniseren",
            "pl" to "Synchronizuj", "uk" to "Синхронізувати", "el" to "Συγχρονισμός", "sv" to "Synka live",
            "ro" to "Sincronizare live", "cs" to "Živá synchronizace", "sw" to "Sawazisha Moja kwa Moja"
        ),
        "City / Drive" to mapOf(
            "ckb" to "شار و لێخوڕین", "tr" to "Şehir / Sürüş", "fa" to "شهر و رانندگی", "fr" to "Ville / Conduite",
            "es" to "Ciudad / Conducir", "de" to "Stadt / Fahrt", "it" to "Città / Guida", "pt" to "Cidade / Direção",
            "ru" to "Город / Авто", "zh" to "城市 / 驾车", "zh-TW" to "城市 / 駕車", "ja" to "都市・ドライブ", "ko" to "도시 / 운전",
            "hi" to "शहर / ड्राइव", "ur" to "شہر / ڈرائیو", "bn" to "শহর / ড্রাইভ", "id" to "Kota / Berkendara",
            "ms" to "Bandar / Memandu", "vi" to "Thành phố / Lái xe", "th" to "เมือง / ขับรถ", "nl" to "Stad / Rijden",
            "pl" to "Miasto / Jazda", "uk" to "Місто / Авто", "el" to "Πόλη / Οδήγηση", "sv" to "Stad / Körning",
            "ro" to "Oraș / Condus", "cs" to "Město / Jízda", "sw" to "Mji / Kuendesha"
        ),
        "Hiking / Trail" to mapOf(
            "ckb" to "شاخەوانی و گەشت", "tr" to "Doğa Yürüyüşü", "fa" to "کوهنوردی و طبیعت", "fr" to "Randonnée",
            "es" to "Senderismo", "de" to "Wandern / Trail", "it" to "Escursionismo", "pt" to "Trilha / Caminhada",
            "ru" to "Поход / Горы", "zh" to "徒步 / 登山", "zh-TW" to "健行 / 登山", "ja" to "ハイキング・登山", "ko" to "등산 / 트레일",
            "hi" to "हाइकिंग / ट्रेल", "ur" to "ہائیکنگ / پہاڑ", "bn" to "হাইকিং / ট্রেইল", "id" to "Mendaki / Jalur",
            "ms" to "Mendaki / Denai", "vi" to "Leo núi / Đi bộ", "th" to "เดินป่า / ปีนเขา", "nl" to "Wandelen / Trail",
            "pl" to "Wędrówka / Góry", "uk" to "Похід / Гори", "el" to "Πεζοπορία", "sv" to "Vandring / Led",
            "ro" to "Drumeție / Traseu", "cs" to "Turistika", "sw" to "Kupanda Milima"
        ),
        "Astronomy" to mapOf(
            "ckb" to "ئەستێرەناسی", "tr" to "Astronomi", "fa" to "نجوم و ستاره‌شناسی", "fr" to "Astronomie",
            "es" to "Astronomía", "de" to "Astronomie", "it" to "Astronomia", "pt" to "Astronomia",
            "ru" to "Астрономия", "zh" to "天文观星", "zh-TW" to "天文觀星", "ja" to "天体観測", "ko" to "천문학",
            "hi" to "खगोल विज्ञान", "ur" to "فلکیات", "bn" to "জ্যোতির্বিদ্যা", "id" to "Astronomi",
            "ms" to "Astronomi", "vi" to "Thiên văn học", "th" to "ดาราศาสตร์", "nl" to "Astronomie",
            "pl" to "Astronomia", "uk" to "Астрономія", "el" to "Αστρονομία", "sv" to "Astronomi",
            "ro" to "Astronomie", "cs" to "Astronomie", "sw" to "Elimu ya Nyota"
        ),
        "Surveyor Pro" to mapOf(
            "ckb" to "ڕووپێوی پیشەیی", "tr" to "Haritacı Pro", "fa" to "نقشه‌برداری حرفه‌ای", "fr" to "Géomètre Pro",
            "es" to "Topógrafo Pro", "de" to "Vermesser Pro", "it" to "Geometra Pro", "pt" to "Topógrafo Pro",
            "ru" to "Геодезист Pro", "zh" to "专业测绘", "zh-TW" to "專業測繪", "ja" to "測量プロ", "ko" to "측량 프로",
            "hi" to "सर्वेक्षक प्रो", "ur" to "سروئیر پرو", "bn" to "সার্ভেয়ার প্রো", "id" to "Surveyor Pro",
            "ms" to "Juruukur Pro", "vi" to "Trắc địa Pro", "th" to "นักสำรวจ Pro", "nl" to "Landmeter Pro",
            "pl" to "Geodeta Pro", "uk" to "Геодезист Pro", "el" to "Τοπογράφος Pro", "sv" to "Lantmätare Pro",
            "ro" to "Topograf Pro", "cs" to "Geodet Pro", "sw" to "Mpimaji Ardhi Pro"
        ),
        "Distance" to mapOf(
            "ckb" to "مەودا", "tr" to "Mesafe", "fa" to "فاصله", "fr" to "Distance",
            "es" to "Distancia", "de" to "Entfernung", "it" to "Distanza", "pt" to "Distância",
            "ru" to "Расстояние", "zh" to "距离", "zh-TW" to "距離", "ja" to "距離", "ko" to "거리",
            "hi" to "दूरी", "ur" to "فاصلہ", "bn" to "দূরত্ব", "id" to "Jarak",
            "ms" to "Jarak", "vi" to "Khoảng cách", "th" to "ระยะทาง", "nl" to "Afstand",
            "pl" to "Odległość", "uk" to "Відстань", "el" to "Απόσταση", "sv" to "Avstånd",
            "ro" to "Distanță", "cs" to "Vzdálenost", "sw" to "Umbali"
        ),
        "Height" to mapOf(
            "ckb" to "بەرزی", "tr" to "Yükseklik", "fa" to "ارتفاع", "fr" to "Hauteur",
            "es" to "Altura", "de" to "Höhe", "it" to "Altezza", "pt" to "Altura",
            "ru" to "Высота", "zh" to "高度", "zh-TW" to "高度", "ja" to "高さ", "ko" to "높이",
            "hi" to "ऊंचाई", "ur" to "اونچائی", "bn" to "উচ্চতা", "id" to "Tinggi",
            "ms" to "Tinggi", "vi" to "Chiều cao", "th" to "ความสูง", "nl" to "Hoogte",
            "pl" to "Wysokość", "uk" to "Висота", "el" to "Ύψος", "sv" to "Höjd",
            "ro" to "Înălțime", "cs" to "Výška", "sw" to "Urefu"
        ),
        "Select Language" to mapOf(
            "ckb" to "زمان هەڵبژێرە", "tr" to "Dil Seçin", "fa" to "انتخاب زبان", "fr" to "Choisir la langue",
            "es" to "Seleccionar idioma", "de" to "Sprache wählen", "it" to "Seleziona lingua", "pt" to "Selecionar idioma",
            "ru" to "Выберите язык", "zh" to "选择语言", "zh-TW" to "選擇語言", "ja" to "言語を選択", "ko" to "언어 선택",
            "hi" to "भाषा चुनें", "ur" to "زبان منتخب کریں", "bn" to "ভাষা নির্বাচন করুন", "id" to "Pilih Bahasa",
            "ms" to "Pilih Bahasa", "vi" to "Chọn ngôn ngữ", "th" to "เลือกภาษา", "nl" to "Taal selecteren",
            "pl" to "Wybierz język", "uk" to "Виберіть мову", "el" to "Επιλογή γλώσσας", "sv" to "Välj språk",
            "ro" to "Selectează limba", "cs" to "Vybrat jazyk", "sw" to "Chagua Lugha"
        ),
        "Search 30 languages..." to mapOf(
            "ckb" to "گەڕان لە 30 زمان...", "tr" to "30 dilde ara...", "fa" to "جستجو در 30 زبان...",
            "fr" to "Rechercher parmi 30 langues...", "es" to "Buscar entre 30 idiomas...", "de" to "30 Sprachen durchsuchen...",
            "it" to "Cerca tra 30 lingue...", "pt" to "Buscar entre 30 idiomas...", "ru" to "Поиск среди 30 языков...",
            "zh" to "搜索 30 种语言...", "zh-TW" to "搜尋 30 種語言...", "ja" to "30言語を検索...", "ko" to "30개 언어 검색...",
            "hi" to "30 भाषाओं में खोजें...", "ur" to "30 زبانوں میں تلاش کریں...", "bn" to "৩০টি ভাষায় খুঁজুন...",
            "id" to "Cari 30 bahasa...", "ms" to "Cari 30 bahasa...", "vi" to "Tìm trong 30 ngôn ngữ...",
            "th" to "ค้นหา 30 ภาษา...", "nl" to "Zoek in 30 talen...", "pl" to "Szukaj wśród 30 języków...",
            "uk" to "Пошук серед 30 мов...", "el" to "Αναζήτηση σε 30 γλώσσες...", "sv" to "Sök bland 30 språk...",
            "ro" to "Caută în 30 de limbi...", "cs" to "Hledat ve 30 jazycích...", "sw" to "Tafuta lugha 30..."
        ),
        "Project" to mapOf(
            "ckb" to "ئاڕاستە", "tr" to "Yansıt", "fa" to "نقطه‌یابی", "fr" to "Projeter",
            "es" to "Proyectar", "de" to "Projizieren", "it" to "Proietta", "pt" to "Projetar",
            "ru" to "Проекция", "zh" to "投影定位", "zh-TW" to "投影定位", "ja" to "投影", "ko" to "투영",
            "hi" to "प्रोजेक्ट", "ur" to "تخمینہ", "bn" to "প্রজেক্ট", "id" to "Proyeksi",
            "ms" to "Unjuran", "vi" to "Chiếu điểm", "th" to "คำนวณจุด", "nl" to "Projectie",
            "pl" to "Rzutuj", "uk" to "Проєкція", "el" to "Προβολή", "sv" to "Projicera",
            "ro" to "Proiecție", "cs" to "Projekce", "sw" to "Kadiria"
        ),
        "Loupe" to mapOf(
            "ckb" to "هاوێنە", "tr" to "Büyüteç", "fa" to "ذره‌بین", "fr" to "Loupe",
            "es" to "Lupa", "de" to "Lupe", "it" to "Lente", "pt" to "Lupa",
            "ru" to "Лупа", "zh" to "瞄准镜", "zh-TW" to "瞄準鏡", "ja" to "ルーペ", "ko" to "확대경",
            "hi" to "लेंस", "ur" to "عدسہ", "bn" to "লুপ", "id" to "Kaca Pembesar",
            "ms" to "Kanta", "vi" to "Kính lúp", "th" to "เลนส์ซูม", "nl" to "Loep",
            "pl" to "Lupa", "uk" to "Лупа", "el" to "Φακός", "sv" to "Lupp",
            "ro" to "Lupă", "cs" to "Lupa", "sw" to "Kioo"
        ),
        "Alert" to mapOf(
            "ckb" to "ئاگادارکردنەوە", "tr" to "Uyarı", "fa" to "هشدار", "fr" to "Alerte",
            "es" to "Alerta", "de" to "Alarm", "it" to "Avviso", "pt" to "Alerta",
            "ru" to "Сигнал", "zh" to "接近提醒", "zh-TW" to "接近提醒", "ja" to "近接通知", "ko" to "근접 알림",
            "hi" to "अलर्ट", "ur" to "الرٹ", "bn" to "সতর্কতা", "id" to "Peringatan",
            "ms" to "Amaran", "vi" to "Cảnh báo", "th" to "แจ้งเตือน", "nl" to "Melding",
            "pl" to "Alert", "uk" to "Сповіщення", "el" to "Ειδοποίηση", "sv" to "Varning",
            "ro" to "Alertă", "cs" to "Upozornění", "sw" to "Tahadhari"
        ),
        "Clean" to mapOf(
            "ckb" to "پاک", "tr" to "Temiz", "fa" to "تمیز", "fr" to "Épuré",
            "es" to "Limpio", "de" to "Klar", "it" to "Pulito", "pt" to "Limpo",
            "ru" to "Чисто", "zh" to "纯净", "zh-TW" to "純淨", "ja" to "クリア", "ko" to "깔끔",
            "hi" to "साफ़", "ur" to "صاف", "bn" to "পরিষ্কার", "id" to "Bersih",
            "ms" to "Bersih", "vi" to "Gọn", "th" to "โล่ง", "nl" to "Schoon",
            "pl" to "Czysty", "uk" to "Чисто", "el" to "Καθαρό", "sv" to "Ren",
            "ro" to "Curat", "cs" to "Čistý", "sw" to "Safi"
        ),
        "Small" to mapOf(
            "ckb" to "بچووک", "tr" to "Küçük", "fa" to "کوچک", "fr" to "Petit",
            "es" to "Pequeño", "de" to "Klein", "it" to "Piccolo", "pt" to "Pequeno",
            "ru" to "Малый", "zh" to "小", "zh-TW" to "小", "ja" to "小", "ko" to "작게",
            "hi" to "छोटा", "ur" to "چھوٹا", "bn" to "ছোট", "id" to "Kecil",
            "ms" to "Kecil", "vi" to "Nhỏ", "th" to "เล็ก", "nl" to "Klein",
            "pl" to "Mały", "uk" to "Малий", "el" to "Μικρό", "sv" to "Liten",
            "ro" to "Mic", "cs" to "Malý", "sw" to "Ndogo"
        ),
        "Medium" to mapOf(
            "ckb" to "مامناوەند", "tr" to "Orta", "fa" to "متوسط", "fr" to "Moyen",
            "es" to "Mediano", "de" to "Mittel", "it" to "Medio", "pt" to "Médio",
            "ru" to "Средний", "zh" to "中", "zh-TW" to "中", "ja" to "中", "ko" to "보통",
            "hi" to "मध्यम", "ur" to "درمیانہ", "bn" to "মাঝারি", "id" to "Sedang",
            "ms" to "Sederhana", "vi" to "Vừa", "th" to "กลาง", "nl" to "Normaal",
            "pl" to "Średni", "uk" to "Середній", "el" to "Μεσαίο", "sv" to "Mellan",
            "ro" to "Mediu", "cs" to "Střední", "sw" to "Wastani"
        ),
        "Large" to mapOf(
            "ckb" to "گەورە", "tr" to "Büyük", "fa" to "بزرگ", "fr" to "Grand",
            "es" to "Grande", "de" to "Groß", "it" to "Grande", "pt" to "Grande",
            "ru" to "Крупный", "zh" to "大", "zh-TW" to "大", "ja" to "大", "ko" to "크게",
            "hi" to "बड़ा", "ur" to "بڑا", "bn" to "বড়", "id" to "Besar",
            "ms" to "Besar", "vi" to "Lớn", "th" to "ใหญ่", "nl" to "Groot",
            "pl" to "Duży", "uk" to "Великий", "el" to "Μεγάλο", "sv" to "Stor",
            "ro" to "Mare", "cs" to "Velký", "sw" to "Kubwa"
        ),
        "Design" to mapOf(
            "ckb" to "دیزاین", "tr" to "Tasarım", "fa" to "طراحی", "fr" to "Design",
            "es" to "Diseño", "de" to "Design", "it" to "Design", "pt" to "Design",
            "ru" to "Дизайн", "zh" to "设计", "zh-TW" to "設計", "ja" to "デザイン", "ko" to "디자인",
            "hi" to "डिज़ाइन", "ur" to "ڈیزائن", "bn" to "ডিজাইন", "id" to "Desain",
            "ms" to "Reka Bentuk", "vi" to "Thiết kế", "th" to "การออกแบบ", "nl" to "Ontwerp",
            "pl" to "Wygląd", "uk" to "Дизайн", "el" to "Σχεδίαση", "sv" to "Design",
            "ro" to "Design", "cs" to "Design", "sw" to "Muundo"
        ),
        "QUICK DOCK DESIGN STYLE" to mapOf(
            "ckb" to "دیزاینی شریتی خێرا", "tr" to "HIZLI ÇUBUK TASARIMI", "fa" to "طراحی نوار ابزار سریع",
            "fr" to "STYLE DE LA BARRE RAPIDE", "es" to "ESTILO DE BARRA RÁPIDA", "de" to "SCHNELLLEISTEN-STIL",
            "it" to "STILE BARRA RAPIDA", "pt" to "ESTILO DA BARRA RÁPIDA", "ru" to "СТИЛЬ ПАНЕЛИ ИНСТРУМЕНТОВ",
            "zh" to "快捷工具栏样式", "zh-TW" to "快捷工具列樣式", "ja" to "クイックドックのスタイル", "ko" to "빠른 도구 모음 스타일",
            "hi" to "क्विक डॉक डिज़ाइन शैली", "ur" to "کوئک ڈاک ڈیزائن اسٹائل", "bn" to "কুইক ডক ডিজাইন স্টাইল",
            "id" to "GAYA DESAIN DOCK CEPAT", "ms" to "GAYA REKA BENTUK DOCK PANTAS", "vi" to "KIỂU THANH CÔNG CỤ NHANH",
            "th" to "รูปแบบแถบเครื่องมือด่วน", "nl" to "SNELBALKSTIJL", "pl" to "STYL PASKA NARZĘDZI",
            "uk" to "СТИЛЬ ШВИДКОЇ ПАНЕЛІ", "el" to "ΣΤΥΛ ΓΡΗΓΟΡΗΣ ΓΡΑΜΜΗΣ", "sv" to "STIL FÖR SNABBFÄLT",
            "ro" to "STIL BARĂ RAPIDĂ", "cs" to "STYL RYCHLÉ LIŠTY", "sw" to "MTINDO WA UPAU WA HARAKA"
        ),
        "EXPRESSIVE DESIGN OPTIONS" to mapOf(
            "ckb" to "بژاردەکانی دیزاین", "tr" to "TASARIM SEÇENEKLERİ", "fa" to "گزینه‌های طراحی",
            "fr" to "OPTIONS DE DESIGN EXPRESSIF", "es" to "OPCIONES DE DISEÑO EXPRESIVO", "de" to "EXPRESSIVE DESIGN-OPTIONEN",
            "it" to "OPZIONI DESIGN ESPRESSIVO", "pt" to "OPÇÕES DE DESIGN EXPRESSIVO", "ru" to "ПАРАМЕТРЫ ДИЗАЙНА",
            "zh" to "表现力设计选项", "zh-TW" to "表現力設計選項", "ja" to "エクスプレッシブデザイン設定", "ko" to "익스프레시브 디자인 옵션",
            "hi" to "एक्सप्रेसिव डिज़ाइन विकल्प", "ur" to "ڈیزائن کے اختیارات", "bn" to "ডিজাইন অপশন",
            "id" to "OPSI DESAIN EKSPRESIF", "ms" to "PILIHAN REKA BENTUK EKSPRESIF", "vi" to "TÙY CHỌN THIẾT KẾ",
            "th" to "ตัวเลือกการออกแบบ", "nl" to "ONTWERPOPTIES", "pl" to "OPCJE WYGLĄDU",
            "uk" to "ПАРАМЕТРИ ДИЗАЙНУ", "el" to "ΕΠΙΛΟΓΕΣ ΣΧΕΔΙΑΣΗΣ", "sv" to "DESIGNALTERNATIV",
            "ro" to "OPȚIUNI DE DESIGN", "cs" to "MOŽNOSTI DESIGNU", "sw" to "CHAGUO ZA MUUNDO"
        ),
        "BOTTOM ACTION BAR STYLE" to mapOf(
            "ckb" to "دیزاینی شریتی خوارەوە", "tr" to "ALT ÇUBUK TASARIMI", "fa" to "طراحی نوار پایین",
            "fr" to "STYLE DE LA BARRE INFÉRIEURE", "es" to "ESTILO DE BARRA INFERIOR", "de" to "UNTERE LEISTE STIL",
            "it" to "STILE BARRA INFERIORE", "pt" to "ESTILO DA BARRA INFERIOR", "ru" to "СТИЛЬ НИЖНЕЙ ПАНЕЛИ",
            "zh" to "底部操作栏样式", "zh-TW" to "底部操作列樣式", "ja" to "下部バーのスタイル", "ko" to "하단 작업 표시줄 스타일",
            "hi" to "बॉटम बार शैली", "ur" to "نچلی بار کا اسٹائل", "bn" to "বটম বার স্টাইল",
            "id" to "GAYA BILAH BAWAH", "ms" to "GAYA BAR BAWAH", "vi" to "KIỂU THANH DƯỚI",
            "th" to "รูปแบบแถบด้านล่าง", "nl" to "ONDERBALKSTIJL", "pl" to "STYL DOLNEGO PASKA",
            "uk" to "СТИЛЬ НИЖНЬОЇ ПАНЕЛІ", "el" to "ΣΤΥΛ ΚΑΤΩ ΓΡΑΜΜΗΣ", "sv" to "STIL FÖR NEDRE FÄLT",
            "ro" to "STIL BARĂ INFERIOARĂ", "cs" to "STYL SPODNÍ LIŠTY", "sw" to "MTINDO WA UPAU WA CHINI"
        ),
        "SMART SENSORS & STEERING" to mapOf(
            "ckb" to "هەستەوەرە زیرەکەکان و ئاڕاستەکردن", "tr" to "AKILLI SENSÖRLER VE YÖNLENDİRME", "fa" to "حسگرهای هوشمند و هدایت",
            "fr" to "CAPTEURS INTELLIGENTS ET GUIDAGE", "es" to "SENSORES INTELIGENTES Y GUÍA", "de" to "SMARTE SENSOREN & FÜHRUNG",
            "it" to "SENSORI SMART E GUIDA", "pt" to "SENSORES INTELIGENTES E GUIA", "ru" to "УМНЫЕ ДАТЧИКИ И НАВЕДЕНИЕ",
            "zh" to "智能传感器与触觉引导", "zh-TW" to "智慧感測器與觸覺引導", "ja" to "スマートセンサーと誘導", "ko" to "스마트 센서 및 진동 안내",
            "hi" to "स्मार्ट सेंसर और मार्गदर्शन", "ur" to "سمارٹ سینسرز اور رہنمائی", "bn" to "স্মার্ট সেন্সর ও গাইড",
            "id" to "SENSOR PINTAR & PANDUAN", "ms" to "PENDERIA PINTAR & PANDUAN", "vi" to "CẢM BIẾN THÔNG MINH & DẪN HƯỚNG",
            "th" to "เซนเซอร์อัจฉริยะและการนำทาง", "nl" to "SLIMME SENSOREN & STURING", "pl" to "INTELIGENTNE CZUJNIKI",
            "uk" to "РОЗУМНІ ДАТЧИКИ ТА НАВЕДЕННЯ", "el" to "ΕΞΥΠΝΟΙ ΑΙΣΘΗΤΗΡΕΣ", "sv" to "SMARTA SENSORER",
            "ro" to "SENZORI INTELIGENȚI", "cs" to "CHYTRÉ SENZORY A NAVÁDĚNÍ", "sw" to "VIHISIA BORA NA MWELEKEO"
        ),
        "AR DOODLE TOOLBAR STYLE" to mapOf(
            "ckb" to "دیزاینی شریتی وێنەکێشانی AR", "tr" to "AR ÇİZİM ARAÇ ÇUBUĞU", "fa" to "طراحی نوار نقاشی AR",
            "fr" to "STYLE D'OUTILS AR DOODLE", "es" to "ESTILO DE BARRA AR DOODLE", "de" to "AR-DOODLE-LEISTENSTIL",
            "it" to "STILE BARRA AR DOODLE", "pt" to "ESTILO DA BARRA AR DOODLE", "ru" to "СТИЛЬ ПАНЕЛИ AR DOODLE",
            "zh" to "AR 涂鸦工具栏样式", "zh-TW" to "AR 塗鴉工具列樣式", "ja" to "ARドローイングバー設定", "ko" to "AR 두들 도구 모음 스타일",
            "hi" to "AR डूडल टूलबार शैली", "ur" to "AR ڈوڈل ٹول بار اسٹائل", "bn" to "AR ডুডল টুলবার স্টাইল",
            "id" to "GAYA BILAH AR DOODLE", "ms" to "GAYA BAR AR DOODLE", "vi" to "KIỂU THANH VẼ AR DOODLE",
            "th" to "รูปแบบแถบวาด AR Doodle", "nl" to "AR DOODLE-WERKBALKSTIJL", "pl" to "STYL PASKA AR DOODLE",
            "uk" to "СТИЛЬ ПАНЕЛІ AR DOODLE", "el" to "ΣΤΥΛ ΓΡΑΜΜΗΣ AR DOODLE", "sv" to "STIL FÖR AR DOODLE",
            "ro" to "STIL BARĂ AR DOODLE", "cs" to "STYL LIŠTY AR DOODLE", "sw" to "MTINDO WA UPAU WA AR DOODLE"
        ),
        "Doodle" to mapOf(
            "ckb" to "وێنە", "tr" to "Çizim", "fa" to "نقاشی", "fr" to "Dessin",
            "es" to "Dibujar", "de" to "Malen", "it" to "Disegna", "pt" to "Desenho",
            "ru" to "Рисун.", "zh" to "涂鸦", "zh-TW" to "塗鴉", "ja" to "描画", "ko" to "그리기",
            "hi" to "डूडल", "ur" to "ڈرائنگ", "bn" to "আঁকা", "id" to "Gambar",
            "ms" to "Lukis", "vi" to "Vẽ AR", "th" to "วาด", "nl" to "Teken",
            "pl" to "Rysuj", "uk" to "Малюв.", "el" to "Σχέδιο", "sv" to "Rita",
            "ro" to "Desen", "cs" to "Kreslit", "sw" to "Chora"
        )
    )

    fun translate(lang: AppLanguage, englishText: String): String {
        if (lang == AppLanguage.ENGLISH) return englishText

        // Direct exact match
        translations[englishText]?.get(lang.isoCode)?.let { return it }

        // Dynamic versioned Settings header: "Compass Settings • vX.Y.Z"
        if (englishText.startsWith("Compass Settings • ")) {
            val suffix = englishText.removePrefix("Compass Settings • ")
            val localizedTitle = translations["Compass Settings"]?.get(lang.isoCode) ?: "Compass Settings"
            return "$localizedTitle • $suffix"
        }

        return englishText
    }
}

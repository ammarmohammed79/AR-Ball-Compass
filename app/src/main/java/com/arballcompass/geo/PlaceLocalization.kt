package com.arballcompass.geo

import com.arballcompass.model.CityNameLanguage
import java.util.Locale

/**
 * 30-Language Offline Place, City, Peak, Landmark, Airport, Star & Celestial Localization Engine.
 * Provides authentic native exonyms across all 30 supported [CityNameLanguage]s,
 * plus prefix/suffix localization (Mt., Airport, Ruins, etc.) and script-aware fallbacks
 * for Arabic-script languages (Arabic, Kurdish Sorani, Persian, Urdu).
 */
object PlaceLocalization {

    // Canonical English place name -> Map<isoCode, localizedName>
    private val placeExonyms: Map<String, Map<String, String>> = mapOf(
        // Iraq & Middle East
        "Baghdad" to mapOf(
            "ar" to "بغداد", "ckb" to "بەغدا", "tr" to "Bağdat", "fa" to "بغداد", "fr" to "Bagdad",
            "es" to "Bagdad", "de" to "Bagdad", "it" to "Baghdad", "pt" to "Bagdá", "ru" to "Багдад",
            "zh" to "巴格达", "zh-TW" to "巴格達", "ja" to "バグダッド", "ko" to "바그다드", "hi" to "बगदाद",
            "ur" to "بغداد", "bn" to "বাগদাদ", "id" to "Bagdad", "ms" to "Baghdad", "vi" to "Baghdad",
            "th" to "แบกแดด", "nl" to "Bagdad", "pl" to "Bagdad", "uk" to "Багдад", "el" to "Βαγδάτη",
            "sv" to "Bagdad", "ro" to "Bagdad", "cs" to "Bagdád", "sw" to "Baghdad"
        ),
        "Basra" to mapOf(
            "ar" to "البصرة", "ckb" to "بەسرە", "tr" to "Basra", "fa" to "بصره", "fr" to "Bassorah",
            "es" to "Basora", "de" to "Basra", "it" to "Bassora", "pt" to "Baçorá", "ru" to "Басра",
            "zh" to "巴士拉", "zh-TW" to "巴士拉", "ja" to "バスラ", "ko" to "바스라", "hi" to "बसरा",
            "ur" to "بصرہ", "bn" to "বসরা", "id" to "Basra", "ms" to "Basrah", "vi" to "Basra",
            "th" to "บัสรา", "nl" to "Basra", "pl" to "Basra", "uk" to "Басра", "el" to "Βασόρα",
            "sv" to "Basra", "ro" to "Basra", "cs" to "Basra", "sw" to "Basra"
        ),
        "Mosul" to mapOf(
            "ar" to "الموصل", "ckb" to "مووسڵ", "tr" to "Musul", "fa" to "موصل", "fr" to "Mossoul",
            "es" to "Mosul", "de" to "Mossul", "it" to "Mosul", "pt" to "Mossul", "ru" to "Мосул",
            "zh" to "摩苏尔", "zh-TW" to "摩蘇爾", "ja" to "モスル", "ko" to "모술", "hi" to "मोसुल",
            "ur" to "موصل", "bn" to "মসুল", "id" to "Mosul", "ms" to "Mosul", "vi" to "Mosul",
            "th" to "โมซูล", "nl" to "Mosoel", "pl" to "Mosul", "uk" to "Мосул", "el" to "Μοσούλη",
            "sv" to "Mosul", "ro" to "Mosul", "cs" to "Mosul", "sw" to "Mosul"
        ),
        "Erbil" to mapOf(
            "ar" to "أربيل", "ckb" to "ھەولێر", "tr" to "Erbil", "fa" to "اربیل", "fr" to "Erbil",
            "es" to "Erbil", "de" to "Erbil", "it" to "Erbil", "pt" to "Erbil", "ru" to "Эрбиль",
            "zh" to "埃尔比勒", "zh-TW" to "艾比爾", "ja" to "アルビール", "ko" to "에르빌", "hi" to "एरबिल",
            "ur" to "اربیل", "bn" to "এরবিল", "id" to "Erbil", "ms" to "Erbil", "vi" to "Erbil",
            "th" to "เออร์บิล", "nl" to "Erbil", "pl" to "Irbil", "uk" to "Ербіль", "el" to "Αρμπίλ",
            "sv" to "Erbil", "ro" to "Erbil", "cs" to "Irbíl", "sw" to "Erbil"
        ),
        "Sulaymaniyah" to mapOf(
            "ar" to "السليمانية", "ckb" to "سلێمانی", "tr" to "Süleymaniye", "fa" to "سلیمانیه", "fr" to "Souleimaniye",
            "es" to "Solimania", "de" to "Sulaimaniyya", "it" to "Sulaymaniyya", "pt" to "Suleimânia", "ru" to "Сулеймания",
            "zh" to "苏莱曼尼亚", "zh-TW" to "蘇萊曼尼亞", "ja" to "スレイマニヤ", "ko" to "술라이마니야", "hi" to "सुलेमानिया",
            "ur" to "سلیمانیہ", "bn" to "সুলায়মানিয়া", "th" to "สุไลมานิยะห์", "uk" to "Сулейманія", "el" to "Σουλεϊμανίγια"
        ),
        "Kirkuk" to mapOf(
            "ar" to "كركوك", "ckb" to "کەرکووک", "tr" to "Kerkük", "fa" to "کرکوک", "fr" to "Kirkouk",
            "ru" to "Киркук", "zh" to "基尔库克", "zh-TW" to "基爾庫克", "ja" to "キルクーク", "ko" to "키르쿠크",
            "hi" to "किरकुक", "ur" to "کرکوک", "bn" to "কিরকুক", "th" to "เคอร์คุก", "uk" to "Кіркук", "el" to "Κιρκούκ"
        ),
        "Najaf" to mapOf(
            "ar" to "النجف", "ckb" to "نەجەف", "tr" to "Necef", "fa" to "نجف", "fr" to "Nadjaf",
            "es" to "Náyaf", "de" to "Nadschaf", "ru" to "Эн-Наджаф", "zh" to "纳杰夫", "zh-TW" to "納傑夫",
            "ja" to "ナジャフ", "ko" to "나자프", "hi" to "नजफ़", "ur" to "نجف", "bn" to "নাজাফ", "uk" to "Ен-Наджаф"
        ),
        "Karbala" to mapOf(
            "ar" to "كربلاء", "ckb" to "کەربەلا", "tr" to "Kerbela", "fa" to "کربلا", "fr" to "Kerbala",
            "es" to "Kerbala", "de" to "Kerbela", "ru" to "Кербела", "zh" to "卡尔巴拉", "zh-TW" to "卡爾巴拉",
            "ja" to "カルバラー", "ko" to "카르발라", "hi" to "करबला", "ur" to "کربلا", "bn" to "কারবালা", "uk" to "Кербела"
        ),
        "Duhok" to mapOf(
            "ar" to "دهوك", "ckb" to "دھۆک", "tr" to "Duhok", "fa" to "دهوک", "ru" to "Дахук",
            "zh" to "杜胡克", "zh-TW" to "杜胡克", "ja" to "ドホーク", "ko" to "다후크", "ur" to "دہوک", "uk" to "Дахук"
        ),
        "Makkah" to mapOf(
            "ar" to "مكة المكرمة", "ckb" to "مەککە", "tr" to "Mekke", "fa" to "مکه", "fr" to "La Mecque",
            "es" to "La Meca", "de" to "Mekka", "it" to "La Mecca", "pt" to "Meca", "ru" to "Мекка",
            "zh" to "麦加", "zh-TW" to "麥加", "ja" to "メッカ", "ko" to "메카", "hi" to "मक्का",
            "ur" to "مکہ مکرمہ", "bn" to "মক্কা", "id" to "Mekah", "ms" to "Makkah", "vi" to "Mecca",
            "th" to "มักกะฮ์", "nl" to "Mekka", "pl" to "Mekka", "uk" to "Мекка", "el" to "Μέκκα",
            "sv" to "Mecka", "ro" to "Mecca", "cs" to "Mekka", "sw" to "Makka"
        ),
        "Madinah" to mapOf(
            "ar" to "المدينة المنورة", "ckb" to "مەدینە", "tr" to "Medine", "fa" to "مدینه", "fr" to "Médine",
            "es" to "Medina", "de" to "Medina", "it" to "Medina", "pt" to "Medina", "ru" to "Медина",
            "zh" to "麦地那", "zh-TW" to "麥地那", "ja" to "メディナ", "ko" to "메디나", "hi" to "मदीना",
            "ur" to "مدینہ منورہ", "bn" to "মদিনা", "id" to "Madinah", "ms" to "Madinah", "vi" to "Medina",
            "th" to "มะดีนะฮ์", "nl" to "Medina", "pl" to "Medyna", "uk" to "Медина", "el" to "Μεδίνα",
            "sv" to "Medina", "ro" to "Medina", "cs" to "Medína", "sw" to "Madina"
        ),
        "Jerusalem" to mapOf(
            "ar" to "القدس", "ckb" to "قودس", "tr" to "Kudüs", "fa" to "قدس", "fr" to "Jérusalem",
            "es" to "Jerusalén", "de" to "Jerusalem", "it" to "Gerusalemme", "pt" to "Jerusalém", "ru" to "Иерусалим",
            "zh" to "耶路撒冷", "zh-TW" to "耶路撒冷", "ja" to "エルサレム", "ko" to "예루살렘", "hi" to "यरूशलम",
            "ur" to "القدس", "bn" to "জেরুজালেম", "id" to "Yerusalem", "ms" to "Baitulmaqdis", "vi" to "Jerusalem",
            "th" to "เยรูซาเลม", "nl" to "Jeruzalem", "pl" to "Jerozolima", "uk" to "Єрусалим", "el" to "Ιερουσαλήμ",
            "sv" to "Jerusalem", "ro" to "Ierusalim", "cs" to "Jeruzalém", "sw" to "Yerusalemu"
        ),
        "Riyadh" to mapOf(
            "ar" to "الرياض", "ckb" to "ڕیاز", "tr" to "Riyad", "fa" to "ریاض", "fr" to "Riyad",
            "es" to "Riad", "de" to "Riad", "it" to "Riad", "pt" to "Riade", "ru" to "Эр-Рияд",
            "zh" to "利雅得", "zh-TW" to "利雅德", "ja" to "リヤド", "ko" to "리야드", "hi" to "रियाद",
            "ur" to "ریاض", "bn" to "রিয়াদ", "id" to "Riyadh", "ms" to "Riyadh", "vi" to "Riyadh",
            "th" to "ริยาด", "nl" to "Riyad", "pl" to "Rijad", "uk" to "Ер-Ріяд", "el" to "Ριάντ",
            "sv" to "Riyadh", "ro" to "Riad", "cs" to "Rijád", "sw" to "Riyadh"
        ),
        "Dubai" to mapOf(
            "ar" to "دبي", "ckb" to "دوبەی", "tr" to "Dubai", "fa" to "دبی", "fr" to "Dubaï",
            "es" to "Dubái", "de" to "Dubai", "it" to "Dubai", "pt" to "Dubai", "ru" to "Дубай",
            "zh" to "迪拜", "zh-TW" to "杜拜", "ja" to "ドバイ", "ko" to "두바이", "hi" to "दुबई",
            "ur" to "دبئی", "bn" to "দুবাই", "id" to "Dubai", "ms" to "Dubai", "vi" to "Dubai",
            "th" to "ดูไบ", "nl" to "Dubai", "pl" to "Dubaj", "uk" to "Дубай", "el" to "Ντουμπάι",
            "sv" to "Dubai", "ro" to "Dubai", "cs" to "Dubaj", "sw" to "Dubai"
        ),
        "Abu Dhabi" to mapOf(
            "ar" to "أبو ظبي", "ckb" to "ئەبووزەبی", "tr" to "Abu Dabi", "fa" to "ابوظبی", "fr" to "Abou Dabi",
            "es" to "Abu Dabi", "de" to "Abu Dhabi", "it" to "Abu Dhabi", "pt" to "Abu Dhabi", "ru" to "Абу-Даби",
            "zh" to "阿布扎比", "zh-TW" to "阿布達比", "ja" to "アブダビ", "ko" to "아부다비", "hi" to "अबू धाबी",
            "ur" to "ابوظہبی", "bn" to "আবুধাবি", "th" to "อาบูดาบี", "pl" to "Abu Zabi", "uk" to "Абу-Дабі", "el" to "Άμπου Ντάμπι"
        ),
        "Doha" to mapOf(
            "ar" to "الدوحة", "ckb" to "دەوحە", "tr" to "Doha", "fa" to "دوحه", "fr" to "Doha",
            "ru" to "Доха", "zh" to "多哈", "zh-TW" to "杜哈", "ja" to "ドーハ", "ko" to "도하",
            "hi" to "दोहा", "ur" to "دوحہ", "bn" to "দোহা", "th" to "โดฮา", "pl" to "Dauha", "uk" to "Доха", "el" to "Ντόχα"
        ),
        "Kuwait City" to mapOf(
            "ar" to "الكويت", "ckb" to "کوێت", "tr" to "Kuveyt", "fa" to "کویت", "fr" to "Koweït",
            "es" to "Kuwait", "de" to "Kuwait-Stadt", "pt" to "Kuwait", "ru" to "Эль-Кувейт",
            "zh" to "科威特城", "zh-TW" to "科威特市", "ja" to "クウェート市", "ko" to "쿠웨이트시티", "hi" to "कुवैत सिटी",
            "ur" to "کویت شہر", "bn" to "কুয়েত সিটি", "th" to "คูเวตซิตี", "pl" to "Kuwejt", "uk" to "Ель-Кувейт", "el" to "Κουβέιτ"
        ),
        "Amman" to mapOf(
            "ar" to "عمّان", "ckb" to "عەممان", "tr" to "Amman", "fa" to "امان", "fr" to "Amman",
            "es" to "Amán", "ru" to "Амман", "zh" to "安曼", "zh-TW" to "安曼", "ja" to "アンマン",
            "ko" to "암만", "hi" to "अम्मान", "ur" to "عمان", "bn" to "আম্মান", "th" to "อัมมาน", "uk" to "Амман", "el" to "Αμμάν"
        ),
        "Damascus" to mapOf(
            "ar" to "دمشق", "ckb" to "دیمەشق", "tr" to "Şam", "fa" to "دمشق", "fr" to "Damas",
            "es" to "Damasco", "de" to "Damaskus", "it" to "Damasco", "pt" to "Damasco", "ru" to "Дамаск",
            "zh" to "大马士革", "zh-TW" to "大馬士革", "ja" to "ダマスカス", "ko" to "다마스쿠스", "hi" to "दमिश्क",
            "ur" to "دمشق", "bn" to "দামেস্ক", "id" to "Damaskus", "ms" to "Damsyik", "vi" to "Damascus",
            "th" to "ดามัสกัส", "nl" to "Damascus", "pl" to "Damaszek", "uk" to "Дамаск", "el" to "Δαμασκός",
            "sv" to "Damaskus", "ro" to "Damasc", "cs" to "Damašek", "sw" to "Damasko"
        ),
        "Beirut" to mapOf(
            "ar" to "بيروت", "ckb" to "بەیرووت", "tr" to "Beyrut", "fa" to "بیروت", "fr" to "Beyrouth",
            "es" to "Beirut", "de" to "Beirut", "it" to "Beirut", "pt" to "Beirute", "ru" to "Бейрут",
            "zh" to "贝鲁特", "zh-TW" to "貝魯特", "ja" to "ベイルート", "ko" to "베이루트", "hi" to "बेरूत",
            "ur" to "بیروت", "bn" to "বৈরুত", "th" to "เบรุต", "pl" to "Bejrut", "uk" to "Бейрут", "el" to "Βηρυτός", "cs" to "Bejrút"
        ),
        "Tehran" to mapOf(
            "ar" to "طهران", "ckb" to "تاران", "tr" to "Tahran", "fa" to "تهران", "fr" to "Téhéran",
            "es" to "Teherán", "de" to "Teheran", "it" to "Teheran", "pt" to "Teerã", "ru" to "Тегеран",
            "zh" to "德黑兰", "zh-TW" to "德黑蘭", "ja" to "テヘラン", "ko" to "테헤란", "hi" to "तेहरान",
            "ur" to "تہران", "bn" to "তেহরান", "id" to "Teheran", "ms" to "Tehran", "vi" to "Tehran",
            "th" to "เตหะราน", "nl" to "Teheran", "pl" to "Teheran", "uk" to "Тегеран", "el" to "Τεχεράνη",
            "sv" to "Teheran", "ro" to "Teheran", "cs" to "Teherán", "sw" to "Tehran"
        ),
        "Istanbul" to mapOf(
            "ar" to "إسطنبول", "ckb" to "ئەستەمبوڵ", "tr" to "İstanbul", "fa" to "استانبول", "fr" to "Istanbul",
            "es" to "Estambul", "de" to "Istanbul", "it" to "Istanbul", "pt" to "Istambul", "ru" to "Стамбул",
            "zh" to "伊斯坦布尔", "zh-TW" to "伊斯坦堡", "ja" to "イスタンブール", "ko" to "이스탄불", "hi" to "इस्तांबुल",
            "ur" to "استنبول", "bn" to "ইস্তানবুল", "id" to "Istanbul", "ms" to "Istanbul", "vi" to "Istanbul",
            "th" to "อิสตันบูล", "nl" to "Istanboel", "pl" to "Stambuł", "uk" to "Стамбул", "el" to "Κωνσταντινούπολη",
            "sv" to "Istanbul", "ro" to "Istanbul", "cs" to "Istanbul", "sw" to "Istanbul"
        ),
        "Ankara" to mapOf(
            "ar" to "أنقرة", "ckb" to "ئەنقەرە", "tr" to "Ankara", "fa" to "آنکارا", "fr" to "Ankara",
            "ru" to "Анкара", "zh" to "安卡拉", "zh-TW" to "安卡拉", "ja" to "アンカラ", "ko" to "앙카라",
            "hi" to "अंकारा", "ur" to "انقرہ", "bn" to "আঙ্কারা", "th" to "อังการา", "uk" to "Анкара", "el" to "Άγκυρα"
        ),
        "Cairo" to mapOf(
            "ar" to "القاهرة", "ckb" to "قاھیرە", "tr" to "Kahire", "fa" to "قاهره", "fr" to "Le Caire",
            "es" to "El Cairo", "de" to "Kairo", "it" to "Il Cairo", "pt" to "Cairo", "ru" to "Каир",
            "zh" to "开罗", "zh-TW" to "開羅", "ja" to "カイロ", "ko" to "카이로", "hi" to "काहिरा",
            "ur" to "قاہرہ", "bn" to "কায়রো", "id" to "Kairo", "ms" to "Kaherah", "vi" to "Cairo",
            "th" to "ไคโร", "nl" to "Caïro", "pl" to "Kair", "uk" to "Каїр", "el" to "Κάιρο",
            "sv" to "Kairo", "ro" to "Cairo", "cs" to "Káhira", "sw" to "Kairo"
        ),
        // Europe
        "London" to mapOf(
            "ar" to "لندن", "ckb" to "لەندەن", "tr" to "Londra", "fa" to "لندن", "fr" to "Londres",
            "es" to "Londres", "de" to "London", "it" to "Londra", "pt" to "Londres", "ru" to "Лондон",
            "zh" to "伦敦", "zh-TW" to "倫敦", "ja" to "ロンドン", "ko" to "런던", "hi" to "लंदन",
            "ur" to "لندن", "bn" to "লন্ডন", "id" to "London", "ms" to "London", "vi" to "Luân Đôn",
            "th" to "ลอนดอน", "nl" to "Londen", "pl" to "Londyn", "uk" to "Лондон", "el" to "Λονδίνο",
            "sv" to "London", "ro" to "Londra", "cs" to "Londýn", "sw" to "London"
        ),
        "Paris" to mapOf(
            "ar" to "باريس", "ckb" to "پاریس", "tr" to "Paris", "fa" to "پاریس", "fr" to "Paris",
            "es" to "París", "de" to "Paris", "it" to "Parigi", "pt" to "Paris", "ru" to "Париж",
            "zh" to "巴黎", "zh-TW" to "巴黎", "ja" to "パリ", "ko" to "파리", "hi" to "पेरिस",
            "ur" to "پیرس", "bn" to "প্যারিস", "id" to "Paris", "ms" to "Paris", "vi" to "Paris",
            "th" to "ปารีส", "nl" to "Parijs", "pl" to "Paryż", "uk" to "Париж", "el" to "Παρίσι",
            "sv" to "Paris", "ro" to "Paris", "cs" to "Paříž", "sw" to "Paris"
        ),
        "Berlin" to mapOf(
            "ar" to "برلين", "ckb" to "بەرلین", "tr" to "Berlin", "fa" to "برلین", "fr" to "Berlin",
            "es" to "Berlín", "de" to "Berlin", "it" to "Berlino", "pt" to "Berlim", "ru" to "Берлин",
            "zh" to "柏林", "zh-TW" to "柏林", "ja" to "ベルリン", "ko" to "베를린", "hi" to "बर्लिन",
            "ur" to "برلن", "bn" to "বার্লিন", "th" to "เบอร์ลิน", "pl" to "Berlin", "uk" to "Берлін",
            "el" to "Βερολίνο", "cs" to "Berlín"
        ),
        "Rome" to mapOf(
            "ar" to "روما", "ckb" to "ڕۆما", "tr" to "Roma", "fa" to "رم", "fr" to "Rome",
            "es" to "Roma", "de" to "Rom", "it" to "Roma", "pt" to "Roma", "ru" to "Рим",
            "zh" to "罗马", "zh-TW" to "羅馬", "ja" to "ローマ", "ko" to "로마", "hi" to "रोम",
            "ur" to "روم", "bn" to "রোম", "id" to "Roma", "ms" to "Rom", "vi" to "Roma",
            "th" to "โรม", "nl" to "Rome", "pl" to "Rzym", "uk" to "Рим", "el" to "Ρώμη",
            "sv" to "Rom", "ro" to "Roma", "cs" to "Řím", "sw" to "Roma"
        ),
        "Madrid" to mapOf(
            "ar" to "مدريد", "ckb" to "مەدرید", "tr" to "Madrid", "fa" to "مادرید", "fr" to "Madrid",
            "ru" to "Мадрид", "zh" to "马德里", "zh-TW" to "馬德里", "ja" to "マドリード", "ko" to "마드리드",
            "hi" to "मैड्रिड", "ur" to "میڈرڈ", "bn" to "মাদ্রিদ", "th" to "มาดริด", "pl" to "Madryt",
            "uk" to "Мадрид", "el" to "Μαδρίτη"
        ),
        "Vienna" to mapOf(
            "ar" to "فيينا", "ckb" to "ڤیەننا", "tr" to "Viyana", "fa" to "وین", "fr" to "Vienne",
            "es" to "Viena", "de" to "Wien", "it" to "Vienna", "pt" to "Viena", "ru" to "Вена",
            "zh" to "维也纳", "zh-TW" to "維也納", "ja" to "ウィーン", "ko" to "빈", "hi" to "वियना",
            "ur" to "ویانا", "bn" to "ভিয়েনা", "id" to "Wina", "th" to "เวียนนา", "nl" to "Wenen",
            "pl" to "Wiedeń", "uk" to "Відень", "el" to "Βιέννη", "sv" to "Wien", "ro" to "Viena", "cs" to "Vídeň"
        ),
        "Athens" to mapOf(
            "ar" to "أثينا", "ckb" to "ئەتینا", "tr" to "Atina", "fa" to "آتن", "fr" to "Athènes",
            "es" to "Atenas", "de" to "Athen", "it" to "Atene", "pt" to "Atenas", "ru" to "Афины",
            "zh" to "雅典", "zh-TW" to "雅典", "ja" to "アテネ", "ko" to "아테네", "hi" to "एथेंस",
            "ur" to "ایتھنز", "bn" to "অ্যাথেন্স", "id" to "Athena", "th" to "เอเธนส์", "nl" to "Athene",
            "pl" to "Ateny", "uk" to "Афіни", "el" to "Αθήνα", "sv" to "Aten", "ro" to "Atena", "cs" to "Athény"
        ),
        "Moscow" to mapOf(
            "ar" to "موسكو", "ckb" to "مۆسکۆ", "tr" to "Moskova", "fa" to "مسکو", "fr" to "Moscou",
            "es" to "Moscú", "de" to "Moskau", "it" to "Mosca", "pt" to "Moscou", "ru" to "Москва",
            "zh" to "莫斯科", "zh-TW" to "莫斯科", "ja" to "モスクワ", "ko" to "모스크바", "hi" to "मॉस्को",
            "ur" to "ماسکو", "bn" to "মস্কো", "id" to "Moskow", "ms" to "Moscow", "vi" to "Matxcơva",
            "th" to "มอสโก", "nl" to "Moskou", "pl" to "Moskwa", "uk" to "Москва", "el" to "Μόσχα",
            "sv" to "Moskva", "ro" to "Moscova", "cs" to "Moskva", "sw" to "Moscow"
        ),
        "Kyiv" to mapOf(
            "ar" to "كييف", "ckb" to "کیێڤ", "tr" to "Kiev", "fa" to "کی‌یف", "fr" to "Kiev",
            "es" to "Kiev", "de" to "Kiew", "it" to "Kiev", "pt" to "Kiev", "ru" to "Киев",
            "zh" to "基辅", "zh-TW" to "基輔", "ja" to "キーウ", "ko" to "키이우", "hi" to "कीव",
            "ur" to "کیف", "bn" to "কিয়েভ", "th" to "เคียฟ", "pl" to "Kijów", "uk" to "Київ",
            "el" to "Κίεβο", "cs" to "Kyjev"
        ),
        "Warsaw" to mapOf(
            "ar" to "وارسو", "tr" to "Varşova", "fa" to "ورشو", "fr" to "Varsovie", "es" to "Varsovia",
            "de" to "Warschau", "it" to "Varsavia", "pt" to "Varsóvia", "ru" to "Варшава", "zh" to "华沙",
            "zh-TW" to "華沙", "ja" to "ワルシャワ", "ko" to "바르샤바", "hi" to "वारसॉ", "ur" to "وارسا",
            "pl" to "Warszawa", "uk" to "Варшава", "el" to "Βαρσοβία", "sv" to "Warszawa", "ro" to "Varșovia", "cs" to "Varšava"
        ),
        "Prague" to mapOf(
            "ar" to "براغ", "tr" to "Prag", "fa" to "پراگ", "fr" to "Prague", "es" to "Praga",
            "de" to "Prag", "it" to "Praga", "pt" to "Praga", "ru" to "Прага", "zh" to "布拉格",
            "zh-TW" to "布拉格", "ja" to "プラハ", "ko" to "프라하", "hi" to "प्राग", "ur" to "پراگ",
            "nl" to "Praag", "pl" to "Praga", "uk" to "Прага", "el" to "Πράγα", "sv" to "Prag", "ro" to "Praga", "cs" to "Praha"
        ),
        "Amsterdam" to mapOf(
            "ar" to "أمستردام", "fa" to "آمستردام", "ru" to "Амстердам", "zh" to "阿姆斯特丹", "zh-TW" to "阿姆斯特丹",
            "ja" to "アムステルダム", "ko" to "암스테르담", "hi" to "एम्स्टर्डम", "ur" to "ایمسٹرڈیم", "th" to "อัมสเตอร์ดัม",
            "uk" to "Амстердам", "el" to "Άμστερνταμ"
        ),
        "Stockholm" to mapOf(
            "ar" to "ستوكهولم", "fa" to "استکهلم", "es" to "Estocolmo", "pt" to "Estocolmo", "ru" to "Стокгольм",
            "zh" to "斯德哥尔摩", "zh-TW" to "斯德哥爾摩", "ja" to "ストックホルム", "ko" to "스톡홀름", "hi" to "स्टॉकहोम",
            "ur" to "اسٹاک ہوم", "pl" to "Sztokholm", "uk" to "Стокгольм", "el" to "Στοκχόλμη"
        ),
        "Bucharest" to mapOf(
            "ar" to "بوخارست", "tr" to "Bükreş", "fa" to "بخارست", "fr" to "Bucarest", "es" to "Bucarest",
            "de" to "Bukarest", "it" to "Bucarest", "pt" to "Bucareste", "ru" to "Бухарест", "zh" to "布加勒斯特",
            "zh-TW" to "布加勒斯特", "ja" to "ブカレスト", "ko" to "부쿠레슈티", "pl" to "Bukareszt",
            "uk" to "Бухарест", "el" to "Βουκουρέστι", "ro" to "București", "cs" to "Bukurešť"
        ),
        // Asia, Americas & Oceania
        "Tokyo" to mapOf(
            "ar" to "طوكيو", "ckb" to "تۆکیۆ", "tr" to "Tokyo", "fa" to "توکیو", "fr" to "Tokyo",
            "es" to "Tokio", "de" to "Tokio", "it" to "Tokyo", "pt" to "Tóquio", "ru" to "Токио",
            "zh" to "东京", "zh-TW" to "東京", "ja" to "東京", "ko" to "도쿄", "hi" to "टोक्यो",
            "ur" to "ٹوکیو", "bn" to "টোকিও", "id" to "Tokyo", "ms" to "Tokyo", "vi" to "Tokyo",
            "th" to "โตเกียว", "nl" to "Tokio", "pl" to "Tokio", "uk" to "Токіо", "el" to "Τόκιο",
            "sv" to "Tokyo", "ro" to "Tokyo", "cs" to "Tokio", "sw" to "Tokyo"
        ),
        "Beijing" to mapOf(
            "ar" to "بكين", "ckb" to "پەکین", "tr" to "Pekin", "fa" to "پکن", "fr" to "Pékin",
            "es" to "Pekín", "de" to "Peking", "it" to "Pechino", "pt" to "Pequim", "ru" to "Пекин",
            "zh" to "北京", "zh-TW" to "北京", "ja" to "北京", "ko" to "베이징", "hi" to "बीजिंग",
            "ur" to "بیجنگ", "bn" to "বেইজিং", "id" to "Beijing", "ms" to "Beijing", "vi" to "Bắc Kinh",
            "th" to "ปักกิ่ง", "nl" to "Peking", "pl" to "Pekin", "uk" to "Пекін", "el" to "Πεκίνο",
            "sv" to "Peking", "ro" to "Beijing", "cs" to "Peking", "sw" to "Beijing"
        ),
        "Shanghai" to mapOf(
            "ar" to "شنغهاي", "fa" to "شانگهای", "tr" to "Şanghay", "es" to "Shanghái", "pt" to "Xangai",
            "ru" to "Шанхай", "zh" to "上海", "zh-TW" to "上海", "ja" to "上海", "ko" to "상하이",
            "hi" to "शंघाई", "ur" to "شنگھائی", "bn" to "সাংহাই", "vi" to "Thượng Hải", "th" to "เซี่ยงไฮ้",
            "pl" to "Szanghaj", "uk" to "Шанхай", "el" to "Σαγκάη", "cs" to "Šanghaj"
        ),
        "Seoul" to mapOf(
            "ar" to "سيول", "ckb" to "سیئۆل", "tr" to "Seul", "fa" to "سئول", "fr" to "Séoul",
            "es" to "Seúl", "de" to "Seoul", "it" to "Seul", "pt" to "Seul", "ru" to "Сеул",
            "zh" to "首尔", "zh-TW" to "首爾", "ja" to "ソウル", "ko" to "서울", "hi" to "सियोल",
            "ur" to "سیول", "bn" to "সিউল", "th" to "โซล", "pl" to "Seul", "uk" to "Сеул", "el" to "Σεούλ", "cs" to "Soul"
        ),
        "New Delhi" to mapOf(
            "ar" to "نيودلهي", "ckb" to "نیودێلھی", "tr" to "Yeni Delhi", "fa" to "دهلی نو", "fr" to "New Delhi",
            "es" to "Nueva Delhi", "de" to "Neu-Delhi", "it" to "Nuova Delhi", "pt" to "Nova Déli", "ru" to "Нью-Дели",
            "zh" to "新德里", "zh-TW" to "新德里", "ja" to "ニューデリー", "ko" to "뉴델리", "hi" to "नई दिल्ली",
            "ur" to "نئی دہلی", "bn" to "নতুন দিল্লি", "th" to "นิวเดลี", "pl" to "Nowe Delhi", "uk" to "Нью-Делі",
            "el" to "Νέο Δελχί", "cs" to "Nové Dillí"
        ),
        "Mumbai" to mapOf(
            "ar" to "مومباي", "fa" to "بمبئی", "ru" to "Мумбаи", "zh" to "孟买", "zh-TW" to "孟買",
            "ja" to "ムンバイ", "ko" to "뭄바이", "hi" to "मुंबई", "ur" to "ممبئی", "bn" to "মুম্বাই",
            "th" to "มุมไบ", "uk" to "Мумбаї", "el" to "Βομβάη"
        ),
        "Islamabad" to mapOf(
            "ar" to "إسلام آباد", "fa" to "اسلام‌آباد", "tr" to "İslamabad", "ru" to "Исламабад",
            "zh" to "伊斯兰堡", "zh-TW" to "伊斯蘭馬巴德", "ja" to "イスラマバード", "ko" to "이슬라마바드",
            "hi" to "इस्लामाबाद", "ur" to "اسلام آباد", "bn" to "ইসলামাবাদ", "th" to "อิสลามาบัด", "uk" to "Ісламабад"
        ),
        "Dhaka" to mapOf(
            "ar" to "دكا", "fa" to "داکا", "tr" to "Dakka", "es" to "Daca", "pt" to "Daca",
            "ru" to "Дакка", "zh" to "达卡", "zh-TW" to "達卡", "ja" to "ダッカ", "ko" to "다카",
            "hi" to "ढाका", "ur" to "ڈھاکہ", "bn" to "ঢাকা", "th" to "ธากา", "uk" to "Дакка"
        ),
        "Bangkok" to mapOf(
            "ar" to "بانكوك", "fa" to "بانکوک", "ru" to "Бангкок", "zh" to "曼谷", "zh-TW" to "曼谷",
            "ja" to "バンコク", "ko" to "방콕", "hi" to "बैंकॉक", "ur" to "بنکاک", "bn" to "ব্যাংকক",
            "vi" to "Băng Cốc", "th" to "กรุงเทพมหานคร", "uk" to "Бангкок", "el" to "Μπανγκόκ"
        ),
        "Singapore" to mapOf(
            "ar" to "سنغافورة", "tr" to "Singapur", "fa" to "سنگاپور", "fr" to "Singapour", "es" to "Singapur",
            "de" to "Singapur", "it" to "Singapore", "pt" to "Singapura", "ru" to "Сингапур", "zh" to "新加坡",
            "zh-TW" to "新加坡", "ja" to "シンガポール", "ko" to "싱가포르", "hi" to "सिंगापुर", "ur" to "سنگاپور",
            "bn" to "সিঙ্গাপুর", "id" to "Singapura", "ms" to "Singapura", "th" to "สิงคโปร์",
            "pl" to "Singapur", "uk" to "Сінгапур", "el" to "Σιγκαπούρη", "cs" to "Singapur"
        ),
        "Jakarta" to mapOf(
            "ar" to "جاكرتا", "fa" to "جاکارتا", "tr" to "Cakarta", "es" to "Yakarta", "pt" to "Jacarta",
            "ru" to "Джакарта", "zh" to "雅加达", "zh-TW" to "雅加達", "ja" to "ジャカルタ", "ko" to "자카르타",
            "hi" to "जकार्ता", "ur" to "جکارتہ", "bn" to "জাকার্তা", "th" to "จาการ์ตา", "pl" to "Dżakarta", "uk" to "Джакарта"
        ),
        "Hanoi" to mapOf(
            "ar" to "هانوي", "fa" to "هانوی", "ru" to "Ханой", "zh" to "河内", "zh-TW" to "河內",
            "ja" to "ハノイ", "ko" to "하노이", "hi" to "हनोई", "ur" to "ہنوئی", "vi" to "Hà Nội",
            "th" to "ฮานอย", "uk" to "Ханой", "el" to "Ανόι"
        ),
        "New York" to mapOf(
            "ar" to "نيويورك", "ckb" to "نیویۆرک", "tr" to "New York", "fa" to "نیویورک", "fr" to "New York",
            "es" to "Nueva York", "de" to "New York", "it" to "New York", "pt" to "Nova Iorque", "ru" to "Нью-Йорк",
            "zh" to "纽约", "zh-TW" to "紐約", "ja" to "ニューヨーク", "ko" to "뉴욕", "hi" to "न्यूयॉर्क",
            "ur" to "نیویارک", "bn" to "নিউ ইয়র্ক", "th" to "นิวยอร์ก", "pl" to "Nowy Jork",
            "uk" to "Нью-Йорк", "el" to "Νέα Υόρκη"
        ),
        "Sydney" to mapOf(
            "ar" to "سيدني", "fa" to "سیدنی", "es" to "Sídney", "ru" to "Сидней", "zh" to "悉尼",
            "zh-TW" to "雪梨", "ja" to "シドニー", "ko" to "시드니", "hi" to "सिडनी", "ur" to "سڈنی",
            "bn" to "সিডনি", "th" to "ซิดนีย์", "uk" to "Сідней", "el" to "Σίδνεϊ"
        ),
        "Nairobi" to mapOf(
            "ar" to "نيروبي", "fa" to "نایروبی", "ru" to "Найроби", "zh" to "内罗毕", "zh-TW" to "奈洛比",
            "ja" to "ナイロビ", "ko" to "나이로비", "hi" to "नैरोबी", "ur" to "نیروبی", "th" to "ไนโรบี", "uk" to "Найробі", "sw" to "Nairobi"
        ),
        // Famous Peaks & Landmarks
        "Mt. Everest" to mapOf(
            "ar" to "جبل إفرست", "ckb" to "چیای ئێڤەرێست", "tr" to "Everest Dağı", "fa" to "کوه اورست",
            "fr" to "Mont Everest", "es" to "Monte Everest", "de" to "Mount Everest", "it" to "Monte Everest",
            "pt" to "Monte Everest", "ru" to "Эверест", "zh" to "珠穆朗玛峰", "zh-TW" to "聖母峰",
            "ja" to "エベレスト", "ko" to "에베레스트산", "hi" to "माउंट एवरेस्ट", "ur" to "ماؤنٹ ایورسٹ",
            "bn" to "মাউন্ট এভারেস্ট", "id" to "Gunung Everest", "ms" to "Gunung Everest", "vi" to "Đỉnh Everest",
            "th" to "ยอดเขาเอเวอเรสต์", "nl" to "Mount Everest", "pl" to "Mount Everest", "uk" to "Еверест",
            "el" to "Έβερεστ", "sv" to "Mount Everest", "ro" to "Muntele Everest", "cs" to "Mount Everest", "sw" to "Mlima Everest"
        ),
        "Mt. Fuji" to mapOf(
            "ar" to "جبل فوجي", "tr" to "Fuji Dağı", "fa" to "کوه فوجی", "fr" to "Mont Fuji", "es" to "Monte Fuji",
            "de" to "Fuji", "it" to "Monte Fuji", "pt" to "Monte Fuji", "ru" to "Фудзияма", "zh" to "富士山",
            "zh-TW" to "富士山", "ja" to "富士山", "ko" to "후지산", "hi" to "माउंट फ़ूजी", "ur" to "ماؤنٹ فیوجی",
            "th" to "ภูเขาไฟฟูจิ", "uk" to "Фудзіяма", "el" to "Όρος Φούτζι"
        ),
        "Mt. Kilimanjaro" to mapOf(
            "ar" to "جبل كليمنجارو", "tr" to "Kilimanjaro Dağı", "fa" to "کوه کلیمانجارو", "fr" to "Kilimandjaro",
            "es" to "Monte Kilimanjaro", "de" to "Kilimandscharo", "ru" to "Килиманджаро", "zh" to "乞力马扎罗山",
            "zh-TW" to "吉力馬札羅山", "ja" to "キリマンジャロ", "ko" to "킬리만자로산", "hi" to "किलिमंजारो",
            "ur" to "ماؤنٹ کلیمنجارو", "th" to "เขาคิลิมันจาโร", "uk" to "Кіліманджаро", "sw" to "Mlima Kilimanjaro"
        ),
        "Babylon Ruins" to mapOf(
            "ar" to "بابل الأثرية", "ckb" to "بابل", "tr" to "Babil Harabeleri", "fa" to "ویرانه‌های بابل",
            "fr" to "Ruines de Babylone", "es" to "Ruinas de Babilonia", "de" to "Ruinen von Babylon",
            "it" to "Rovine di Babilonia", "pt" to "Ruínas da Babilônia", "ru" to "Руины Вавилона",
            "zh" to "巴比伦遗址", "zh-TW" to "巴比倫遺址", "ja" to "バビロン遺跡", "ko" to "바빌론 유적",
            "hi" to "बेबीलोन के खंडहर", "ur" to "بابل کے کھنڈرات", "bn" to "ব্যাবিলন ধ্বংসাবশেষ",
            "id" to "Reruntuhan Babilonia", "ms" to "Runtuhan Babylon", "vi" to "Tàn tích Babylon",
            "th" to "ซากเมืองบาบิโลน", "nl" to "Ruïnes van Babylon", "pl" to "Ruiny Babilonu",
            "uk" to "Руїни Вавилона", "el" to "Ερείπια της Βαβυλώνας", "sv" to "Babylons ruiner",
            "ro" to "Ruinele Babilonului", "cs" to "Ruiny Babylonu", "sw" to "Magofu ya Babeli"
        ),
        "Pyramids of Giza" to mapOf(
            "ar" to "أهرامات الجيزة", "ckb" to "هەرەمەکانی جیزە", "tr" to "Gize Piramitleri", "fa" to "اهرام جیزه",
            "fr" to "Pyramides de Gizeh", "es" to "Pirámides de Guiza", "de" to "Pyramiden von Gizeh",
            "it" to "Piramidi di Giza", "pt" to "Pirâmides de Gizé", "ru" to "Пирамиды Гизы",
            "zh" to "吉萨金字塔", "zh-TW" to "吉薩金字塔", "ja" to "ギザのピラミッド", "ko" to "기자 피라미드",
            "hi" to "गीज़ा के पिरामिड", "ur" to "اہرامِ جیزہ", "bn" to "গিজার পিরামিড",
            "id" to "Piramida Giza", "ms" to "Piramid Giza", "vi" to "Kim tự tháp Giza",
            "th" to "พีระมิดกิซา", "nl" to "Piramiden van Gizeh", "pl" to "Piramidy w Gizie",
            "uk" to "Піраміди Гізи", "el" to "Πυραμίδες της Γκίζας", "sv" to "Pyramiderna i Giza",
            "ro" to "Piramidele din Giza", "cs" to "Pyramidy v Gíze", "sw" to "Piramidi za Giza"
        ),
        "Eiffel Tower" to mapOf(
            "ar" to "برج إيفل", "ckb" to "بورجی ئیڤڵ", "tr" to "Eyfel Kulesi", "fa" to "برج ایفل",
            "fr" to "Tour Eiffel", "es" to "Torre Eiffel", "de" to "Eiffelturm", "it" to "Torre Eiffel",
            "pt" to "Torre Eiffel", "ru" to "Эйфелева башня", "zh" to "埃菲尔铁塔", "zh-TW" to "艾菲爾鐵塔",
            "ja" to "エッフェル塔", "ko" to "에펠탑", "hi" to "एफिल टावर", "ur" to "ایفل ٹاور",
            "bn" to "আইফেল টাওয়ার", "id" to "Menara Eiffel", "ms" to "Menara Eiffel", "vi" to "Tháp Eiffel",
            "th" to "หอไอเฟล", "nl" to "Eiffeltoren", "pl" to "Wieża Eiffla", "uk" to "Ейфелева вежа",
            "el" to "Πύργος του Άιφελ", "sv" to "Eiffeltornet", "ro" to "Turnul Eiffel", "cs" to "Eiffelova věž", "sw" to "Mnara wa Eiffel"
        ),
        "Burj Khalifa" to mapOf(
            "ar" to "برج خليفة", "ckb" to "بورجی خەلیفە", "tr" to "Burç Halife", "fa" to "برج خلیفه",
            "fr" to "Burj Khalifa", "ru" to "Бурдж-Халифа", "zh" to "哈利法塔", "zh-TW" to "哈里發塔",
            "ja" to "ブルジュ・ハリファ", "ko" to "부르즈 할리파", "hi" to "बुर्ज खलीफा", "ur" to "برج خلیفہ",
            "bn" to "বুর্জ খলিফা", "th" to "เบิร์จคาลิฟา", "uk" to "Бурдж Халіфа", "el" to "Μπουρτζ Χαλίφα"
        ),
        "Taj Mahal" to mapOf(
            "ar" to "تاج محل", "ckb" to "تاج مەحەل", "tr" to "Tac Mahal", "fa" to "تاج محل",
            "ru" to "Тадж-Махал", "zh" to "泰姬陵", "zh-TW" to "泰姬瑪哈陵", "ja" to "タージ・マハル",
            "ko" to "타지마할", "hi" to "ताज महल", "ur" to "تاج محل", "bn" to "তাজমহল",
            "th" to "ทัชมาฮาล", "uk" to "Тадж-Махал", "el" to "Ταζ Μαχάλ"
        ),
        "Qibla (Kaaba)" to mapOf(
            "ar" to "القبلة (الكعبة)", "ckb" to "قیبلە (کەعبە)", "tr" to "Kıble (Kabe)", "fa" to "قبله (کعبه)",
            "fr" to "Qibla (Kaaba)", "es" to "Alquibla (Kaaba)", "de" to "Qibla (Kaaba)", "it" to "Qibla (Kaaba)",
            "pt" to "Qibla (Caaba)", "ru" to "Кибла (Кааба)", "zh" to "朝拜方向 (天房)", "zh-TW" to "朝拜方向 (天房)",
            "ja" to "キブラ (カアバ)", "ko" to "키블라 (카바)", "hi" to "क़िबला (काबा)", "ur" to "قبلہ (کعبہ)",
            "bn" to "কিবলা (কাবা)", "id" to "Kiblat (Ka'bah)", "ms" to "Kiblat (Kaabah)", "vi" to "Qibla (Kaaba)",
            "th" to "กิบลัต (กะอ์บะฮ์)", "nl" to "Qibla (Kaäba)", "pl" to "Kibla (Kaba)", "uk" to "Кібла (Кааба)",
            "el" to "Κίμπλα (Κάαμπα)", "sv" to "Qibla (Kaba)", "ro" to "Qibla (Kaaba)", "cs" to "Qibla (Kába)", "sw" to "Qibla (Kaaba)"
        )
    )

    // Special AR HUD / Celestial / Navigation labels across all 30 languages
    private val specialLabels: Map<String, Map<String, String>> = mapOf(
        "Qibla" to mapOf(
            "ar" to "القبلة", "ckb" to "قیبلە", "tr" to "Kıble", "fa" to "قبله", "fr" to "Qibla",
            "es" to "Alquibla", "de" to "Qibla", "it" to "Qibla", "pt" to "Qibla", "ru" to "Кибла",
            "zh" to "朝向", "zh-TW" to "朝向", "ja" to "キブラ", "ko" to "키블라", "hi" to "क़िबला",
            "ur" to "قبلہ", "bn" to "কিবলা", "id" to "Kiblat", "ms" to "Kiblat", "vi" to "Qibla",
            "th" to "กิบลัต", "nl" to "Qibla", "pl" to "Kibla", "uk" to "Кібла", "el" to "Κίμπλα",
            "sv" to "Qibla", "ro" to "Qibla", "cs" to "Qibla", "sw" to "Qibla"
        ),
        "SUN" to mapOf(
            "ar" to "الشمس", "ckb" to "خۆر", "tr" to "GÜNEŞ", "fa" to "خورشید", "fr" to "SOLEIL",
            "es" to "SOL", "de" to "SONNE", "it" to "SOLE", "pt" to "SOL", "ru" to "СОЛНЦЕ",
            "zh" to "太阳", "zh-TW" to "太陽", "ja" to "太陽", "ko" to "태양", "hi" to "सूर्य",
            "ur" to "سورج", "bn" to "সূর্য", "id" to "MATAHARI", "ms" to "MATAHARI", "vi" to "MẶT TRỜI",
            "th" to "ดวงอาทิตย์", "nl" to "ZON", "pl" to "SŁOŃCE", "uk" to "СОНЦЕ", "el" to "ΗΛΙΟΣ",
            "sv" to "SOL", "ro" to "SOARE", "cs" to "SLUNCE", "sw" to "JUA"
        ),
        "MOON" to mapOf(
            "ar" to "القمر", "ckb" to "مانگ", "tr" to "AY", "fa" to "ماه", "fr" to "LUNE",
            "es" to "LUNA", "de" to "MOND", "it" to "LUNA", "pt" to "LUA", "ru" to "ЛУНА",
            "zh" to "月球", "zh-TW" to "月球", "ja" to "月", "ko" to "달", "hi" to "चंद्रमा",
            "ur" to "چاند", "bn" to "চাঁদ", "id" to "BULAN", "ms" to "BULAN", "vi" to "MẶT TRĂNG",
            "th" to "ดวงจันทร์", "nl" to "MAAN", "pl" to "KSIĘŻYC", "uk" to "МІСЯЦЬ", "el" to "ΣΕΛΗΝΗ",
            "sv" to "MÅNE", "ro" to "LUNĂ", "cs" to "MĚSÍC", "sw" to "MWEZI"
        ),
        "Sunrise" to mapOf(
            "ar" to "الشروق", "ckb" to "خۆرھەڵاتن", "tr" to "Gün doğumu", "fa" to "طلوع", "fr" to "Lever",
            "es" to "Amanecer", "de" to "Aufgang", "it" to "Alba", "pt" to "Nascer", "ru" to "Восход",
            "zh" to "日出", "zh-TW" to "日出", "ja" to "日の出", "ko" to "일출", "hi" to "सूर्योदय",
            "ur" to "طلوع", "bn" to "সূর্যোদয়", "id" to "Terbit", "ms" to "Terbit", "vi" to "Bình minh",
            "th" to "พระอาทิตย์ขึ้น", "nl" to "Opkomst", "pl" to "Wschód", "uk" to "Схід", "el" to "Ανατολή",
            "sv" to "Soluppgång", "ro" to "Răsărit", "cs" to "Východ", "sw" to "Machweo"
        ),
        "Sunset" to mapOf(
            "ar" to "الغروب", "ckb" to "خۆرئاوابوون", "tr" to "Gün batımı", "fa" to "غروب", "fr" to "Coucher",
            "es" to "Atardecer", "de" to "Untergang", "it" to "Tramonto", "pt" to "Pôr do sol", "ru" to "Закат",
            "zh" to "日落", "zh-TW" to "日落", "ja" to "日の入り", "ko" to "일몰", "hi" to "सूर्यास्त",
            "ur" to "غروب", "bn" to "সূর্যাস্ত", "id" to "Terbenam", "ms" to "Terbenam", "vi" to "Hoàng hôn",
            "th" to "พระอาทิตย์ตก", "nl" to "Ondergang", "pl" to "Zachód", "uk" to "Захід", "el" to "Δύση",
            "sv" to "Solnedgång", "ro" to "Apus", "cs" to "Západ", "sw" to "Magharibi"
        ),
        "START" to mapOf(
            "ar" to "البداية", "ckb" to "سەرەتا", "tr" to "BAŞLA", "fa" to "شروع", "fr" to "DÉPART",
            "es" to "INICIO", "de" to "START", "it" to "INIZIO", "pt" to "INÍCIO", "ru" to "СТАРТ",
            "zh" to "起点", "zh-TW" to "起點", "ja" to "開始", "ko" to "출발", "hi" to "प्रारंभ",
            "ur" to "آغاز", "bn" to "শুরু", "id" to "MULAI", "ms" to "MULA", "vi" to "BẮT ĐẦU",
            "th" to "เริ่มต้น", "nl" to "START", "pl" to "START", "uk" to "СТАРТ", "el" to "ΑΡΧΗ",
            "sv" to "START", "ro" to "START", "cs" to "START", "sw" to "MWANZO"
        ),
        "Polaris" to mapOf(
            "ar" to "نجم القطب", "ckb" to "ئەستێرەی جەمسەر", "tr" to "Kutup Yıldızı", "fa" to "ستاره قطبی",
            "fr" to "Étoile polaire", "es" to "Estrella Polar", "de" to "Polarstern", "it" to "Stella Polare",
            "pt" to "Estrela Polar", "ru" to "Полярная", "zh" to "北极星", "zh-TW" to "北極星",
            "ja" to "北極星", "ko" to "북극성", "hi" to "ध्रुव तारा", "ur" to "قطب تارا",
            "bn" to "ধ্রুবতারা", "id" to "Bintang Utara", "ms" to "Bintang Utara", "vi" to "Sao Bắc Đẩu",
            "th" to "ดาวเหนือ", "nl" to "Poolster", "pl" to "Gwiazda Polarna", "uk" to "Полярна",
            "el" to "Πολικός", "sv" to "Polstjärnan", "ro" to "Steaua Polară", "cs" to "Polárka", "sw" to "Polaris"
        ),
        "Sirius" to mapOf(
            "ar" to "الشعرى اليمانية", "ckb" to "سیریۆس", "tr" to "Sirius", "fa" to "شعرای یمانی",
            "ru" to "Сириус", "zh" to "天狼星", "zh-TW" to "天狼星", "ja" to "シリウス", "ko" to "시리우스",
            "hi" to "सिरियस", "ur" to "شعریٰ", "bn" to "লুব্ধক", "th" to "ดาวซิริอุส", "uk" to "Сіріус", "el" to "Σείριος"
        ),
        "Vega" to mapOf(
            "ar" to "النسر الواقع", "fa" to "کرکس نشسته", "ru" to "Вега", "zh" to "织女星", "zh-TW" to "織女星",
            "ja" to "ベガ", "ko" to "베가", "hi" to "वेगा", "th" to "ดาวเวกา", "uk" to "Вега", "el" to "Βέγας"
        ),
        "Betelgeuse" to mapOf(
            "ar" to "منكب الجوزاء", "fa" to "ابط‌الجوزا", "fr" to "Bételgeuse", "ru" to "Бетельгейзе",
            "zh" to "参宿四", "zh-TW" to "參宿四", "ja" to "ベテルギウス", "ko" to "베텔게우스",
            "hi" to "बेटेलजूस", "uk" to "Бетельгейзе", "el" to "Μπετελγκέζ"
        ),
        "Rigel" to mapOf(
            "ar" to "رجل الجبار", "fa" to "رجل‌الجبار", "ru" to "Ригель", "zh" to "参宿七", "zh-TW" to "參宿七",
            "ja" to "リゲル", "ko" to "리겔", "uk" to "Рігель", "el" to "Ρίγκελ"
        )
    )

    // Generic geo-feature prefix translations for peaks & airports across 30 languages
    private val mtPrefix: Map<String, String> = mapOf(
        "ar" to "جبل", "ckb" to "چیای", "tr" to "Dağ", "fa" to "کوه", "fr" to "Mont",
        "es" to "Monte", "de" to "Berg", "it" to "Monte", "pt" to "Monte", "ru" to "Гора",
        "zh" to "山", "zh-TW" to "山", "ja" to "山", "ko" to "산", "hi" to "पर्वत",
        "ur" to "کوہ", "bn" to "পর্বত", "id" to "Gunung", "ms" to "Gunung", "vi" to "Núi",
        "th" to "เขา", "nl" to "Berg", "pl" to "Góra", "uk" to "Гора", "el" to "Όρος",
        "sv" to "Berg", "ro" to "Muntele", "cs" to "Hora", "sw" to "Mlima"
    )

    private val airportWord: Map<String, String> = mapOf(
        "ar" to "مطار", "ckb" to "فڕۆکەخانەی", "tr" to "Havalimanı", "fa" to "فرودگاه", "fr" to "Aéroport",
        "es" to "Aeropuerto", "de" to "Flughafen", "it" to "Aeroporto", "pt" to "Aeroporto", "ru" to "Аэропорт",
        "zh" to "机场", "zh-TW" to "機場", "ja" to "空港", "ko" to "공항", "hi" to "हवाई अड्डा",
        "ur" to "ایئرپورٹ", "bn" to "বিমানবندر", "id" to "Bandara", "ms" to "Lapangan Terbang", "vi" to "Sân bay",
        "th" to "สนามบิน", "nl" to "Luchthaven", "pl" to "Lotnisko", "uk" to "Аеропорт", "el" to "Αεροδρόμιο",
        "sv" to "Flygplats", "ro" to "Aeroport", "cs" to "Letiště", "sw" to "Uwanja wa Ndege"
    )

    private val riverWord: Map<String, String> = mapOf(
        "ar" to "نهر", "ckb" to "ڕووباری", "tr" to "Nehri", "fa" to "رود", "fr" to "Fleuve",
        "es" to "Río", "de" to "Fluss", "it" to "Fiume", "pt" to "Rio", "ru" to "Река",
        "zh" to "河", "zh-TW" to "河", "ja" to "川", "ko" to "강", "hi" to "नदी",
        "ur" to "دریا", "bn" to "নদী", "id" to "Sungai", "ms" to "Sungai", "vi" to "Sông",
        "th" to "แม่น้ำ", "nl" to "Rivier", "pl" to "Rzeka", "uk" to "Річка", "el" to "Ποταμός",
        "sv" to "Flod", "ro" to "Râul", "cs" to "Řeka", "sw" to "Mto"
    )

    private val lakeWord: Map<String, String> = mapOf(
        "ar" to "بحيرة", "ckb" to "دەریاچەی", "tr" to "Gölü", "fa" to "دریاچه", "fr" to "Lac",
        "es" to "Lago", "de" to "See", "it" to "Lago", "pt" to "Lago", "ru" to "Озеро",
        "zh" to "湖", "zh-TW" to "湖", "ja" to "湖", "ko" to "호수", "hi" to "झील",
        "ur" to "جھیل", "bn" to "হ্রদ", "id" to "Danau", "ms" to "Tasik", "vi" to "Hồ",
        "th" to "ทะเลสาบ", "nl" to "Meer", "pl" to "Jezioro", "uk" to "Озеро", "el" to "Λίμνη",
        "sv" to "Sjö", "ro" to "Lacul", "cs" to "Jezero", "sw" to "Ziwa"
    )

    private val forestWord: Map<String, String> = mapOf(
        "ar" to "غابة", "ckb" to "دارستانی", "tr" to "Ormanı", "fa" to "جنگل", "fr" to "Forêt",
        "es" to "Bosque", "de" to "Wald", "it" to "Foresta", "pt" to "Floresta", "ru" to "Лес",
        "zh" to "森林", "zh-TW" to "森林", "ja" to "森", "ko" to "숲", "hi" to "जंगल",
        "ur" to "جنگل", "bn" to "বন", "id" to "Hutan", "ms" to "Hutan", "vi" to "Rừng",
        "th" to "ป่า", "nl" to "Bos", "pl" to "Las", "uk" to "Ліс", "el" to "Δάσος",
        "sv" to "Skog", "ro" to "Pădurea", "cs" to "Les", "sw" to "Msitu"
    )

    fun localizeSpecialLabel(key: String, language: CityNameLanguage): String {
        if (language == CityNameLanguage.ENGLISH) return key
        return specialLabels[key]?.get(language.isoCode) ?: key
    }

    fun localizeStar(englishName: String, arabicName: String, language: CityNameLanguage): String {
        if (language == CityNameLanguage.ENGLISH) return englishName
        if (language == CityNameLanguage.ARABIC && arabicName.isNotBlank()) return arabicName
        specialLabels[englishName]?.get(language.isoCode)?.let { return it }
        if (language.isRtl && arabicName.isNotBlank()) return arabicName
        return englishName
    }

    /**
     * Resolves a place name into any of the 30 [CityNameLanguage]s:
     * 1. Exact curated exonym match in [placeExonyms]
     * 2. Arabic/Kurdish/Persian/Urdu script fallback to curated [arabicName] if available
     * 3. Smart prefix/suffix localization for peaks (`Mt. X`), airports (`X Intl (CODE)`),
     *    rivers (`X River`), lakes (`Lake X`), and forests (`X Forest`)
     * 4. Clean English fallback for universal readability.
     */
    fun localizePlace(
        englishName: String,
        arabicName: String = "",
        language: CityNameLanguage
    ): String {
        if (language == CityNameLanguage.ENGLISH) return englishName
        if (language == CityNameLanguage.ARABIC && arabicName.isNotBlank()) return arabicName

        // 1. Direct curated 30-language exonym lookup
        placeExonyms[englishName]?.get(language.isoCode)?.let { return it }

        // 2. Arabic-script regional languages (Kurdish, Persian, Urdu) benefit from Arabic script names
        // for regional towns when a dedicated exonym isn't overridden above.
        if (language.isRtl && arabicName.isNotBlank()) {
            return arabicName
        }

        val isSuffixLang = language in setOf(
            CityNameLanguage.CHINESE_SIMPLIFIED,
            CityNameLanguage.CHINESE_TRADITIONAL,
            CityNameLanguage.JAPANESE,
            CityNameLanguage.KOREAN,
            CityNameLanguage.TURKISH,
            CityNameLanguage.HINDI
        )

        // 3. Smart localization for airport names like "Baghdad Intl (BGW)"
        val airportMatch = Regex("^(.+?)\\s+(?:Intl|Airport)\\s+\\(([A-Z]{3})\\)$").find(englishName)
        if (airportMatch != null) {
            val baseCity = airportMatch.groupValues[1]
            val iata = airportMatch.groupValues[2]
            val localizedCity = placeExonyms[baseCity]?.get(language.isoCode) ?: baseCity
            val ap = airportWord[language.isoCode]
            if (ap != null) {
                return if (isSuffixLang) "$localizedCity $ap ($iata)" else "$ap $localizedCity ($iata)"
            }
        }

        // 4. Smart localization for peaks like "Mt. Damavand"
        if (englishName.startsWith("Mt. ")) {
            val peakBase = englishName.removePrefix("Mt. ").trim()
            val prefix = mtPrefix[language.isoCode]
            if (prefix != null) {
                return if (isSuffixLang) "$peakBase $prefix" else "$prefix $peakBase"
            }
        }

        // 5. Smart localization for Rivers, Lakes & Forests across all 30 languages
        if (englishName.endsWith(" River")) {
            val base = englishName.removeSuffix(" River").trim()
            riverWord[language.isoCode]?.let { w ->
                return if (isSuffixLang) "$base $w" else "$w $base"
            }
        }
        if (englishName.startsWith("Lake ")) {
            val base = englishName.removePrefix("Lake ").trim()
            lakeWord[language.isoCode]?.let { w ->
                return if (isSuffixLang) "$base $w" else "$w $base"
            }
        }
        if (englishName.endsWith(" Forest")) {
            val base = englishName.removeSuffix(" Forest").trim()
            forestWord[language.isoCode]?.let { w ->
                return if (isSuffixLang) "$base $w" else "$w $base"
            }
        }

        return englishName
    }

    /**
     * Checks whether a search query matches ANY of the 30 localized names of a place.
     */
    fun matchesAnyLocalizedName(englishName: String, query: String): Boolean {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return false
        val map = placeExonyms[englishName] ?: return false
        return map.values.any { it.lowercase(Locale.ROOT).contains(q) }
    }
}

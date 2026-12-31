package com.arballcompass.geo

import android.content.Context
import android.location.Geocoder
import com.arballcompass.model.CityLocation
import java.util.Locale

/**
 * Curated offline database of major cities & mountain peaks across Iraq, the Middle East,
 * Europe, Asia, Africa, the Americas, and Oceania — complete with both English and Arabic names,
 * plus Android Geocoder lookup fallback so users can track any city worldwide.
 */
object WorldCitiesDatabase {

    val cities: List<CityLocation> = listOf(
        // Iraq (comprehensive coverage with Arabic names)
        CityLocation("Baghdad", "Iraq", 33.3152, 44.3661, arabicName = "بغداد"),
        CityLocation("Basra", "Iraq", 30.5085, 47.7804, arabicName = "البصرة"),
        CityLocation("Mosul", "Iraq", 36.3489, 43.1577, arabicName = "الموصل"),
        CityLocation("Erbil", "Iraq", 36.1911, 44.0092, arabicName = "أربيل"),
        CityLocation("Sulaymaniyah", "Iraq", 35.5650, 45.4329, arabicName = "السليمانية"),
        CityLocation("Kirkuk", "Iraq", 35.4681, 44.3922, arabicName = "كركوك"),
        CityLocation("Najaf", "Iraq", 32.0000, 44.3360, arabicName = "النجف"),
        CityLocation("Karbala", "Iraq", 32.6160, 44.0249, arabicName = "كربلاء"),
        CityLocation("Nasiriyah", "Iraq", 31.0439, 46.2573, arabicName = "الناصرية"),
        CityLocation("Hillah", "Iraq", 32.4723, 44.4211, arabicName = "الحلة"),
        CityLocation("Ramadi", "Iraq", 33.4258, 43.2992, arabicName = "الرمادي"),
        CityLocation("Fallujah", "Iraq", 33.3491, 43.7860, arabicName = "الفلوجة"),
        CityLocation("Tikrit", "Iraq", 34.6158, 43.6786, arabicName = "تكريت"),
        CityLocation("Samarra", "Iraq", 34.1959, 43.8857, arabicName = "سامراء"),
        CityLocation("Duhok", "Iraq", 36.8669, 42.9503, arabicName = "دهوك"),
        CityLocation("Zakho", "Iraq", 37.1487, 42.6859, arabicName = "زاخو"),
        CityLocation("Kut", "Iraq", 32.5128, 45.8182, arabicName = "الكوت"),
        CityLocation("Amarah", "Iraq", 31.8359, 47.1448, arabicName = "العمارة"),
        CityLocation("Diwaniyah", "Iraq", 31.9929, 44.9255, arabicName = "الديوانية"),
        CityLocation("Samawah", "Iraq", 31.3320, 45.2944, arabicName = "السماوة"),
        CityLocation("Baqubah", "Iraq", 33.7481, 44.6436, arabicName = "بعقوبة"),
        CityLocation("Halabja", "Iraq", 35.1778, 45.9861, arabicName = "حلبجة"),
        CityLocation("Sinjar", "Iraq", 36.3209, 41.8754, arabicName = "سنجار"),
        CityLocation("Rutba", "Iraq", 33.0381, 40.2848, arabicName = "الرطبة"),
        CityLocation("Qaim", "Iraq", 34.3908, 41.0725, arabicName = "القائم"),
        CityLocation("Haditha", "Iraq", 34.1397, 42.3781, arabicName = "حديثة"),
        CityLocation("Fao", "Iraq", 29.9742, 48.4731, arabicName = "الفاو"),
        CityLocation("Kufa", "Iraq", 32.0297, 44.4006, arabicName = "الكوفة"),
        CityLocation("Zubayr", "Iraq", 30.3921, 47.7018, arabicName = "الزبير"),
        CityLocation("Shatrah", "Iraq", 31.4091, 46.1728, arabicName = "الشطرة"),
        CityLocation("Suq al-Shuyukh", "Iraq", 30.8920, 46.4633, arabicName = "سوق الشيوخ"),
        CityLocation("Afak", "Iraq", 32.0643, 45.2474, arabicName = "عفك"),
        CityLocation("Balad", "Iraq", 34.0149, 44.1457, arabicName = "بلد"),
        CityLocation("Tuz Khurmatu", "Iraq", 34.8881, 44.6326, arabicName = "طوزخورماتو"),
        CityLocation("Kalar", "Iraq", 34.6289, 45.3219, arabicName = "كلار"),
        CityLocation("Ranya", "Iraq", 36.2551, 44.8824, arabicName = "رانية"),
        CityLocation("Soran", "Iraq", 36.6532, 44.5441, arabicName = "سوران"),
        CityLocation("Akre", "Iraq", 36.7414, 43.8933, arabicName = "عقرة"),
        CityLocation("Amedi", "Iraq", 37.0925, 43.4877, arabicName = "العمادية"),
        CityLocation("Shaqlawa", "Iraq", 36.4044, 44.3256, arabicName = "شقلاوة"),
        CityLocation("Hit", "Iraq", 33.6366, 42.8277, arabicName = "هيت"),
        CityLocation("Anah", "Iraq", 34.3686, 41.9819, arabicName = "عانة"),
        CityLocation("Khanaqin", "Iraq", 34.3482, 45.3907, arabicName = "خانقين"),
        CityLocation("Badra", "Iraq", 33.1167, 45.9333, arabicName = "بدرة"),
        CityLocation("Tal Afar", "Iraq", 36.3791, 42.4481, arabicName = "تلعفر"),
        CityLocation("Chamchamal", "Iraq", 35.5336, 44.8343, arabicName = "جمجمال"),
        CityLocation("Koya", "Iraq", 36.0829, 44.6287, arabicName = "كويسنجق"),
        CityLocation("Umm Qasr", "Iraq", 30.0362, 47.9195, arabicName = "أم قصر"),

        // Middle East & Arabian Peninsula
        CityLocation("Kuwait City", "Kuwait", 29.3759, 47.9774, arabicName = "الكويت"),
        CityLocation("Amman", "Jordan", 31.9454, 35.9284, arabicName = "عمّان"),
        CityLocation("Aqaba", "Jordan", 29.5321, 35.0063, arabicName = "العقبة"),
        CityLocation("Irbid", "Jordan", 32.5568, 35.8469, arabicName = "إربد"),
        CityLocation("Damascus", "Syria", 33.5138, 36.2765, arabicName = "دمشق"),
        CityLocation("Aleppo", "Syria", 36.2021, 37.1343, arabicName = "حلب"),
        CityLocation("Homs", "Syria", 34.7324, 36.7137, arabicName = "حمص"),
        CityLocation("Latakia", "Syria", 35.5317, 35.7918, arabicName = "اللاذقية"),
        CityLocation("Deir ez-Zor", "Syria", 35.3359, 40.1408, arabicName = "دير الزور"),
        CityLocation("Beirut", "Lebanon", 33.8938, 35.5018, arabicName = "بيروت"),
        CityLocation("Tripoli", "Lebanon", 34.4367, 35.8497, arabicName = "طرابلس"),
        CityLocation("Jerusalem", "Palestine", 31.7683, 35.2137, arabicName = "القدس"),
        CityLocation("Gaza", "Palestine", 31.5017, 34.4668, arabicName = "غزة"),
        CityLocation("Riyadh", "Saudi Arabia", 24.7136, 46.6753, arabicName = "الرياض"),
        CityLocation("Makkah", "Saudi Arabia", 21.4225, 39.8262, arabicName = "مكة المكرمة"),
        CityLocation("Madinah", "Saudi Arabia", 24.4672, 39.6111, arabicName = "المدينة المنورة"),
        CityLocation("Jeddah", "Saudi Arabia", 21.4858, 39.1925, arabicName = "جدة"),
        CityLocation("Dammam", "Saudi Arabia", 26.4207, 50.0888, arabicName = "الدمام"),
        CityLocation("Tabuk", "Saudi Arabia", 28.3835, 36.5662, arabicName = "تبوك"),
        CityLocation("Hail", "Saudi Arabia", 27.5114, 41.7208, arabicName = "حائل"),
        CityLocation("Arar", "Saudi Arabia", 30.9753, 41.0381, arabicName = "عرعر"),
        CityLocation("Abha", "Saudi Arabia", 18.2164, 42.5053, arabicName = "أبها"),
        CityLocation("Doha", "Qatar", 25.2854, 51.5310, arabicName = "الدوحة"),
        CityLocation("Manama", "Bahrain", 26.2285, 50.5860, arabicName = "المنامة"),
        CityLocation("Dubai", "UAE", 25.2048, 55.2708, arabicName = "دبي"),
        CityLocation("Abu Dhabi", "UAE", 24.4539, 54.3773, arabicName = "أبو ظبي"),
        CityLocation("Sharjah", "UAE", 25.3463, 55.4209, arabicName = "الشارقة"),
        CityLocation("Muscat", "Oman", 23.5880, 58.3829, arabicName = "مسقط"),
        CityLocation("Salalah", "Oman", 17.0151, 54.0924, arabicName = "صلالة"),
        CityLocation("Sanaa", "Yemen", 15.3694, 44.1910, arabicName = "صنعاء"),
        CityLocation("Aden", "Yemen", 12.7855, 45.0187, arabicName = "عدن"),

        // Iran
        CityLocation("Tehran", "Iran", 35.6892, 51.3890, arabicName = "طهران"),
        CityLocation("Kermanshah", "Iran", 34.3142, 47.0650, arabicName = "كرمانشاه"),
        CityLocation("Ahvaz", "Iran", 31.3183, 48.6706, arabicName = "الأهواز"),
        CityLocation("Ilam", "Iran", 33.6374, 46.4227, arabicName = "إيلام"),
        CityLocation("Sanandaj", "Iran", 35.3219, 46.9862, arabicName = "سنندج"),
        CityLocation("Hamadan", "Iran", 34.7989, 48.5150, arabicName = "همدان"),
        CityLocation("Tabriz", "Iran", 38.0962, 46.2738, arabicName = "تبريز"),
        CityLocation("Urmia", "Iran", 37.5527, 45.0761, arabicName = "أرومية"),
        CityLocation("Isfahan", "Iran", 32.6546, 51.6680, arabicName = "أصفهان"),
        CityLocation("Shiraz", "Iran", 29.5918, 52.5837, arabicName = "شيراز"),
        CityLocation("Mashhad", "Iran", 36.2605, 59.6168, arabicName = "مشهد"),
        CityLocation("Qom", "Iran", 34.6416, 50.8746, arabicName = "قم"),
        CityLocation("Abadan", "Iran", 30.3392, 48.3043, arabicName = "عبادان"),
        CityLocation("Bandar Abbas", "Iran", 27.1832, 56.2666, arabicName = "بندر عباس"),

        // Turkey & Caucasus
        CityLocation("Istanbul", "Turkey", 41.0082, 28.9784, arabicName = "إسطنبول"),
        CityLocation("Ankara", "Turkey", 39.9334, 32.8597, arabicName = "أنقرة"),
        CityLocation("Izmir", "Turkey", 38.4237, 27.1428, arabicName = "إزمير"),
        CityLocation("Antalya", "Turkey", 36.8969, 30.7133, arabicName = "أنطاليا"),
        CityLocation("Gaziantep", "Turkey", 37.0662, 37.3833, arabicName = "غازي عنتاب"),
        CityLocation("Diyarbakir", "Turkey", 37.9144, 40.2306, arabicName = "ديار بكر"),
        CityLocation("Van", "Turkey", 38.4891, 43.4089, arabicName = "فان"),
        CityLocation("Sanliurfa", "Turkey", 37.1591, 38.7969, arabicName = "شانلي أورفا"),
        CityLocation("Mardin", "Turkey", 37.3212, 40.7245, arabicName = "ماردين"),
        CityLocation("Adana", "Turkey", 37.0000, 35.3213, arabicName = "أضنة"),
        CityLocation("Erzurum", "Turkey", 39.9043, 41.2679, arabicName = "أرضروم"),
        CityLocation("Trabzon", "Turkey", 41.0027, 39.7168, arabicName = "طرابزون"),
        CityLocation("Baku", "Azerbaijan", 40.4093, 49.8671, arabicName = "باكو"),
        CityLocation("Yerevan", "Armenia", 40.1792, 44.4991, arabicName = "يريفان"),
        CityLocation("Tbilisi", "Georgia", 41.7151, 44.8271, arabicName = "تبليسي"),
        CityLocation("Nicosia", "Cyprus", 35.1856, 33.3823, arabicName = "نيقوسيا"),

        // North Africa & Africa
        CityLocation("Cairo", "Egypt", 30.0444, 31.2357, arabicName = "القاهرة"),
        CityLocation("Alexandria", "Egypt", 31.2001, 29.9187, arabicName = "الإسكندرية"),
        CityLocation("Luxor", "Egypt", 25.6872, 32.6396, arabicName = "الأقصر"),
        CityLocation("Sharm El Sheikh", "Egypt", 27.9158, 34.3300, arabicName = "شرم الشيخ"),
        CityLocation("Khartoum", "Sudan", 15.5007, 32.5599, arabicName = "الخرطوم"),
        CityLocation("Tripoli (Libya)", "Libya", 32.8872, 13.1913, arabicName = "طرابلس ليبيا"),
        CityLocation("Benghazi", "Libya", 32.1194, 20.0868, arabicName = "بنغازي"),
        CityLocation("Tunis", "Tunisia", 36.8065, 10.1815, arabicName = "تونس"),
        CityLocation("Algiers", "Algeria", 36.7538, 3.0588, arabicName = "الجزائر"),
        CityLocation("Casablanca", "Morocco", 33.5731, -7.5898, arabicName = "الدار البيضاء"),
        CityLocation("Rabat", "Morocco", 34.0209, -6.8416, arabicName = "الرباط"),
        CityLocation("Addis Ababa", "Ethiopia", 9.0320, 38.7469, arabicName = "أديس أبابا"),
        CityLocation("Nairobi", "Kenya", -1.2921, 36.8219, arabicName = "نيروبي"),
        CityLocation("Lagos", "Nigeria", 6.5244, 3.3792, arabicName = "لاغوس"),
        CityLocation("Johannesburg", "South Africa", -26.2041, 28.0473, arabicName = "جوهانسبرغ"),
        CityLocation("Cape Town", "South Africa", -33.9249, 18.4241, arabicName = "كيب تاون"),

        // Europe
        CityLocation("London", "UK", 51.5074, -0.1278, arabicName = "لندن"),
        CityLocation("Manchester", "UK", 53.4808, -2.2426, arabicName = "مانشستر"),
        CityLocation("Edinburgh", "UK", 55.9533, -3.1883, arabicName = "إدنبرة"),
        CityLocation("Dublin", "Ireland", 53.3498, -6.2603, arabicName = "دبلن"),
        CityLocation("Paris", "France", 48.8566, 2.3522, arabicName = "باريس"),
        CityLocation("Marseille", "France", 43.2965, 5.3698, arabicName = "مرسيليا"),
        CityLocation("Lyon", "France", 45.7640, 4.8357, arabicName = "ليون"),
        CityLocation("Berlin", "Germany", 52.5200, 13.4050, arabicName = "برلين"),
        CityLocation("Munich", "Germany", 48.1351, 11.5820, arabicName = "ميونخ"),
        CityLocation("Frankfurt", "Germany", 50.1109, 8.6821, arabicName = "فرانكفورت"),
        CityLocation("Hamburg", "Germany", 53.5511, 9.9937, arabicName = "هامبورغ"),
        CityLocation("Amsterdam", "Netherlands", 52.3676, 4.9041, arabicName = "أمستردام"),
        CityLocation("Brussels", "Belgium", 50.8503, 4.3517, arabicName = "بروكسل"),
        CityLocation("Zurich", "Switzerland", 47.3769, 8.5417, arabicName = "زيورخ"),
        CityLocation("Geneva", "Switzerland", 46.2044, 6.1432, arabicName = "جنيف"),
        CityLocation("Vienna", "Austria", 48.2082, 16.3738, arabicName = "فيينا"),
        CityLocation("Rome", "Italy", 41.9028, 12.4964, arabicName = "روما"),
        CityLocation("Milan", "Italy", 45.4642, 9.1900, arabicName = "ميلانو"),
        CityLocation("Venice", "Italy", 45.4408, 12.3155, arabicName = "البندقية"),
        CityLocation("Madrid", "Spain", 40.4168, -3.7038, arabicName = "مدريد"),
        CityLocation("Barcelona", "Spain", 41.3874, 2.1686, arabicName = "برشلونة"),
        CityLocation("Lisbon", "Portugal", 38.7223, -9.1393, arabicName = "لشبونة"),
        CityLocation("Athens", "Greece", 37.9838, 23.7275, arabicName = "أثينا"),
        CityLocation("Thessaloniki", "Greece", 40.6401, 22.9444, arabicName = "سالونيك"),
        CityLocation("Sofia", "Bulgaria", 42.6977, 23.3219, arabicName = "صوفيا"),
        CityLocation("Bucharest", "Romania", 44.4268, 26.1025, arabicName = "بوخارست"),
        CityLocation("Budapest", "Hungary", 47.4979, 19.0402, arabicName = "بودابست"),
        CityLocation("Prague", "Czechia", 50.0755, 14.4378, arabicName = "براغ"),
        CityLocation("Warsaw", "Poland", 52.2297, 21.0122, arabicName = "وارسو"),
        CityLocation("Belgrade", "Serbia", 44.7866, 20.4489, arabicName = "بلغراد"),
        CityLocation("Stockholm", "Sweden", 59.3293, 18.0686, arabicName = "ستوكهولم"),
        CityLocation("Oslo", "Norway", 59.9139, 10.7522, arabicName = "أوسلو"),
        CityLocation("Copenhagen", "Denmark", 55.6761, 12.5683, arabicName = "كوبنهاغن"),
        CityLocation("Helsinki", "Finland", 60.1699, 24.9384, arabicName = "هلسنكي"),
        CityLocation("Kyiv", "Ukraine", 50.4501, 30.5234, arabicName = "كييف"),
        CityLocation("Moscow", "Russia", 55.7558, 37.6173, arabicName = "موسكو"),
        CityLocation("Saint Petersburg", "Russia", 59.9311, 30.3609, arabicName = "سانت بطرسبرغ"),

        // Asia & Oceania
        CityLocation("Ashgabat", "Turkmenistan", 37.9601, 58.3261, arabicName = "عشق آباد"),
        CityLocation("Tashkent", "Uzbekistan", 41.2995, 69.2401, arabicName = "طشقند"),
        CityLocation("Almaty", "Kazakhstan", 43.2220, 76.8512, arabicName = "ألماتي"),
        CityLocation("Kabul", "Afghanistan", 34.5553, 69.2075, arabicName = "كابل"),
        CityLocation("Islamabad", "Pakistan", 33.6844, 73.0479, arabicName = "إسلام آباد"),
        CityLocation("Karachi", "Pakistan", 24.8607, 67.0011, arabicName = "كراتشي"),
        CityLocation("Lahore", "Pakistan", 31.5204, 74.3587, arabicName = "لاهور"),
        CityLocation("New Delhi", "India", 28.6139, 77.2090, arabicName = "نيودلهي"),
        CityLocation("Mumbai", "India", 19.0760, 72.8777, arabicName = "مومباي"),
        CityLocation("Bengaluru", "India", 12.9716, 77.5946, arabicName = "بنغالور"),
        CityLocation("Kolkata", "India", 22.5726, 88.3639, arabicName = "كلكتا"),
        CityLocation("Dhaka", "Bangladesh", 23.8103, 90.4125, arabicName = "دكا"),
        CityLocation("Colombo", "Sri Lanka", 6.9271, 79.8612, arabicName = "كولومبو"),
        CityLocation("Kathmandu", "Nepal", 27.7172, 85.3240, arabicName = "كاتماندو"),
        CityLocation("Bangkok", "Thailand", 13.7563, 100.5018, arabicName = "بانكوك"),
        CityLocation("Kuala Lumpur", "Malaysia", 3.1390, 101.6869, arabicName = "كوالالمبور"),
        CityLocation("Singapore", "Singapore", 1.3521, 103.8198, arabicName = "سنغافورة"),
        CityLocation("Jakarta", "Indonesia", -6.2088, 106.8456, arabicName = "جاكرتا"),
        CityLocation("Manila", "Philippines", 14.5995, 120.9842, arabicName = "مانيلا"),
        CityLocation("Hanoi", "Vietnam", 21.0285, 105.8542, arabicName = "هانوي"),
        CityLocation("Beijing", "China", 39.9042, 116.4074, arabicName = "بكين"),
        CityLocation("Shanghai", "China", 31.2304, 121.4737, arabicName = "شنغهاي"),
        CityLocation("Guangzhou", "China", 23.1291, 113.2644, arabicName = "قوانغتشو"),
        CityLocation("Hong Kong", "China", 22.3193, 114.1694, arabicName = "هونغ كونغ"),
        CityLocation("Taipei", "Taiwan", 25.0330, 121.5654, arabicName = "تايبيه"),
        CityLocation("Seoul", "South Korea", 37.5665, 126.9780, arabicName = "سيول"),
        CityLocation("Tokyo", "Japan", 35.6762, 139.6503, arabicName = "طوكيو"),
        CityLocation("Osaka", "Japan", 34.6937, 135.5023, arabicName = "أوساكا"),
        CityLocation("Sydney", "Australia", -33.8688, 151.2093, arabicName = "سيدني"),
        CityLocation("Melbourne", "Australia", -37.8136, 144.9631, arabicName = "ملبورن"),
        CityLocation("Auckland", "New Zealand", -36.8509, 174.7645, arabicName = "أوكلاند"),

        // Americas
        CityLocation("New York", "USA", 40.7128, -74.0060, arabicName = "نيويورك"),
        CityLocation("Washington, D.C.", "USA", 38.9072, -77.0369, arabicName = "واشنطن"),
        CityLocation("Los Angeles", "USA", 34.0522, -118.2437, arabicName = "لوس أنجلوس"),
        CityLocation("Chicago", "USA", 41.8781, -87.6298, arabicName = "شيكاغو"),
        CityLocation("San Francisco", "USA", 37.7749, -122.4194, arabicName = "سان فرانسيسكو"),
        CityLocation("Houston", "USA", 29.7604, -95.3698, arabicName = "هيوستن"),
        CityLocation("Miami", "USA", 25.7617, -80.1918, arabicName = "ميامي"),
        CityLocation("Seattle", "USA", 47.6062, -122.3321, arabicName = "سياتل"),
        CityLocation("Toronto", "Canada", 43.6532, -79.3832, arabicName = "تورونتو"),
        CityLocation("Montreal", "Canada", 45.5017, -73.5673, arabicName = "مونتريال"),
        CityLocation("Vancouver", "Canada", 49.2827, -123.1207, arabicName = "فانكوفر"),
        CityLocation("Mexico City", "Mexico", 19.4326, -99.1332, arabicName = "مكسيكو سيتي"),
        CityLocation("Sao Paulo", "Brazil", -23.5505, -46.6333, arabicName = "ساو باولو"),
        CityLocation("Rio de Janeiro", "Brazil", -22.9068, -43.1729, arabicName = "ريو دي جانيرو"),
        CityLocation("Buenos Aires", "Argentina", -34.6037, -58.3816, arabicName = "بوينس آيرس"),
        CityLocation("Santiago", "Chile", -33.4489, -70.6693, arabicName = "سانتياغو"),
        CityLocation("Bogota", "Colombia", 4.7110, -74.0721, arabicName = "بوغوتا"),
        CityLocation("Lima", "Peru", -12.0464, -77.0428, arabicName = "ليما")
    )

    val famousPeaks: List<CityLocation> = listOf(
        // Iraq & Zagros / Regional Peaks
        CityLocation("Cheekha Dar", "Iraq", 36.7764, 44.9189, elevationMeters = 3611, isPeak = true, arabicName = "قمة شيخا دار"),
        CityLocation("Mt. Halgurd", "Iraq", 36.7317, 44.8639, elevationMeters = 3607, isPeak = true, arabicName = "جبل هلكورد"),
        CityLocation("Mt. Korek", "Iraq", 36.5881, 44.4606, elevationMeters = 2127, isPeak = true, arabicName = "جبل كورك"),
        CityLocation("Mt. Piramagrun", "Iraq", 35.7647, 45.2392, elevationMeters = 2611, isPeak = true, arabicName = "جبل بيره مكرون"),
        CityLocation("Mt. Sinjar", "Iraq", 36.3736, 41.8711, elevationMeters = 1463, isPeak = true, arabicName = "جبل سنجار"),
        CityLocation("Mt. Safeen", "Iraq", 36.3700, 44.3650, elevationMeters = 1975, isPeak = true, arabicName = "جبل سفين"),
        CityLocation("Mt. Damavand", "Iran", 35.9519, 52.1094, elevationMeters = 5609, isPeak = true, arabicName = "جبل دماوند"),
        CityLocation("Mt. Sabalan", "Iran", 38.2667, 47.8367, elevationMeters = 4811, isPeak = true, arabicName = "جبل سبلان"),
        CityLocation("Mt. Dena", "Iran", 30.9497, 51.4369, elevationMeters = 4409, isPeak = true, arabicName = "جبل دنا"),
        CityLocation("Mt. Ararat", "Turkey", 39.7024, 44.2991, elevationMeters = 5137, isPeak = true, arabicName = "جبل أرارات"),
        CityLocation("Mt. Cilo", "Turkey", 37.4864, 44.0053, elevationMeters = 4135, isPeak = true, arabicName = "جبل جيلو"),
        CityLocation("Mt. Suphan", "Turkey", 38.9317, 42.8342, elevationMeters = 4058, isPeak = true, arabicName = "جبل سبحان"),
        CityLocation("Mt. Hermon", "Levant", 33.4162, 35.8570, elevationMeters = 2814, isPeak = true, arabicName = "جبل الشيخ"),
        CityLocation("Qurnat as-Sawda", "Lebanon", 34.3003, 36.1144, elevationMeters = 3088, isPeak = true, arabicName = "القرنة السوداء"),
        CityLocation("Jabal Umm ad Dami", "Jordan", 29.3083, 35.4292, elevationMeters = 1854, isPeak = true, arabicName = "جبل أم الدامي"),
        CityLocation("Mt. Sinai", "Egypt", 28.5392, 33.9750, elevationMeters = 2285, isPeak = true, arabicName = "جبل موسى"),
        CityLocation("Jabal al-Lawz", "Saudi Arabia", 28.6542, 35.3053, elevationMeters = 2580, isPeak = true, arabicName = "جبل اللوز"),
        CityLocation("Jabal Sawda", "Saudi Arabia", 18.2669, 42.3694, elevationMeters = 3015, isPeak = true, arabicName = "جبل السودة"),
        CityLocation("Jebel Shams", "Oman", 23.2375, 57.2639, elevationMeters = 3009, isPeak = true, arabicName = "جبل شمس"),
        CityLocation("Jebel Jais", "UAE", 25.9539, 56.1842, elevationMeters = 1934, isPeak = true, arabicName = "جبل جيس"),
        // Iconic World Summits
        CityLocation("Mt. Everest", "Nepal", 27.9881, 86.9250, elevationMeters = 8849, isPeak = true, arabicName = "جبل إفرست"),
        CityLocation("K2", "Pakistan", 35.8808, 76.5155, elevationMeters = 8611, isPeak = true, arabicName = "قمة K2"),
        CityLocation("Mt. Elbrus", "Russia", 43.3499, 42.4453, elevationMeters = 5642, isPeak = true, arabicName = "جبل إلبروس"),
        CityLocation("Mont Blanc", "France/Italy", 45.8326, 6.8652, elevationMeters = 4808, isPeak = true, arabicName = "مون بلان"),
        CityLocation("Mt. Kilimanjaro", "Tanzania", -3.0674, 37.3556, elevationMeters = 5895, isPeak = true, arabicName = "جبل كليمنجارو"),
        CityLocation("Mt. Fuji", "Japan", 35.3606, 138.7274, elevationMeters = 3776, isPeak = true, arabicName = "جبل فوجي"),
        CityLocation("Matterhorn", "Switzerland", 45.9766, 7.6586, elevationMeters = 4478, isPeak = true, arabicName = "ماترهورن")
    )

    val famousLandmarks: List<CityLocation> = listOf(
        // Iraq & Mesopotamia Heritage & Landmarks
        CityLocation("Babylon Ruins", "Iraq", 32.5363, 44.4208, arabicName = "بابل الأثرية", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Ziggurat of Ur", "Iraq", 30.9628, 46.1031, arabicName = "زقورة أور", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Malwiya Minaret", "Iraq", 34.2058, 43.8797, arabicName = "ملوية سامراء", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Chibayish Marshes", "Iraq", 30.9711, 47.0014, arabicName = "أهوار الجبايش", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Erbil Citadel", "Iraq", 36.1912, 44.0091, arabicName = "قلعة أربيل", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Taq Kasra", "Iraq", 33.0938, 44.5806, arabicName = "طاق كسرى", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Hatra Ruins", "Iraq", 35.5878, 42.7186, arabicName = "مدينة الحضر", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Mosul Dam", "Iraq", 36.6303, 42.8231, arabicName = "سد الموصل", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Haditha Dam", "Iraq", 34.2072, 42.3556, arabicName = "سد حديثة", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Lake Habbaniyah", "Iraq", 33.2750, 43.4750, arabicName = "بحيرة الحبانية", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        // Middle East & World Iconic Landmarks
        CityLocation("Al-Aqsa Mosque", "Palestine", 31.7761, 35.2358, arabicName = "المسجد الأقصى", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Petra", "Jordan", 30.3285, 35.4444, arabicName = "البتراء", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Pyramids of Giza", "Egypt", 29.9792, 31.1342, arabicName = "أهرامات الجيزة", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Burj Khalifa", "UAE", 25.1972, 55.2744, elevationMeters = 828, arabicName = "برج خليفة", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Baalbek", "Lebanon", 34.0069, 36.2039, arabicName = "بعلبك", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Hagia Sophia", "Turkey", 41.0086, 28.9802, arabicName = "آيا صوفيا", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Persepolis", "Iran", 29.9352, 52.8916, arabicName = "تخت جمشيد", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("AlUla Hegra", "Saudi Arabia", 26.7917, 37.9531, arabicName = "مدائن صالح", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Eiffel Tower", "France", 48.8584, 2.2945, elevationMeters = 330, arabicName = "برج إيفل", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Colosseum", "Italy", 41.8902, 12.4922, arabicName = "الكولوسيوم", category = com.arballcompass.model.PlaceCategory.LANDMARK),
        CityLocation("Taj Mahal", "India", 27.1751, 78.0421, arabicName = "تاج محل", category = com.arballcompass.model.PlaceCategory.LANDMARK)
    )

    val majorAirports: List<CityLocation> = listOf(
        // Iraq International Airports
        CityLocation("Baghdad Intl (BGW)", "Iraq", 33.2625, 44.2346, arabicName = "مطار بغداد BGW", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Basra Intl (BSR)", "Iraq", 30.5491, 47.6621, arabicName = "مطار البصرة BSR", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Erbil Intl (EBL)", "Iraq", 36.2376, 43.9632, arabicName = "مطار أربيل EBL", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Najaf Intl (NJF)", "Iraq", 31.9897, 44.4042, arabicName = "مطار النجف NJF", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Sulaymaniyah (ISU)", "Iraq", 35.5608, 45.3147, arabicName = "مطار السليمانية ISU", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Kirkuk Intl (KIK)", "Iraq", 35.4695, 44.3489, arabicName = "مطار كركوك KIK", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Mosul Airport (OSM)", "Iraq", 36.3058, 43.1474, arabicName = "مطار الموصل OSM", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        // Regional & Global Major Hubs
        CityLocation("Kuwait Intl (KWI)", "Kuwait", 29.2266, 47.9689, arabicName = "مطار الكويت KWI", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Queen Alia (AMM)", "Jordan", 31.7226, 35.9932, arabicName = "مطار الملكة علياء AMM", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Dubai Intl (DXB)", "UAE", 25.2532, 55.3657, arabicName = "مطار دبي DXB", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Hamad Intl (DOH)", "Qatar", 25.2731, 51.6081, arabicName = "مطار حمد DOH", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("King Khalid (RUH)", "Saudi Arabia", 24.9576, 46.6988, arabicName = "مطار الرياض RUH", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("King Abdulaziz (JED)", "Saudi Arabia", 21.6796, 39.1565, arabicName = "مطار جدة JED", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Istanbul Intl (IST)", "Turkey", 41.2753, 28.7519, arabicName = "مطار إسطنبول IST", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Imam Khomeini (IKA)", "Iran", 35.4161, 51.1522, arabicName = "مطار طهران IKA", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Beirut Intl (BEY)", "Lebanon", 33.8209, 35.4884, arabicName = "مطار بيروت BEY", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("Cairo Intl (CAI)", "Egypt", 30.1219, 31.4056, arabicName = "مطار القاهرة CAI", category = com.arballcompass.model.PlaceCategory.AIRPORT),
        CityLocation("London Heathrow (LHR)", "UK", 51.4700, -0.4543, arabicName = "مطار هيثرو LHR", category = com.arballcompass.model.PlaceCategory.AIRPORT)
    )

    val majorRiversAndLakes: List<CityLocation> = listOf(
        // Iraq & Regional Rivers, Lakes & Marshes
        CityLocation("Tigris River", "Iraq", 33.3400, 44.3400, arabicName = "نهر دجلة", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Euphrates River", "Iraq", 33.3600, 43.7600, arabicName = "نهر الفرات", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Shatt al-Arab", "Iraq", 30.5200, 47.8400, arabicName = "شط العرب", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Diyala River", "Iraq", 33.7400, 44.6300, arabicName = "نهر ديالى", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Great Zab River", "Iraq", 36.2600, 43.6500, arabicName = "نهر الزاب الكبير", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Little Zab River", "Iraq", 35.7500, 44.1400, arabicName = "نهر الزاب الصغير", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Lake Tharthar", "Iraq", 34.0000, 43.2500, arabicName = "بحيرة الثرثار", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Lake Razaza", "Iraq", 32.7300, 43.6600, arabicName = "بحيرة الرزازة", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Lake Dukan", "Iraq", 36.0200, 44.9700, arabicName = "بحيرة دوكان", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Lake Darbandikhan", "Iraq", 35.1200, 45.7500, arabicName = "بحيرة دربندخان", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Lake Hamrin", "Iraq", 34.1800, 45.0600, arabicName = "بحيرة حمرين", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Lake Sawa", "Iraq", 31.3144, 45.0064, arabicName = "بحيرة ساوة", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Hawizeh Marshes", "Iraq", 31.6200, 47.6200, arabicName = "هور الحويزة", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Hammar Marshes", "Iraq", 30.8000, 46.9500, arabicName = "هور الحمار", category = com.arballcompass.model.PlaceCategory.WATER),
        // Middle East & Global Iconic Waters
        CityLocation("Arabian Gulf", "Middle East", 27.5000, 51.0000, arabicName = "الخليج العربي", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Lake Van", "Turkey", 38.6300, 42.9000, arabicName = "بحيرة وان", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Lake Urmia", "Iran", 37.7000, 45.3200, arabicName = "بحيرة أرومية", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Dead Sea", "Jordan/Palestine", 31.5590, 35.4732, arabicName = "البحر الميت", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Sea of Galilee", "Levant", 32.8231, 35.5831, arabicName = "بحيرة طبريا", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Caspian Sea", "Eurasia", 41.6700, 50.6700, arabicName = "بحر قزوين", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Red Sea", "Middle East", 22.0000, 38.0000, arabicName = "البحر الأحمر", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Nile River", "Egypt", 30.0500, 31.2200, arabicName = "نهر النيل", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Danube River", "Europe", 47.4979, 19.0402, arabicName = "نهر الدانوب", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Rhine River", "Europe", 50.9375, 6.9603, arabicName = "نهر الراين", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Lake Geneva", "Switzerland", 46.4312, 6.5333, arabicName = "بحيرة جنيف", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Lake Baikal", "Russia", 53.5587, 108.1650, arabicName = "بحيرة بايكال", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Lake Victoria", "East Africa", -1.0000, 33.0000, arabicName = "بحيرة فيكتوريا", category = com.arballcompass.model.PlaceCategory.WATER),
        CityLocation("Amazon River", "South America", -3.1190, -60.0217, arabicName = "نهر الأمازون", category = com.arballcompass.model.PlaceCategory.WATER)
    )

    val majorForestsAndNature: List<CityLocation> = listOf(
        // Iraq & Regional Forests, Waterfalls & Nature Reserves
        CityLocation("Mosul Forest", "Iraq", 36.3820, 43.1320, arabicName = "غابات الموصل", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Zawita Pine Forest", "Iraq", 36.9061, 43.1444, arabicName = "غابات زاويته", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Barzan Nature Reserve", "Iraq", 36.9219, 44.0419, arabicName = "محمية بارزان الطبيعية", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Halgurd-Sakran Park", "Iraq", 36.6800, 44.8400, arabicName = "متنزه هلكورد سكران", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Gali Ali Beg Waterfall", "Iraq", 36.6331, 44.4425, arabicName = "شلال كلي علي بك", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Bekhal Waterfall", "Iraq", 36.6175, 44.4944, arabicName = "شلال بيخال", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Ahmed Awa Waterfall", "Iraq", 35.3081, 46.0772, arabicName = "شلال أحمد آوى", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Qara Dagh Forest", "Iraq", 35.3100, 45.3900, arabicName = "غابات قره داغ", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Zawraa Park Baghdad", "Iraq", 33.3125, 44.3768, arabicName = "متنزه الزوراء", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Al-Nukhaib Oasis", "Iraq", 32.0369, 42.2572, arabicName = "واحة النخيب", category = com.arballcompass.model.PlaceCategory.NATURE),
        // Middle East & World Iconic Forests & Natural Wonders
        CityLocation("Ajloun Forest Reserve", "Jordan", 32.3764, 35.7647, arabicName = "محمية غابات عجلون", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Wadi Rum Desert", "Jordan", 29.5765, 35.4194, arabicName = "صحراء وادي رم", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Al-Shouf Cedar Forest", "Lebanon", 33.6939, 35.7019, arabicName = "محمية أرز الشوف", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Golestan Forest", "Iran", 37.3900, 55.9800, arabicName = "غابات كلستان", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Black Forest", "Germany", 48.3000, 8.1500, arabicName = "الغابة السوداء", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Amazon Rainforest", "Brazil", -3.4653, -62.2159, arabicName = "غابات الأمازون", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Yellowstone Park", "USA", 44.4280, -110.5885, arabicName = "متنزه يلوستون", category = com.arballcompass.model.PlaceCategory.NATURE),
        CityLocation("Serengeti National Park", "Tanzania", -2.3333, 34.8333, arabicName = "متنزه سيرينغيتي", category = com.arballcompass.model.PlaceCategory.NATURE)
    )

    // Common alternate spellings / aliases (English + Arabic) -> canonical city name
    private val aliases = mapOf(
        "mecca" to "Makkah",
        "medina" to "Madinah",
        "al-quds" to "Jerusalem",
        "al quds" to "Jerusalem",
        "basrah" to "Basra",
        "arbil" to "Erbil",
        "irbil" to "Erbil",
        "sulaimaniyah" to "Sulaymaniyah",
        "dohuk" to "Duhok",
        "hilla" to "Hillah",
        "al-hillah" to "Hillah",
        "nasiriya" to "Nasiriyah",
        "diwaniya" to "Diwaniyah",
        "amara" to "Amarah",
        "samawa" to "Samawah",
        "baquba" to "Baqubah",
        "kuwait" to "Kuwait City",
        "delhi" to "New Delhi",
        "nyc" to "New York",
        "la" to "Los Angeles",
        "sf" to "San Francisco",
        "dc" to "Washington, D.C.",
        "bgw" to "Baghdad Intl (BGW)",
        "njf" to "Najaf Intl (NJF)",
        "ebl" to "Erbil Intl (EBL)",
        "bsr" to "Basra Intl (BSR)",
        "dxb" to "Dubai Intl (DXB)",
        "دجلة" to "Tigris River",
        "الفرات" to "Euphrates River",
        "مكة" to "Makkah",
        "مكه" to "Makkah",
        "المدينة" to "Madinah",
        "المدينه" to "Madinah",
        "بغداد" to "Baghdad",
        "البصره" to "Basra",
        "اربيل" to "Erbil",
        "عمان" to "Amman",
        "بابل" to "Babylon Ruins",
        "اور" to "Ziggurat of Ur"
    )

    private val allSearchablePlaces: List<CityLocation>
        get() = cities + famousPeaks + famousLandmarks + majorAirports + majorRiversAndLakes + majorForestsAndNature

    /**
     * Instant offline autocomplete suggestions supporting both English and Arabic queries.
     */
    fun searchOffline(query: String, limit: Int = 8): List<CityLocation> {
        val raw = query.trim()
        val q = raw.lowercase(Locale.US)
        if (q.isEmpty()) return emptyList()
        val aliasTarget = (aliases[q] ?: aliases[raw])?.lowercase(Locale.US)

        return allSearchablePlaces.filter { city ->
            val nameLower = city.name.lowercase(Locale.US)
            val countryLower = city.country.lowercase(Locale.US)
            nameLower.contains(q) ||
                countryLower.contains(q) ||
                city.arabicName.contains(raw) ||
                PlaceLocalization.matchesAnyLocalizedName(city.name, raw) ||
                (aliasTarget != null && nameLower == aliasTarget)
        }.sortedWith(
            compareByDescending<CityLocation> {
                val n = it.name.lowercase(Locale.US)
                n == q || it.arabicName == raw || (aliasTarget != null && n == aliasTarget)
            }.thenByDescending {
                it.name.lowercase(Locale.US).startsWith(q) || it.arabicName.startsWith(raw)
            }.thenBy { it.name }
        ).take(limit)
    }

    /**
     * Resolves a city or peak name offline first (English or Arabic), and if not found locally,
     * falls back to Android Geocoder so any city worldwide can be added.
     */
    @Suppress("DEPRECATION")
    fun resolveCity(context: Context, rawName: String): CityLocation? {
        val cleaned = rawName.trim()
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase(Locale.US)

        (aliases[lower] ?: aliases[cleaned])?.let { canonical ->
            allSearchablePlaces.firstOrNull { it.name.equals(canonical, ignoreCase = true) }?.let { return it }
        }

        allSearchablePlaces.firstOrNull {
            it.name.equals(cleaned, ignoreCase = true) || it.arabicName == cleaned
        }?.let { return it }

        allSearchablePlaces.firstOrNull {
            it.name.lowercase(Locale.US).startsWith(lower) || it.arabicName.startsWith(cleaned)
        }?.let { return it }

        // Fallback to Android Geocoder, then OpenStreetMap Nominatim for any village/street worldwide
        val hasArabic = cleaned.any { it in '\u0600'..'\u06FF' }
        val geocoded = runCatching {
            if (!Geocoder.isPresent()) return@runCatching null
            val geocoder = Geocoder(context, if (hasArabic) Locale("ar") else Locale.ENGLISH)
            val results = geocoder.getFromLocationName(cleaned, 1)
            val addr = results?.firstOrNull() ?: return@runCatching null
            val resolvedName = addr.locality
                ?: addr.adminArea
                ?: addr.featureName
                ?: cleaned.replaceFirstChar { it.uppercase(Locale.US) }
            CityLocation(
                name = resolvedName,
                country = addr.countryName ?: "",
                latitude = addr.latitude,
                longitude = addr.longitude,
                arabicName = if (hasArabic) resolvedName else ""
            )
        }.getOrNull()

        if (geocoded != null) return geocoded

        val langPref = if (hasArabic) com.arballcompass.model.CityNameLanguage.ARABIC else com.arballcompass.model.CityNameLanguage.ENGLISH
        return OnlinePlaceSearch.searchOnline(cleaned, preferredLanguage = langPref, limit = 1)
            .getOrNull()
            ?.firstOrNull()
            ?.toCityLocation()
    }
}

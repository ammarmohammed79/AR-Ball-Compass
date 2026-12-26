package com.arballcompass.geo

import android.content.Context
import android.location.Geocoder
import com.arballcompass.model.CityLocation
import java.util.Locale

/**
 * Curated offline database of major cities across Iraq, the Middle East, Europe, Asia,
 * Africa, the Americas, and Oceania — with optional Android Geocoder lookup fallback
 * so users can track any city worldwide by typing its name.
 */
object WorldCitiesDatabase {

    val cities: List<CityLocation> = listOf(
        // Iraq (comprehensive coverage)
        CityLocation("Baghdad", "Iraq", 33.3152, 44.3661),
        CityLocation("Basra", "Iraq", 30.5085, 47.7804),
        CityLocation("Mosul", "Iraq", 36.3489, 43.1577),
        CityLocation("Erbil", "Iraq", 36.1911, 44.0092),
        CityLocation("Sulaymaniyah", "Iraq", 35.5650, 45.4329),
        CityLocation("Kirkuk", "Iraq", 35.4681, 44.3922),
        CityLocation("Najaf", "Iraq", 32.0000, 44.3360),
        CityLocation("Karbala", "Iraq", 32.6160, 44.0249),
        CityLocation("Nasiriyah", "Iraq", 31.0439, 46.2573),
        CityLocation("Hillah", "Iraq", 32.4723, 44.4211),
        CityLocation("Ramadi", "Iraq", 33.4258, 43.2992),
        CityLocation("Fallujah", "Iraq", 33.3491, 43.7860),
        CityLocation("Tikrit", "Iraq", 34.6158, 43.6786),
        CityLocation("Samarra", "Iraq", 34.1959, 43.8857),
        CityLocation("Duhok", "Iraq", 36.8669, 42.9503),
        CityLocation("Zakho", "Iraq", 37.1487, 42.6859),
        CityLocation("Kut", "Iraq", 32.5128, 45.8182),
        CityLocation("Amarah", "Iraq", 31.8359, 47.1448),
        CityLocation("Diwaniyah", "Iraq", 31.9929, 44.9255),
        CityLocation("Samawah", "Iraq", 31.3320, 45.2944),
        CityLocation("Baqubah", "Iraq", 33.7481, 44.6436),
        CityLocation("Halabja", "Iraq", 35.1778, 45.9861),
        CityLocation("Sinjar", "Iraq", 36.3209, 41.8754),
        CityLocation("Rutba", "Iraq", 33.0381, 40.2848),
        CityLocation("Qaim", "Iraq", 34.3908, 41.0725),
        CityLocation("Haditha", "Iraq", 34.1397, 42.3781),
        CityLocation("Fao", "Iraq", 29.9742, 48.4731),
        CityLocation("Kufa", "Iraq", 32.0297, 44.4006),
        CityLocation("Zubayr", "Iraq", 30.3921, 47.7018),
        CityLocation("Shatrah", "Iraq", 31.4091, 46.1728),
        CityLocation("Suq al-Shuyukh", "Iraq", 30.8920, 46.4633),
        CityLocation("Afak", "Iraq", 32.0643, 45.2474),
        CityLocation("Balad", "Iraq", 34.0149, 44.1457),
        CityLocation("Tuz Khurmatu", "Iraq", 34.8881, 44.6326),
        CityLocation("Kalar", "Iraq", 34.6289, 45.3219),
        CityLocation("Ranya", "Iraq", 36.2551, 44.8824),
        CityLocation("Soran", "Iraq", 36.6532, 44.5441),
        CityLocation("Akre", "Iraq", 36.7414, 43.8933),
        CityLocation("Amedi", "Iraq", 37.0925, 43.4877),
        CityLocation("Shaqlawa", "Iraq", 36.4044, 44.3256),
        CityLocation("Hit", "Iraq", 33.6366, 42.8277),
        CityLocation("Anah", "Iraq", 34.3686, 41.9819),
        CityLocation("Khanaqin", "Iraq", 34.3482, 45.3907),
        CityLocation("Badra", "Iraq", 33.1167, 45.9333),
        CityLocation("Tal Afar", "Iraq", 36.3791, 42.4481),
        CityLocation("Chamchamal", "Iraq", 35.5336, 44.8343),
        CityLocation("Koya", "Iraq", 36.0829, 44.6287),
        CityLocation("Umm Qasr", "Iraq", 30.0362, 47.9195),

        // Middle East & Arabian Peninsula
        CityLocation("Kuwait City", "Kuwait", 29.3759, 47.9774),
        CityLocation("Amman", "Jordan", 31.9454, 35.9284),
        CityLocation("Aqaba", "Jordan", 29.5321, 35.0063),
        CityLocation("Irbid", "Jordan", 32.5568, 35.8469),
        CityLocation("Damascus", "Syria", 33.5138, 36.2765),
        CityLocation("Aleppo", "Syria", 36.2021, 37.1343),
        CityLocation("Homs", "Syria", 34.7324, 36.7137),
        CityLocation("Latakia", "Syria", 35.5317, 35.7918),
        CityLocation("Deir ez-Zor", "Syria", 35.3359, 40.1408),
        CityLocation("Beirut", "Lebanon", 33.8938, 35.5018),
        CityLocation("Tripoli", "Lebanon", 34.4367, 35.8497),
        CityLocation("Jerusalem", "Palestine", 31.7683, 35.2137),
        CityLocation("Gaza", "Palestine", 31.5017, 34.4668),
        CityLocation("Riyadh", "Saudi Arabia", 24.7136, 46.6753),
        CityLocation("Makkah", "Saudi Arabia", 21.4225, 39.8262),
        CityLocation("Madinah", "Saudi Arabia", 24.4672, 39.6111),
        CityLocation("Jeddah", "Saudi Arabia", 21.4858, 39.1925),
        CityLocation("Dammam", "Saudi Arabia", 26.4207, 50.0888),
        CityLocation("Tabuk", "Saudi Arabia", 28.3835, 36.5662),
        CityLocation("Hail", "Saudi Arabia", 27.5114, 41.7208),
        CityLocation("Arar", "Saudi Arabia", 30.9753, 41.0381),
        CityLocation("Abha", "Saudi Arabia", 18.2164, 42.5053),
        CityLocation("Doha", "Qatar", 25.2854, 51.5310),
        CityLocation("Manama", "Bahrain", 26.2285, 50.5860),
        CityLocation("Dubai", "UAE", 25.2048, 55.2708),
        CityLocation("Abu Dhabi", "UAE", 24.4539, 54.3773),
        CityLocation("Sharjah", "UAE", 25.3463, 55.4209),
        CityLocation("Muscat", "Oman", 23.5880, 58.3829),
        CityLocation("Salalah", "Oman", 17.0151, 54.0924),
        CityLocation("Sanaa", "Yemen", 15.3694, 44.1910),
        CityLocation("Aden", "Yemen", 12.7855, 45.0187),

        // Iran
        CityLocation("Tehran", "Iran", 35.6892, 51.3890),
        CityLocation("Kermanshah", "Iran", 34.3142, 47.0650),
        CityLocation("Ahvaz", "Iran", 31.3183, 48.6706),
        CityLocation("Ilam", "Iran", 33.6374, 46.4227),
        CityLocation("Sanandaj", "Iran", 35.3219, 46.9862),
        CityLocation("Hamadan", "Iran", 34.7989, 48.5150),
        CityLocation("Tabriz", "Iran", 38.0962, 46.2738),
        CityLocation("Urmia", "Iran", 37.5527, 45.0761),
        CityLocation("Isfahan", "Iran", 32.6546, 51.6680),
        CityLocation("Shiraz", "Iran", 29.5918, 52.5837),
        CityLocation("Mashhad", "Iran", 36.2605, 59.6168),
        CityLocation("Qom", "Iran", 34.6416, 50.8746),
        CityLocation("Abadan", "Iran", 30.3392, 48.3043),
        CityLocation("Bandar Abbas", "Iran", 27.1832, 56.2666),

        // Turkey & Caucasus
        CityLocation("Istanbul", "Turkey", 41.0082, 28.9784),
        CityLocation("Ankara", "Turkey", 39.9334, 32.8597),
        CityLocation("Izmir", "Turkey", 38.4237, 27.1428),
        CityLocation("Antalya", "Turkey", 36.8969, 30.7133),
        CityLocation("Gaziantep", "Turkey", 37.0662, 37.3833),
        CityLocation("Diyarbakir", "Turkey", 37.9144, 40.2306),
        CityLocation("Van", "Turkey", 38.4891, 43.4089),
        CityLocation("Sanliurfa", "Turkey", 37.1591, 38.7969),
        CityLocation("Mardin", "Turkey", 37.3212, 40.7245),
        CityLocation("Adana", "Turkey", 37.0000, 35.3213),
        CityLocation("Erzurum", "Turkey", 39.9043, 41.2679),
        CityLocation("Trabzon", "Turkey", 41.0027, 39.7168),
        CityLocation("Baku", "Azerbaijan", 40.4093, 49.8671),
        CityLocation("Yerevan", "Armenia", 40.1792, 44.4991),
        CityLocation("Tbilisi", "Georgia", 41.7151, 44.8271),
        CityLocation("Nicosia", "Cyprus", 35.1856, 33.3823),

        // North Africa & Africa
        CityLocation("Cairo", "Egypt", 30.0444, 31.2357),
        CityLocation("Alexandria", "Egypt", 31.2001, 29.9187),
        CityLocation("Luxor", "Egypt", 25.6872, 32.6396),
        CityLocation("Sharm El Sheikh", "Egypt", 27.9158, 34.3300),
        CityLocation("Khartoum", "Sudan", 15.5007, 32.5599),
        CityLocation("Tripoli (Libya)", "Libya", 32.8872, 13.1913),
        CityLocation("Benghazi", "Libya", 32.1194, 20.0868),
        CityLocation("Tunis", "Tunisia", 36.8065, 10.1815),
        CityLocation("Algiers", "Algeria", 36.7538, 3.0588),
        CityLocation("Casablanca", "Morocco", 33.5731, -7.5898),
        CityLocation("Rabat", "Morocco", 34.0209, -6.8416),
        CityLocation("Addis Ababa", "Ethiopia", 9.0320, 38.7469),
        CityLocation("Nairobi", "Kenya", -1.2921, 36.8219),
        CityLocation("Lagos", "Nigeria", 6.5244, 3.3792),
        CityLocation("Johannesburg", "South Africa", -26.2041, 28.0473),
        CityLocation("Cape Town", "South Africa", -33.9249, 18.4241),

        // Europe
        CityLocation("London", "UK", 51.5074, -0.1278),
        CityLocation("Manchester", "UK", 53.4808, -2.2426),
        CityLocation("Edinburgh", "UK", 55.9533, -3.1883),
        CityLocation("Dublin", "Ireland", 53.3498, -6.2603),
        CityLocation("Paris", "France", 48.8566, 2.3522),
        CityLocation("Marseille", "France", 43.2965, 5.3698),
        CityLocation("Lyon", "France", 45.7640, 4.8357),
        CityLocation("Berlin", "Germany", 52.5200, 13.4050),
        CityLocation("Munich", "Germany", 48.1351, 11.5820),
        CityLocation("Frankfurt", "Germany", 50.1109, 8.6821),
        CityLocation("Hamburg", "Germany", 53.5511, 9.9937),
        CityLocation("Amsterdam", "Netherlands", 52.3676, 4.9041),
        CityLocation("Brussels", "Belgium", 50.8503, 4.3517),
        CityLocation("Zurich", "Switzerland", 47.3769, 8.5417),
        CityLocation("Geneva", "Switzerland", 46.2044, 6.1432),
        CityLocation("Vienna", "Austria", 48.2082, 16.3738),
        CityLocation("Rome", "Italy", 41.9028, 12.4964),
        CityLocation("Milan", "Italy", 45.4642, 9.1900),
        CityLocation("Venice", "Italy", 45.4408, 12.3155),
        CityLocation("Madrid", "Spain", 40.4168, -3.7038),
        CityLocation("Barcelona", "Spain", 41.3874, 2.1686),
        CityLocation("Lisbon", "Portugal", 38.7223, -9.1393),
        CityLocation("Athens", "Greece", 37.9838, 23.7275),
        CityLocation("Thessaloniki", "Greece", 40.6401, 22.9444),
        CityLocation("Sofia", "Bulgaria", 42.6977, 23.3219),
        CityLocation("Bucharest", "Romania", 44.4268, 26.1025),
        CityLocation("Budapest", "Hungary", 47.4979, 19.0402),
        CityLocation("Prague", "Czechia", 50.0755, 14.4378),
        CityLocation("Warsaw", "Poland", 52.2297, 21.0122),
        CityLocation("Belgrade", "Serbia", 44.7866, 20.4489),
        CityLocation("Stockholm", "Sweden", 59.3293, 18.0686),
        CityLocation("Oslo", "Norway", 59.9139, 10.7522),
        CityLocation("Copenhagen", "Denmark", 55.6761, 12.5683),
        CityLocation("Helsinki", "Finland", 60.1699, 24.9384),
        CityLocation("Kyiv", "Ukraine", 50.4501, 30.5234),
        CityLocation("Moscow", "Russia", 55.7558, 37.6173),
        CityLocation("Saint Petersburg", "Russia", 59.9311, 30.3609),

        // Asia & Oceania
        CityLocation("Ashgabat", "Turkmenistan", 37.9601, 58.3261),
        CityLocation("Tashkent", "Uzbekistan", 41.2995, 69.2401),
        CityLocation("Almaty", "Kazakhstan", 43.2220, 76.8512),
        CityLocation("Kabul", "Afghanistan", 34.5553, 69.2075),
        CityLocation("Islamabad", "Pakistan", 33.6844, 73.0479),
        CityLocation("Karachi", "Pakistan", 24.8607, 67.0011),
        CityLocation("Lahore", "Pakistan", 31.5204, 74.3587),
        CityLocation("New Delhi", "India", 28.6139, 77.2090),
        CityLocation("Mumbai", "India", 19.0760, 72.8777),
        CityLocation("Bengaluru", "India", 12.9716, 77.5946),
        CityLocation("Kolkata", "India", 22.5726, 88.3639),
        CityLocation("Dhaka", "Bangladesh", 23.8103, 90.4125),
        CityLocation("Colombo", "Sri Lanka", 6.9271, 79.8612),
        CityLocation("Kathmandu", "Nepal", 27.7172, 85.3240),
        CityLocation("Bangkok", "Thailand", 13.7563, 100.5018),
        CityLocation("Kuala Lumpur", "Malaysia", 3.1390, 101.6869),
        CityLocation("Singapore", "Singapore", 1.3521, 103.8198),
        CityLocation("Jakarta", "Indonesia", -6.2088, 106.8456),
        CityLocation("Manila", "Philippines", 14.5995, 120.9842),
        CityLocation("Hanoi", "Vietnam", 21.0285, 105.8542),
        CityLocation("Beijing", "China", 39.9042, 116.4074),
        CityLocation("Shanghai", "China", 31.2304, 121.4737),
        CityLocation("Guangzhou", "China", 23.1291, 113.2644),
        CityLocation("Hong Kong", "China", 22.3193, 114.1694),
        CityLocation("Taipei", "Taiwan", 25.0330, 121.5654),
        CityLocation("Seoul", "South Korea", 37.5665, 126.9780),
        CityLocation("Tokyo", "Japan", 35.6762, 139.6503),
        CityLocation("Osaka", "Japan", 34.6937, 135.5023),
        CityLocation("Sydney", "Australia", -33.8688, 151.2093),
        CityLocation("Melbourne", "Australia", -37.8136, 144.9631),
        CityLocation("Auckland", "New Zealand", -36.8509, 174.7645),

        // Americas
        CityLocation("New York", "USA", 40.7128, -74.0060),
        CityLocation("Washington, D.C.", "USA", 38.9072, -77.0369),
        CityLocation("Los Angeles", "USA", 34.0522, -118.2437),
        CityLocation("Chicago", "USA", 41.8781, -87.6298),
        CityLocation("San Francisco", "USA", 37.7749, -122.4194),
        CityLocation("Houston", "USA", 29.7604, -95.3698),
        CityLocation("Miami", "USA", 25.7617, -80.1918),
        CityLocation("Seattle", "USA", 47.6062, -122.3321),
        CityLocation("Toronto", "Canada", 43.6532, -79.3832),
        CityLocation("Montreal", "Canada", 45.5017, -73.5673),
        CityLocation("Vancouver", "Canada", 49.2827, -123.1207),
        CityLocation("Mexico City", "Mexico", 19.4326, -99.1332),
        CityLocation("Sao Paulo", "Brazil", -23.5505, -46.6333),
        CityLocation("Rio de Janeiro", "Brazil", -22.9068, -43.1729),
        CityLocation("Buenos Aires", "Argentina", -34.6037, -58.3816),
        CityLocation("Santiago", "Chile", -33.4489, -70.6693),
        CityLocation("Bogota", "Colombia", 4.7110, -74.0721),
        CityLocation("Lima", "Peru", -12.0464, -77.0428)
    )

    val famousPeaks: List<CityLocation> = listOf(
        // Iraq & Zagros / Regional Peaks
        CityLocation("Cheekha Dar", "Iraq", 36.7764, 44.9189, elevationMeters = 3611, isPeak = true),
        CityLocation("Mt. Halgurd", "Iraq", 36.7317, 44.8639, elevationMeters = 3607, isPeak = true),
        CityLocation("Mt. Korek", "Iraq", 36.5881, 44.4606, elevationMeters = 2127, isPeak = true),
        CityLocation("Mt. Piramagrun", "Iraq", 35.7647, 45.2392, elevationMeters = 2611, isPeak = true),
        CityLocation("Mt. Sinjar", "Iraq", 36.3736, 41.8711, elevationMeters = 1463, isPeak = true),
        CityLocation("Mt. Safeen", "Iraq", 36.3700, 44.3650, elevationMeters = 1975, isPeak = true),
        CityLocation("Mt. Damavand", "Iran", 35.9519, 52.1094, elevationMeters = 5609, isPeak = true),
        CityLocation("Mt. Sabalan", "Iran", 38.2667, 47.8367, elevationMeters = 4811, isPeak = true),
        CityLocation("Mt. Dena", "Iran", 30.9497, 51.4369, elevationMeters = 4409, isPeak = true),
        CityLocation("Mt. Ararat", "Turkey", 39.7024, 44.2991, elevationMeters = 5137, isPeak = true),
        CityLocation("Mt. Cilo", "Turkey", 37.4864, 44.0053, elevationMeters = 4135, isPeak = true),
        CityLocation("Mt. Suphan", "Turkey", 38.9317, 42.8342, elevationMeters = 4058, isPeak = true),
        CityLocation("Mt. Hermon", "Levant", 33.4162, 35.8570, elevationMeters = 2814, isPeak = true),
        CityLocation("Qurnat as-Sawda", "Lebanon", 34.3003, 36.1144, elevationMeters = 3088, isPeak = true),
        CityLocation("Jabal Umm ad Dami", "Jordan", 29.3083, 35.4292, elevationMeters = 1854, isPeak = true),
        CityLocation("Mt. Sinai", "Egypt", 28.5392, 33.9750, elevationMeters = 2285, isPeak = true),
        CityLocation("Jabal al-Lawz", "Saudi Arabia", 28.6542, 35.3053, elevationMeters = 2580, isPeak = true),
        CityLocation("Jabal Sawda", "Saudi Arabia", 18.2669, 42.3694, elevationMeters = 3015, isPeak = true),
        CityLocation("Jebel Shams", "Oman", 23.2375, 57.2639, elevationMeters = 3009, isPeak = true),
        CityLocation("Jebel Jais", "UAE", 25.9539, 56.1842, elevationMeters = 1934, isPeak = true),
        // Iconic World Summits
        CityLocation("Mt. Everest", "Nepal", 27.9881, 86.9250, elevationMeters = 8849, isPeak = true),
        CityLocation("K2", "Pakistan", 35.8808, 76.5155, elevationMeters = 8611, isPeak = true),
        CityLocation("Mt. Elbrus", "Russia", 43.3499, 42.4453, elevationMeters = 5642, isPeak = true),
        CityLocation("Mont Blanc", "France/Italy", 45.8326, 6.8652, elevationMeters = 4808, isPeak = true),
        CityLocation("Mt. Kilimanjaro", "Tanzania", -3.0674, 37.3556, elevationMeters = 5895, isPeak = true),
        CityLocation("Mt. Fuji", "Japan", 35.3606, 138.7274, elevationMeters = 3776, isPeak = true),
        CityLocation("Matterhorn", "Switzerland", 45.9766, 7.6586, elevationMeters = 4478, isPeak = true)
    )

    // Common alternate spellings / aliases -> canonical city name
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
        "dc" to "Washington, D.C."
    )

    private val allSearchablePlaces: List<CityLocation>
        get() = cities + famousPeaks

    /**
     * Instant offline autocomplete suggestions for Settings city & peak input.
     */
    fun searchOffline(query: String, limit: Int = 8): List<CityLocation> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return emptyList()
        val aliasTarget = aliases[q]?.lowercase(Locale.US)

        return allSearchablePlaces.filter { city ->
            val nameLower = city.name.lowercase(Locale.US)
            val countryLower = city.country.lowercase(Locale.US)
            nameLower.contains(q) ||
                countryLower.contains(q) ||
                (aliasTarget != null && nameLower == aliasTarget)
        }.sortedWith(
            compareByDescending<CityLocation> {
                val n = it.name.lowercase(Locale.US)
                n == q || (aliasTarget != null && n == aliasTarget)
            }.thenByDescending {
                it.name.lowercase(Locale.US).startsWith(q)
            }.thenBy { it.name }
        ).take(limit)
    }

    /**
     * Resolves a city or peak name offline first (exact/alias/prefix match), and if not found locally,
     * falls back to Android Geocoder (if available on device) so any city worldwide can be added.
     */
    @Suppress("DEPRECATION")
    fun resolveCity(context: Context, rawName: String): CityLocation? {
        val cleaned = rawName.trim()
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase(Locale.US)

        aliases[lower]?.let { canonical ->
            allSearchablePlaces.firstOrNull { it.name.equals(canonical, ignoreCase = true) }?.let { return it }
        }

        allSearchablePlaces.firstOrNull { it.name.equals(cleaned, ignoreCase = true) }?.let { return it }

        allSearchablePlaces.firstOrNull { it.name.lowercase(Locale.US).startsWith(lower) }?.let { return it }

        // 4. Fallback to Android Geocoder for any smaller town or city worldwide
        return runCatching {
            if (!Geocoder.isPresent()) return null
            val geocoder = Geocoder(context, Locale.ENGLISH)
            val results = geocoder.getFromLocationName(cleaned, 1)
            val addr = results?.firstOrNull() ?: return null
            val resolvedName = addr.locality
                ?: addr.adminArea
                ?: addr.featureName
                ?: cleaned.replaceFirstChar { it.uppercase(Locale.US) }
            CityLocation(
                name = resolvedName,
                country = addr.countryName ?: "",
                latitude = addr.latitude,
                longitude = addr.longitude
            )
        }.getOrNull()
    }
}

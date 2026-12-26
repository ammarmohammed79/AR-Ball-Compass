package com.arballcompass.geo

import com.arballcompass.model.CityNameLanguage

/**
 * Pure Kotlin navigational star catalog featuring Polaris (North Star), the brightest
 * night-sky stars, and key constellation lines (Big Dipper, Cassiopeia, Orion)
 * for visual True North verification and stargazing inside the 3D AR Sphere.
 */
object StarCatalog {

    data class StarEntry(
        val id: String,
        val name: String,
        val arabicName: String,
        val raHours: Double,   // J2000 Right Ascension in hours (0..24)
        val decDeg: Double,    // J2000 Declination in degrees (-90..+90)
        val magnitude: Float,  // Apparent visual magnitude (lower = brighter)
        val isPolaris: Boolean = false
    ) {
        fun displayName(language: CityNameLanguage): String =
            if (language == CityNameLanguage.ARABIC && arabicName.isNotBlank()) arabicName else name
    }

    data class ResolvedStar(
        val star: StarEntry,
        val azimuthDeg: Float,
        val altitudeDeg: Float
    )

    data class StarSkySnapshot(
        val visibleStars: List<ResolvedStar>,
        val constellationSegments: List<Pair<ResolvedStar, ResolvedStar>>
    )

    val stars: List<StarEntry> = listOf(
        // North Star (always highlighted for True North visual calibration)
        StarEntry("polaris", "Polaris", "نجم الشمال", 2.5303, 89.2641, 1.97f, isPolaris = true),

        // Brightest navigational stars
        StarEntry("sirius", "Sirius", "الشعرى اليمانية", 6.7525, -16.7161, -1.46f),
        StarEntry("canopus", "Canopus", "سهيل", 6.3992, -52.6957, -0.74f),
        StarEntry("arcturus", "Arcturus", "السماك الرامح", 14.2610, 19.1824, -0.05f),
        StarEntry("vega", "Vega", "النسر الواقع", 18.6156, 38.7837, 0.03f),
        StarEntry("capella", "Capella", "العيوق", 5.2782, 45.9980, 0.08f),
        StarEntry("rigel", "Rigel", "رجل الجبار", 5.2423, -8.2016, 0.13f),
        StarEntry("procyon", "Procyon", "الشعرى الشامية", 7.6550, 5.2250, 0.34f),
        StarEntry("betelgeuse", "Betelgeuse", "منكب الجوزاء", 5.9195, 7.4071, 0.42f),
        StarEntry("altair", "Altair", "النسر الطائر", 19.8464, 8.8683, 0.76f),
        StarEntry("aldebaran", "Aldebaran", "الدبران", 4.5987, 16.5093, 0.86f),
        StarEntry("antares", "Antares", "قلب العقرب", 16.4901, -26.4320, 0.96f),
        StarEntry("spica", "Spica", "السماك الأعزل", 13.4199, -11.1614, 0.97f),
        StarEntry("pollux", "Pollux", "رأس التوأم", 7.7553, 28.0262, 1.14f),
        StarEntry("fomalhaut", "Fomalhaut", "فم الحوت", 22.9608, -29.6222, 1.16f),
        StarEntry("deneb", "Deneb", "ذنب الدجاجة", 20.6905, 45.2803, 1.25f),
        StarEntry("regulus", "Regulus", "قلب الأسد", 10.1395, 11.9672, 1.36f),

        // Big Dipper (Ursa Major) — pointer stars to Polaris
        StarEntry("dubhe", "Dubhe", "الدبة", 11.0621, 61.7510, 1.79f),
        StarEntry("merak", "Merak", "المراق", 11.0307, 56.3824, 2.37f),
        StarEntry("phecda", "Phecda", "الفخذ", 11.8972, 53.6948, 2.44f),
        StarEntry("megrez", "Megrez", "المغرز", 12.2570, 57.0326, 3.31f),
        StarEntry("alioth", "Alioth", "الإلية", 12.9005, 55.9598, 1.77f),
        StarEntry("mizar", "Mizar", "المئزر", 13.3987, 54.9254, 2.23f),
        StarEntry("alkaid", "Alkaid", "القائد", 13.7923, 49.3133, 1.86f),

        // Cassiopeia W-shape (opposite Big Dipper across Polaris)
        StarEntry("caph", "Caph", "الكف الخضيب", 0.1529, 59.1498, 2.27f),
        StarEntry("schedar", "Schedar", "الصدر", 0.6751, 56.5373, 2.23f),
        StarEntry("gamma_cas", "Navi", "ذات الكرسي", 0.9451, 60.7167, 2.47f),
        StarEntry("ruchbah", "Ruchbah", "الركبة", 1.4303, 60.2353, 2.68f),
        StarEntry("segin", "Segin", "سجين", 1.9066, 63.6701, 3.37f),

        // Orion Belt & Shoulders
        StarEntry("bellatrix", "Bellatrix", "الناجد", 5.4189, 6.3497, 1.64f),
        StarEntry("alnilam", "Alnilam", "النظام", 5.6036, -1.2019, 1.69f),
        StarEntry("alnitak", "Alnitak", "النطاق", 5.6793, -1.9426, 1.77f),
        StarEntry("mintaka", "Mintaka", "المنطقة", 5.5334, -0.2991, 2.23f),
        StarEntry("saiph", "Saiph", "السيف", 5.7959, -9.6696, 2.09f)
    )

    private val constellationPairs: List<Pair<String, String>> = listOf(
        // Big Dipper + pointer line to Polaris
        "alkaid" to "mizar",
        "mizar" to "alioth",
        "alioth" to "megrez",
        "megrez" to "dubhe",
        "dubhe" to "merak",
        "merak" to "phecda",
        "phecda" to "megrez",
        // Cassiopeia W
        "caph" to "schedar",
        "schedar" to "gamma_cas",
        "gamma_cas" to "ruchbah",
        "ruchbah" to "segin",
        // Orion
        "betelgeuse" to "bellatrix",
        "bellatrix" to "mintaka",
        "mintaka" to "alnilam",
        "alnilam" to "alnitak",
        "alnitak" to "betelgeuse",
        "mintaka" to "rigel",
        "alnitak" to "saiph",
        "rigel" to "saiph"
    )

    fun computeVisibleSky(latDeg: Double, lonDeg: Double, timeMillis: Long): StarSkySnapshot {
        val resolvedById = HashMap<String, ResolvedStar>(stars.size)
        val visible = mutableListOf<ResolvedStar>()

        for (star in stars) {
            val pos = CelestialMath.equatorialDegToHorizontal(
                raDeg = star.raHours * 15.0,
                decDeg = star.decDeg,
                latDeg = latDeg,
                lonDeg = lonDeg,
                timeMillis = timeMillis
            )
            if (pos.altitudeDeg > 1.0f) {
                val resolved = ResolvedStar(star, pos.azimuthDeg, pos.altitudeDeg)
                resolvedById[star.id] = resolved
                visible.add(resolved)
            }
        }

        val segments = buildList {
            for ((aId, bId) in constellationPairs) {
                val a = resolvedById[aId]
                val b = resolvedById[bId]
                if (a != null && b != null) {
                    add(a to b)
                }
            }
        }

        return StarSkySnapshot(visibleStars = visible, constellationSegments = segments)
    }
}

package com.arballcompass.model

enum class NorthMode(val displayName: String, val shortLabel: String) {
    TRUE_NORTH("True North", "TRUE NORTH"),
    MAGNETIC_NORTH("Magnetic North", "MAGNETIC NORTH")
}

enum class CoordinateFormat(val displayName: String, val shortLabel: String) {
    DECIMAL("Decimal (DD)", "DD"),
    DMS("Degrees (DMS)", "DMS"),
    UTM("UTM Grid", "UTM"),
    MGRS("MGRS Military", "MGRS"),
    PLUS_CODE("Plus Code", "Plus+")
}

enum class AltitudeUnit(val displayName: String, val symbol: String) {
    METERS("Meters", "m"),
    FEET("Feet", "ft")
}

enum class UiVisualMode(val displayName: String) {
    LIGHT_WHITE("Light / White"),
    NIGHT_VISION_RED("Night Vision")
}

enum class AppLanguage(
    val isoCode: String,
    val displayName: String,
    val nativeLabel: String,
    val isRtl: Boolean = false
) {
    ENGLISH("en", "English", "English"),
    ARABIC("ar", "Arabic", "العربية", isRtl = true),
    KURDISH("ckb", "Kurdish (Sorani)", "کوردی", isRtl = true),
    TURKISH("tr", "Turkish", "Türkçe"),
    PERSIAN("fa", "Persian", "فارسی", isRtl = true),
    FRENCH("fr", "French", "Français"),
    SPANISH("es", "Spanish", "Español"),
    GERMAN("de", "German", "Deutsch"),
    ITALIAN("it", "Italian", "Italiano"),
    PORTUGUESE("pt", "Portuguese", "Português"),
    RUSSIAN("ru", "Russian", "Русский"),
    CHINESE_SIMPLIFIED("zh", "Chinese (Simplified)", "简体中文"),
    CHINESE_TRADITIONAL("zh-TW", "Chinese (Traditional)", "繁體中文"),
    JAPANESE("ja", "Japanese", "日本語"),
    KOREAN("ko", "Korean", "한국어"),
    HINDI("hi", "Hindi", "हिन्दी"),
    URDU("ur", "Urdu", "اردو", isRtl = true),
    BENGALI("bn", "Bengali", "বাংলা"),
    INDONESIAN("id", "Indonesian", "Bahasa Indonesia"),
    MALAY("ms", "Malay", "Bahasa Melayu"),
    VIETNAMESE("vi", "Vietnamese", "Tiếng Việt"),
    THAI("th", "Thai", "ไทย"),
    DUTCH("nl", "Dutch", "Nederlands"),
    POLISH("pl", "Polish", "Polski"),
    UKRAINIAN("uk", "Ukrainian", "Українська"),
    GREEK("el", "Greek", "Ελληνικά"),
    SWEDISH("sv", "Swedish", "Svenska"),
    ROMANIAN("ro", "Romanian", "Română"),
    CZECH("cs", "Czech", "Čeština"),
    SWAHILI("sw", "Swahili", "Kiswahili")
}

enum class CompassProfile(
    val displayName: String,
    val arabicName: String,
    val subtitleEn: String,
    val subtitleAr: String
) {
    CITY_DRIVE("City / Drive", "المدينة والقيادة", "Clean horizon, airports, ETA & high contrast", "أفق نظيف، مطارات، سرعة وتباين عالٍ"),
    HIKING("Hiking / Trail", "الرحلات والجبال", "3D peaks, radar, clinometer & barometer", "قمم ثلاثية الأبعاد، رادار، ميل وضغط جوي"),
    ASTRONOMY("Astronomy", "الفلك والنجوم", "Night red, astrolabe, stars & bold sun/moon", "رؤية ليلية، إسطرلاب، نجوم ومسار شمس وقمر"),
    SURVEYOR("Surveyor Pro", "المسّاح المحترف", "UTM grid, aviation HUD, tactical cage & slope", "إحداثيات UTM، شريط طيران، قفص رادار وميل")
}

enum class PathThickness(
    val displayName: String,
    val arabicName: String,
    val shortLabel: String,
    val widthScale: Float
) {
    THIN("Thin", "رفيع", "Thin", 0.42f),
    MEDIUM("Medium", "متوسط", "Med", 1.0f),
    BOLD("Bold", "عريض", "Bold", 2.25f);

    fun next(): PathThickness = entries[(ordinal + 1) % entries.size]
}

enum class ReticleStyle(val displayName: String, val arabicName: String) {
    STANDARD("Classic", "كلاسيكي"),
    CROSSHAIR("Crosshair", "صليب دقيق"),
    TARGET_RING("Target Ring", "دائرة هدف"),
    MINIMAL_DOT("Minimal Dot", "نقطة بسيطة")
}

enum class AudioGuidanceMode(val displayName: String, val arabicName: String, val shortLabel: String) {
    OFF("Off", "إيقاف", "Off"),
    SONAR("Sonar Beep", "نبض رادار", "Sonar"),
    VOICE("Voice Readout", "نطق صوتي", "Voice"),
    SONAR_AND_VOICE("Sonar + Voice", "رادار + صوت", "Both");

    fun next(): AudioGuidanceMode = entries[(ordinal + 1) % entries.size]
}

enum class QuickTool(val displayName: String, val arabicName: String) {
    HIGH_CONTRAST("Contrast", "تباين"),
    FREEZE_FRAME("Freeze AR", "تجميد"),
    QUICK_SEARCH("Quick Search", "بحث سريع"),
    MAP_PICKER("Map Picker", "الخريطة"),
    QR_SCANNER("Scan QR", "مسح QR"),
    ROUTE_PLANNER("Route", "المسار"),
    AUDIO_GUIDANCE("Audio Guide", "توجيه صوتي"),
    COURSE_LOCK("Course Lock", "قفل المسار"),
    QR_SHARE("QR Share", "مشاركة QR"),
    QIBLA("Qibla", "القبلة"),
    SUN_MOON_WIDTH("Sun/Moon Width", "سُمك الشمس/القمر"),
    PIN_WAYPOINT("Pin Waypoint", "حفظ موقع"),
    BACKTRACK_TRAIL("Backtrack Trail", "مسار العودة"),
    BEARING_LOCK("Bearing Lock", "قفل الزاوية"),
    TORCH("Torch", "الفلاش"),
    EXPOSURE("Exposure EV", "التعريض EV"),
    CLINOMETER("Slope / Height", "الميل والارتفاع"),
    AR_PHOTO("AR Photo", "تصوير AR"),
    // v1.6.0 Quick Dock Expansion (#1–#16)
    TRIANGULATE("Triangulate", "تثليث هدف"),
    COPY_GPS("Copy GPS", "نسخ الموقع"),
    SOS_FLASH("SOS Flash", "وميض SOS"),
    TARGET_CYCLE("Next/Clear", "الهدف التالي"),
    NORTH_TOGGLE("True / Mag", "الشمال"),
    HORIZON_LAYERS("Layers", "الطبقات"),
    NIGHT_VISION("Night Red", "رؤية ليلية"),
    CITY_LANG("Place Lang", "لغة المدن"),
    HUD_RETICLE("HUD / Reticle", "شريط ومصوّب"),
    CAM_ECO("Cam / Eco", "كاميرا/توفير"),
    ANGLE_MEASURE("Angle A↔B", "زاوية A↔B"),
    CALIBRATE_SENSOR("Calibrate µT", "معايرة µT"),
    PARK_HOME("Park / Home", "موقع السيارة"),
    FLAT_2D("Flat 2D", "بوصلة مسطّحة"),
    TRIP_STATS("Trip Stats", "إحصاء الرحلة"),
    BALL_STYLE("Ball Style", "شكل الكرة"),
    // v1.8.0 Pro Tools Expansion
    BAROMETER("Barometer", "الضغط الجوي"),
    PANORAMA_360("360° Strip", "شريط 360°"),
    STADIA_RANGE("Rangefinder", "قياس المسافة"),
    PROFILES("Profiles", "الأوضاع"),
    // v1.9.0 Visual Dock Tools Expansion
    RADAR_SCOPE("Radar Scope", "رادار موسّع"),
    COORDS_HUB("Coords Hub", "محوّل الإحداثيات"),
    TARGETS_BOARD("Targets", "لوحة الأهداف"),
    BEZEL_COMPASS("Bezel Dial", "بوصلة الملاح"),
    ELEV_SPEED_GRAPH("Live Graph", "مخطط الارتفاع"),
    PEAKS_SKYLINE("Peaks Graph", "مخطط القمم"),
    // v2.0.0 Pro Field & UX Expansion
    PROJECTION("Projection", "إسقاط هدف"),
    FIELD_LOG("Field Log", "دفتر الميدان"),
    AR_LOUPE("Aim Loupe", "عدسة تصويب"),
    PROXIMITY_ALERT("Geo Alert", "تنبيه اقتراب"),
    CLEAN_HUD("Clean AR", "شاشة صافية"),
    // v2.3.0 Pro Field & Navigation Suite (#1, #3, #6, #8, #9, #10)
    HAPTIC_STEER("Haptic Steer", "توجيه اهتزازي"),
    GHOST_PHOTO("Ghost Align", "شبح الصور"),
    LUX_AUTO_NIGHT("Auto Night", "ليلي تلقائي"),
    P2P_CALC("A↔B Calc", "حاسبة نقطتين"),
    // v2.4.0 AR Doodle 3D World-Locked Drawing Suite
    AR_DOODLE("AR Doodle", "رسم AR");

    companion object {
        val defaultPinned: Set<QuickTool> = linkedSetOf(
            BALL_STYLE,
            PROFILES,
            HIGH_CONTRAST,
            QUICK_SEARCH,
            MAP_PICKER,
            PANORAMA_360,
            RADAR_SCOPE
        )
    }
}

enum class SphereLayout(
    val displayName: String,
    val arabicName: String,
    val shortLabel: String
) {
    CLASSIC_WIREFRAME("Classic Wireframe", "الكلاسيكية", "Classic"),
    MINIMAL_HORIZON("Minimal Horizon", "أفق بسيط", "Horizon"),
    GEODESIC_DOME("Geodesic Dome", "قبة مثلثة", "Geodesic"),
    AVIATION_LADDER("Aviation HUD", "سلّم الطيران", "Aviation"),
    DOTTED_MATRIX("Dotted Matrix", "نقاط ضوئية", "Matrix"),
    CELESTIAL_ASTROLABE("Astrolabe", "الإسطرلاب", "Astrolabe"),
    TACTICAL_RADAR("Tactical Cage", "رادار ميداني", "Radar"),
    GYRO_GIMBAL("Gyro Gimbal", "جيروسكوب", "Gyro"),
    HEX_HONEYCOMB("Hex Honeycomb", "قبة سداسية", "Hex Dome")
}

enum class SphereTheme(
    val displayName: String,
    val arabicName: String,
    val primaryRgba: FloatArray,
    val horizonRgba: FloatArray,
    val northRgba: FloatArray,
    val accentHex: Long
) {
    CYBER_CYAN(
        displayName = "Cyber Cyan",
        arabicName = "سماوي سيبراني",
        primaryRgba = floatArrayOf(0.22f, 0.74f, 0.97f, 0.56f),
        horizonRgba = floatArrayOf(0.49f, 0.85f, 1.0f, 0.94f),
        northRgba = floatArrayOf(1.0f, 0.28f, 0.34f, 0.98f),
        accentHex = 0xFF0284C7
    ),
    AVIATION_AMBER(
        displayName = "Aviation Amber",
        arabicName = "كهرماني طيران",
        primaryRgba = floatArrayOf(0.98f, 0.72f, 0.16f, 0.56f),
        horizonRgba = floatArrayOf(1.0f, 0.84f, 0.38f, 0.94f),
        northRgba = floatArrayOf(1.0f, 0.30f, 0.25f, 0.98f),
        accentHex = 0xFFD97706
    ),
    TACTICAL_EMERALD(
        displayName = "Tactical Emerald",
        arabicName = "زمردي ميداني",
        primaryRgba = floatArrayOf(0.20f, 0.85f, 0.56f, 0.56f),
        horizonRgba = floatArrayOf(0.42f, 0.96f, 0.70f, 0.94f),
        northRgba = floatArrayOf(1.0f, 0.32f, 0.36f, 0.98f),
        accentHex = 0xFF059669
    ),
    PURE_WHITE_GLASS(
        displayName = "Pure White",
        arabicName = "أبيض زجاجي",
        primaryRgba = floatArrayOf(1.0f, 1.0f, 1.0f, 0.64f),
        horizonRgba = floatArrayOf(1.0f, 1.0f, 1.0f, 0.98f),
        northRgba = floatArrayOf(0.96f, 0.24f, 0.24f, 1.0f),
        accentHex = 0xFF334155
    ),
    ASTROLABE_GOLD(
        displayName = "Astrolabe Gold",
        arabicName = "ذهبي إسطرلاب",
        primaryRgba = floatArrayOf(0.98f, 0.75f, 0.18f, 0.64f),
        horizonRgba = floatArrayOf(1.0f, 0.91f, 0.56f, 0.96f),
        northRgba = floatArrayOf(0.96f, 0.25f, 0.37f, 1.0f),
        accentHex = 0xFFB45309
    ),
    ARCTIC_M15_SKY(
        displayName = "Arctic Sky",
        arabicName = "أزرق جليدي",
        primaryRgba = floatArrayOf(0.42f, 0.71f, 0.96f, 0.68f),
        horizonRgba = floatArrayOf(0.88f, 0.95f, 1.0f, 0.96f),
        northRgba = floatArrayOf(1.0f, 0.30f, 0.31f, 1.0f),
        accentHex = 0xFF6BB6F5
    ),
    HIGH_SUN_MONO(
        displayName = "High-Sun Mono",
        arabicName = "شمس ساطعة",
        primaryRgba = floatArrayOf(1.0f, 1.0f, 1.0f, 0.88f),
        horizonRgba = floatArrayOf(1.0f, 0.92f, 0.0f, 1.0f),
        northRgba = floatArrayOf(1.0f, 0.09f, 0.27f, 1.0f),
        accentHex = 0xFFEAB308
    ),
    SUNSET_CORAL(
        displayName = "Sunset Coral",
        arabicName = "مرجاني دافئ",
        primaryRgba = floatArrayOf(0.98f, 0.44f, 0.52f, 0.64f),
        horizonRgba = floatArrayOf(1.0f, 0.80f, 0.83f, 0.96f),
        northRgba = floatArrayOf(0.99f, 0.88f, 0.28f, 1.0f),
        accentHex = 0xFFFB7185
    ),
    DEEP_SPACE_VIOLET(
        displayName = "Space Violet",
        arabicName = "بنفسجي فلكي",
        primaryRgba = floatArrayOf(0.66f, 0.55f, 0.98f, 0.68f),
        horizonRgba = floatArrayOf(0.77f, 0.71f, 0.99f, 0.96f),
        northRgba = floatArrayOf(0.22f, 0.74f, 0.97f, 1.0f),
        accentHex = 0xFF7C3AED
    )
}

enum class HorizonLabelScale(
    val scaleFactor: Float,
    val displayName: String,
    val arabicName: String
) {
    SMALL(0.80f, "Small", "صغير"),
    MEDIUM(1.00f, "Medium", "متوسط"),
    LARGE(1.22f, "Large", "كبير")
}

data class CustomProfile(
    val id: String,
    val name: String,
    val uiVisualMode: UiVisualMode = UiVisualMode.LIGHT_WHITE,
    val highContrastMode: Boolean = false,
    val sphereLayout: SphereLayout = SphereLayout.CLASSIC_WIREFRAME,
    val sphereTheme: SphereTheme = SphereTheme.CYBER_CYAN,
    val coordinateFormat: CoordinateFormat = CoordinateFormat.DECIMAL,
    val showHorizonCities: Boolean = true,
    val showMountainPeaks: Boolean = true,
    val showLandmarks: Boolean = true,
    val showAirports: Boolean = true,
    val showRiversAndLakes: Boolean = true,
    val showForestsAndNature: Boolean = true,
    val showSunMoonPath: Boolean = true,
    val showStarsOverlay: Boolean = true,
    val showAviationTape: Boolean = false,
    val showClinometer: Boolean = false,
    val showMiniRadar: Boolean = true,
    val showBaroInTelemetry: Boolean = true,
    val horizonRangeKm: Float = 600f,
    val horizonLabelScale: HorizonLabelScale = HorizonLabelScale.MEDIUM,
    val showCelestialEquator: Boolean = false
)

data class FieldLogEntry(
    val id: String,
    val timestampMs: Long,
    val title: String,
    val note: String = "",
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double,
    val headingDeg: Float,
    val pitchDeg: Float,
    val rollDeg: Float,
    val pressureHpa: Float? = null,
    val photoPath: String? = null,
    val audioPath: String? = null
)

enum class DockStyle(
    val code: String,
    val displayName: String,
    val arabicName: String
) {
    SPLIT_ISLAND("D1", "Split Island", "جزيرة منفصلة"),
    FROSTED_GLASS("D2", "Frosted Glass", "زجاجي شفاف"),
    TWO_TONE_SPLIT("D3", "Two-Tone Split", "ثنائي الدرجة"),
    EXPANDABLE_PILLS("D4", "Expandable Pills", "كبسولات متمددة"),
    POP_OUT_RADAR("D5", "Pop-Out Radar", "رادار بارز"),
    BENTO_DUAL_ROW("D6", "Dual-Row Bento", "شبكة صفّين"),
    OBSIDIAN_TACTICAL("D7", "Dark Tactical", "داكن ميداني"),
    FRAMELESS_CHIPS("D8", "Frameless Chips", "بلا إطار خارجي"),
    ELEVATED_DECK("D9", "Elevated Deck", "بلاطات بارزة"),
    EXPANDABLE_TRAY("D10", "Expandable Tray", "صينية منسدلة")
}

enum class BottomBarStyle(
    val code: String,
    val displayName: String,
    val arabicName: String
) {
    CLASSIC_FULL("B1", "Classic Full", "كلاسيكي كامل"),
    UNIFIED_PILL("B2", "Unified Pill", "كبسولة موحّدة"),
    COMPACT_ICONS("B3", "Compact Icons", "أيقونات مصغّرة"),
    FLOATING_FABS("B4", "Floating Trio", "أزرار عائمة")
}

enum class DoodleToolbarStyle(
    val code: String,
    val displayName: String,
    val arabicName: String
) {
    SIDE_CAPSULE("AD1", "Side Capsule", "كبسولة جانبية"),
    BOTTOM_DRAWER("AD2", "Bottom Drawer", "شريط سفلي"),
    COMPACT_PILL("AD3", "Compact Pill", "زر عائم مضغوط"),
    SURVEYOR_SUITE("AD4", "Surveyor Suite", "طقم المسّاح")
}

data class GhostReference(
    val id: String,
    val name: String,
    val filePath: String,
    val azimuthDeg: Float,
    val pitchDeg: Float,
    val zoomRatio: Float = 1f,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestampMs: Long = System.currentTimeMillis()
)

data class CompassSettings(
    val northMode: NorthMode = NorthMode.TRUE_NORTH,
    val uiVisualMode: UiVisualMode = UiVisualMode.LIGHT_WHITE,
    val highContrastMode: Boolean = false,
    val showAviationTape: Boolean = false,
    val reticleStyle: ReticleStyle = ReticleStyle.STANDARD,
    val proPhotoGeoStamp: Boolean = true,
    val showSpeedAndEta: Boolean = true,
    val routeArrivalRadiusMeters: Int = 35,
    val audioGuidanceMode: AudioGuidanceMode = AudioGuidanceMode.OFF,
    val hiddenWaypointCategories: Set<WaypointCategory> = emptySet(),
    val routeStops: List<RouteStop> = emptyList(),
    val activeRouteStopIndex: Int = 0,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val cityNameLanguage: CityNameLanguage = CityNameLanguage.ENGLISH,
    val arCameraEnabled: Boolean = true,
    val ecoMode30Fps: Boolean = false,
    val flatCompassAutoSwitch: Boolean = true,
    val gridOpacity: Float = 0.88f,
    val pathThickness: PathThickness = PathThickness.MEDIUM,
    val showElevationRings: Boolean = true,
    val showDegreeLabels: Boolean = true,
    val showSecondaryNorthMarker: Boolean = true,
    val fovDegrees: Float = 62f,
    val autoMatchCameraFov: Boolean = true,
    val smoothingFactor: Float = 0.22f,
    val manualHeadingOffsetDeg: Float = 0f,
    val manualPitchOffsetDeg: Float = 0f,
    val coordinateFormat: CoordinateFormat = CoordinateFormat.DECIMAL,
    val altitudeUnit: AltitudeUnit = AltitudeUnit.METERS,
    val distanceUnit: DistanceUnit = DistanceUnit.KILOMETERS,
    val angleUnit: AngleUnit = AngleUnit.DEGREES_360,
    val sphereTheme: SphereTheme = SphereTheme.CYBER_CYAN,
    val sphereLayout: SphereLayout = SphereLayout.CLASSIC_WIREFRAME,
    val showHorizonCities: Boolean = true,
    val showMountainPeaks: Boolean = true,
    val showLandmarks: Boolean = true,
    val showAirports: Boolean = true,
    val showRiversAndLakes: Boolean = true,
    val showForestsAndNature: Boolean = true,
    val truePeakElevation: Boolean = true,
    val horizonRangeKm: Float = 600f,
    val trackedCities: List<CityLocation> = emptyList(),
    val qiblaModeEnabled: Boolean = false,
    val showSunMoonPath: Boolean = true,
    val showStarsOverlay: Boolean = true,
    val showMiniRadar: Boolean = true,
    val showOffScreenArrows: Boolean = true,
    val hapticLockEnabled: Boolean = true,
    val autoCalibrationPrompt: Boolean = true,
    val showClinometer: Boolean = false,
    val enabledQuickTools: Set<QuickTool> = QuickTool.entries.toSet(),
    val pinnedQuickTools: Set<QuickTool> = QuickTool.defaultPinned,
    val compactDockWithMore: Boolean = true,
    val parkedCarLocation: CityLocation? = null,
    val customWaypoints: List<CustomWaypoint> = emptyList(),
    val baroSeaLevelQnhHpa: Float = 1013.25f,
    val showBaroInTelemetry: Boolean = true,
    val activeProfile: CompassProfile? = null,
    // v2.0.0 Pro Field & UX Expansion
    val activeCustomProfileId: String? = null,
    val customProfiles: List<CustomProfile> = emptyList(),
    val fieldLogEntries: List<FieldLogEntry> = emptyList(),
    val proximityAlertEnabled: Boolean = false,
    val proximityAlertRadiusMeters: Int = 250,
    val showAimLoupe: Boolean = false,
    val horizonLabelScale: HorizonLabelScale = HorizonLabelScale.MEDIUM,
    val showCelestialEquator: Boolean = false,
    val showHorizonDistance: Boolean = true,
    // v2.1.0 Optional Expressive Design Principles
    val concentricCornersEnabled: Boolean = true,
    val expressiveSpringMotion: Boolean = true,
    val tabularNumbersEnabled: Boolean = true,
    val adaptiveEdgeScrim: Boolean = true,
    val progressiveDisclosureMode: Boolean = false,
    val edgeToEdgeThumbZone: Boolean = true,
    val microHapticsEnabled: Boolean = true,
    // v2.2.0 Selectable Quick Dock Design Styles (D1–D10)
    val dockStyle: DockStyle = DockStyle.SPLIT_ISLAND,
    // v2.3.0 Bottom Bar Styles (#1), Haptic Steering (#3), Ghost Refs (#6), Lux Auto Night (#8)
    val bottomBarStyle: BottomBarStyle = BottomBarStyle.CLASSIC_FULL,
    val hapticSteeringEnabled: Boolean = false,
    val autoNightVisionLuxEnabled: Boolean = false,
    val showLuxBadge: Boolean = false,
    val luxNightThreshold: Float = 8f,
    val ghostReferences: List<GhostReference> = emptyList(),
    // v2.4.0 AR Doodle 3D World-Locked Drawing Suite (AD1–AD4)
    val doodleToolbarStyle: DoodleToolbarStyle = DoodleToolbarStyle.SIDE_CAPSULE,
    val doodleColorArgb: Long = 0xFF00E5FFL,
    val doodleStrokeWidthDp: Float = 6f,
    val doodleWorldLocked: Boolean = true
)

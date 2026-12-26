package com.arballcompass.geo

import com.arballcompass.sensor.OrientationMath
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Pure Kotlin astronomical ephemeris engine computing real-time Sun & Moon
 * azimuth/elevation (True North ENU), 24h diurnal Sun AND Moon paths,
 * Sunrise & Sunset horizon azimuths + local times, and Golden Hour status.
 */
object CelestialMath {

    data class CelestialPosition(
        val azimuthDeg: Float,
        val altitudeDeg: Float
    )

    data class HorizonEvent(
        val azimuthDeg: Float,
        val timeMillis: Long,
        val formattedLocalTime: String
    )

    data class MoonInfo(
        val position: CelestialPosition,
        val illuminationFraction: Float, // 0.0 (New) .. 1.0 (Full)
        val phaseName: String
    )

    data class CelestialSnapshot(
        val sun: CelestialPosition,
        val moon: MoonInfo,
        val sunPathPoints: List<CelestialPosition>,  // 24h diurnal sun track (every 15 min)
        val moonPathPoints: List<CelestialPosition>, // 24h diurnal moon track (every 30 min)
        val sunrise: HorizonEvent? = null,
        val sunset: HorizonEvent? = null,
        val isGoldenHour: Boolean = false,
        val goldenHourSummary: String = ""
    )

    /**
     * Converts UTC epoch milliseconds to Julian Date.
     */
    fun toJulianDate(timeMillis: Long): Double {
        return timeMillis / 86400000.0 + 2440587.5
    }

    /**
     * Computes Sun horizontal coordinates (True North azimuth 0..360°, altitude -90..+90°)
     * using NOAA / Meeus low-precision solar ephemeris (~0.01° accuracy).
     */
    fun computeSunPosition(latDeg: Double, lonDeg: Double, timeMillis: Long): CelestialPosition {
        val jd = toJulianDate(timeMillis)
        val n = jd - 2451545.0

        val lDeg = normalize360(280.460 + 0.9856474 * n)
        val gRad = Math.toRadians(normalize360(357.528 + 0.9856003 * n))

        val lambdaDeg = lDeg + 1.915 * sin(gRad) + 0.020 * sin(2.0 * gRad)
        val lambdaRad = Math.toRadians(lambdaDeg)
        val epsilonRad = Math.toRadians(23.439 - 0.0000004 * n)

        val sinDec = sin(epsilonRad) * sin(lambdaRad)
        val decRad = asin(sinDec.coerceIn(-1.0, 1.0))
        val raRad = atan2(cos(epsilonRad) * sin(lambdaRad), cos(lambdaRad))

        return equatorialToHorizontalRad(raRad, decRad, latDeg, lonDeg, jd)
    }

    /**
     * Computes Moon horizontal coordinates and phase using Meeus simplified lunar ephemeris (~0.5° accuracy).
     */
    fun computeMoonInfo(latDeg: Double, lonDeg: Double, timeMillis: Long): MoonInfo {
        val jd = toJulianDate(timeMillis)
        val d = jd - 2451545.0

        val lDeg = normalize360(218.316 + 13.176396 * d)
        val mDeg = normalize360(134.963 + 13.064993 * d)
        val fDeg = normalize360(93.272 + 13.229350 * d)

        val mRad = Math.toRadians(mDeg)
        val fRad = Math.toRadians(fDeg)

        val eclLonRad = Math.toRadians(lDeg + 6.289 * sin(mRad))
        val eclLatRad = Math.toRadians(5.128 * sin(fRad))
        val epsRad = Math.toRadians(23.439 - 0.0000004 * d)

        val sinDec = sin(eclLatRad) * cos(epsRad) + cos(eclLatRad) * sin(epsRad) * sin(eclLonRad)
        val decRad = asin(sinDec.coerceIn(-1.0, 1.0))
        val raRad = atan2(
            sin(eclLonRad) * cos(epsRad) - kotlin.math.tan(eclLatRad) * sin(epsRad),
            cos(eclLonRad)
        )

        val position = equatorialToHorizontalRad(raRad, decRad, latDeg, lonDeg, jd)

        val synodicMonth = 29.53058867
        val knownNewMoonJd = 2451550.1
        val phaseCycles = (jd - knownNewMoonJd) / synodicMonth
        val cyclePos = phaseCycles - floor(phaseCycles)
        val illum = ((1.0 - cos(cyclePos * 2.0 * PI)) * 0.5).toFloat().coerceIn(0f, 1f)

        val phaseName = when {
            cyclePos < 0.03 || cyclePos > 0.97 -> "New Moon"
            cyclePos < 0.22 -> "Waxing Crescent"
            cyclePos < 0.28 -> "First Quarter"
            cyclePos < 0.47 -> "Waxing Gibbous"
            cyclePos < 0.53 -> "Full Moon"
            cyclePos < 0.72 -> "Waning Gibbous"
            cyclePos < 0.78 -> "Last Quarter"
            else -> "Waning Crescent"
        }

        return MoonInfo(
            position = position,
            illuminationFraction = illum,
            phaseName = phaseName
        )
    }

    /**
     * Computes Sun, Moon, full 24h Sun & Moon diurnal paths, exact Sunrise & Sunset horizon
     * crossing points, and Golden Hour status for the local calendar day.
     */
    fun computeSnapshot(
        latDeg: Double,
        lonDeg: Double,
        timeMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): CelestialSnapshot {
        val sun = computeSunPosition(latDeg, lonDeg, timeMillis)
        val moon = computeMoonInfo(latDeg, lonDeg, timeMillis)

        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayStart = cal.timeInMillis
        val timeFormat = SimpleDateFormat("HH:mm", Locale.US).apply {
            this.timeZone = timeZone
        }

        // 97 samples = every 15 minutes across the full local day for ultra-smooth Sun ribbon + sunrise/sunset detection
        val sunPath = ArrayList<CelestialPosition>(97)
        var sunrise: HorizonEvent? = null
        var sunset: HorizonEvent? = null
        val horizonThreshold = -0.833f // Standard solar refraction + solar radius

        var prevPos: CelestialPosition? = null
        var prevTime = dayStart
        for (step in 0..96) {
            val sampleTime = dayStart + step * 15L * 60L * 1000L
            val pos = computeSunPosition(latDeg, lonDeg, sampleTime)
            sunPath.add(pos)

            if (prevPos != null) {
                val pAlt = prevPos.altitudeDeg
                val cAlt = pos.altitudeDeg
                if (sunrise == null && pAlt < horizonThreshold && cAlt >= horizonThreshold) {
                    val frac = ((horizonThreshold - pAlt) / (cAlt - pAlt)).coerceIn(0f, 1f)
                    val crossTime = prevTime + (frac * 15L * 60L * 1000L).toLong()
                    val crossPos = computeSunPosition(latDeg, lonDeg, crossTime)
                    sunrise = HorizonEvent(
                        azimuthDeg = crossPos.azimuthDeg,
                        timeMillis = crossTime,
                        formattedLocalTime = timeFormat.format(Date(crossTime))
                    )
                }
                if (sunset == null && pAlt >= horizonThreshold && cAlt < horizonThreshold) {
                    val frac = ((horizonThreshold - pAlt) / (cAlt - pAlt)).coerceIn(0f, 1f)
                    val crossTime = prevTime + (frac * 15L * 60L * 1000L).toLong()
                    val crossPos = computeSunPosition(latDeg, lonDeg, crossTime)
                    sunset = HorizonEvent(
                        azimuthDeg = crossPos.azimuthDeg,
                        timeMillis = crossTime,
                        formattedLocalTime = timeFormat.format(Date(crossTime))
                    )
                }
            }
            prevPos = pos
            prevTime = sampleTime
        }

        // 49 samples = every 30 minutes for the full 24h Moon diurnal arc
        val moonPath = ArrayList<CelestialPosition>(49)
        for (step in 0..48) {
            val sampleTime = dayStart + step * 30L * 60L * 1000L
            moonPath.add(computeMoonInfo(latDeg, lonDeg, sampleTime).position)
        }

        // Golden Hour occurs when Sun altitude is between -4° and +6°
        val isGoldenHour = sun.altitudeDeg in -4f..6f
        val goldenSummary = when {
            isGoldenHour -> "GOLDEN HOUR NOW"
            sunset != null && timeMillis < sunset.timeMillis -> {
                val minsToSet = ((sunset.timeMillis - timeMillis) / 60_000L).coerceAtLeast(0L)
                val h = minsToSet / 60
                val m = minsToSet % 60
                if (h > 0) "SET ${sunset.formattedLocalTime} (${h}h ${m}m)" else "SET ${sunset.formattedLocalTime} (${m}m)"
            }
            sunrise != null -> "RISE ${sunrise.formattedLocalTime}"
            else -> ""
        }

        return CelestialSnapshot(
            sun = sun,
            moon = moon,
            sunPathPoints = sunPath,
            moonPathPoints = moonPath,
            sunrise = sunrise,
            sunset = sunset,
            isGoldenHour = isGoldenHour,
            goldenHourSummary = goldenSummary
        )
    }

    /**
     * Converts J2000 equatorial coordinates (Right Ascension in degrees, Declination in degrees)
     * to observer horizontal coordinates (True North azimuth, altitude) for a given epoch time.
     */
    fun equatorialDegToHorizontal(
        raDeg: Double,
        decDeg: Double,
        latDeg: Double,
        lonDeg: Double,
        timeMillis: Long
    ): CelestialPosition {
        return equatorialToHorizontalRad(
            raRad = Math.toRadians(raDeg),
            decRad = Math.toRadians(decDeg),
            latDeg = latDeg,
            lonDeg = lonDeg,
            jd = toJulianDate(timeMillis)
        )
    }

    private fun equatorialToHorizontalRad(
        raRad: Double,
        decRad: Double,
        latDeg: Double,
        lonDeg: Double,
        jd: Double
    ): CelestialPosition {
        val d = jd - 2451545.0
        val gmstDeg = normalize360(280.46061837 + 360.98564736629 * d)
        val lstRad = Math.toRadians(normalize360(gmstDeg + lonDeg))
        val haRad = lstRad - raRad

        val latRad = Math.toRadians(latDeg)

        val sinAlt = sin(latRad) * sin(decRad) + cos(latRad) * cos(decRad) * cos(haRad)
        val altRad = asin(sinAlt.coerceIn(-1.0, 1.0))

        val y = -sin(haRad) * cos(decRad)
        val x = sin(decRad) * cos(latRad) - cos(decRad) * sin(latRad) * cos(haRad)
        val azDeg = OrientationMath.normalizeDegrees(Math.toDegrees(atan2(y, x)).toFloat())
        val altDeg = Math.toDegrees(altRad).toFloat()

        return CelestialPosition(azimuthDeg = azDeg, altitudeDeg = altDeg)
    }

    private fun normalize360(deg: Double): Double {
        var d = deg % 360.0
        if (d < 0.0) d += 360.0
        return d
    }
}

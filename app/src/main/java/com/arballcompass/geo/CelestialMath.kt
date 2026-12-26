package com.arballcompass.geo

import com.arballcompass.sensor.OrientationMath
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Pure Kotlin astronomical ephemeris engine computing real-time Sun & Moon
 * azimuth/elevation (True North ENU), daily Sun path arc (sunrise -> noon -> sunset),
 * and Lunar illumination phase for rendering inside the 3D AR Compass Sphere.
 */
object CelestialMath {

    data class CelestialPosition(
        val azimuthDeg: Float,
        val altitudeDeg: Float
    )

    data class MoonInfo(
        val position: CelestialPosition,
        val illuminationFraction: Float, // 0.0 (New) .. 1.0 (Full)
        val phaseName: String
    )

    data class CelestialSnapshot(
        val sun: CelestialPosition,
        val moon: MoonInfo,
        val sunPathPoints: List<CelestialPosition> // 24h diurnal sun track (every 30 min)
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

        // Ecliptic longitude
        val lambdaDeg = lDeg + 1.915 * sin(gRad) + 0.020 * sin(2.0 * gRad)
        val lambdaRad = Math.toRadians(lambdaDeg)

        // Obliquity of ecliptic
        val epsilonRad = Math.toRadians(23.439 - 0.0000004 * n)

        val sinDec = sin(epsilonRad) * sin(lambdaRad)
        val decRad = asin(sinDec.coerceIn(-1.0, 1.0))

        val raRad = atan2(cos(epsilonRad) * sin(lambdaRad), cos(lambdaRad))

        return equatorialToHorizontal(raRad, decRad, latDeg, lonDeg, jd)
    }

    /**
     * Computes Moon horizontal coordinates and phase using Meeus simplified lunar ephemeris (~0.5° accuracy).
     */
    fun computeMoonInfo(latDeg: Double, lonDeg: Double, timeMillis: Long): MoonInfo {
        val jd = toJulianDate(timeMillis)
        val d = jd - 2451545.0

        val lDeg = normalize360(218.316 + 13.176396 * d) // Mean longitude
        val mDeg = normalize360(134.963 + 13.064993 * d) // Mean anomaly
        val fDeg = normalize360(93.272 + 13.229350 * d)  // Mean distance from ascending node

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

        val position = equatorialToHorizontal(raRad, decRad, latDeg, lonDeg, jd)

        // Synodic lunar age & illumination fraction
        val synodicMonth = 29.53058867
        val knownNewMoonJd = 2451550.1 // Jan 6, 2000 18:14 UTC
        val phaseCycles = (jd - knownNewMoonJd) / synodicMonth
        val cyclePos = phaseCycles - floor(phaseCycles) // 0.0..1.0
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
     * Computes Sun, Moon, and the 24-hour solar arc across the current UTC day (48 points every 30 min).
     */
    fun computeSnapshot(latDeg: Double, lonDeg: Double, timeMillis: Long): CelestialSnapshot {
        val sun = computeSunPosition(latDeg, lonDeg, timeMillis)
        val moon = computeMoonInfo(latDeg, lonDeg, timeMillis)

        // Sample 24h solar track centered around today's local solar day
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayStart = cal.timeInMillis
        val path = buildList {
            for (step in 0..48) {
                val sampleTime = dayStart + step * 30L * 60L * 1000L
                add(computeSunPosition(latDeg, lonDeg, sampleTime))
            }
        }
        return CelestialSnapshot(sun = sun, moon = moon, sunPathPoints = path)
    }

    private fun equatorialToHorizontal(
        raRad: Double,
        decRad: Double,
        latDeg: Double,
        lonDeg: Double,
        jd: Double
    ): CelestialPosition {
        // Greenwich Mean Sidereal Time (deg)
        val d = jd - 2451545.0
        val gmstDeg = normalize360(280.46061837 + 360.98564736629 * d)
        val lstRad = Math.toRadians(normalize360(gmstDeg + lonDeg))
        val haRad = lstRad - raRad

        val latRad = Math.toRadians(latDeg)

        val sinAlt = sin(latRad) * sin(decRad) + cos(latRad) * cos(decRad) * cos(haRad)
        val altRad = asin(sinAlt.coerceIn(-1.0, 1.0))

        // Azimuth measured clockwise from True North (0° = N, 90° = E, 180° = S, 270° = W)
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

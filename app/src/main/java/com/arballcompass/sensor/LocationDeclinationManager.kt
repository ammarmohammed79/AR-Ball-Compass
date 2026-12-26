package com.arballcompass.sensor

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.GeomagneticField
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import com.arballcompass.model.LocationInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks GPS/Network location and calculates local magnetic declination via Android's
 * GeomagneticField (WMM model) so True North can be computed accurately anywhere on Earth.
 */
class LocationDeclinationManager(context: Context) : LocationListener {

    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _locationInfo = MutableStateFlow(LocationInfo())
    val locationInfo: StateFlow<LocationInfo> = _locationInfo.asStateFlow()

    private var isTracking = false

    @SuppressLint("MissingPermission")
    fun start() {
        if (isTracking) return
        isTracking = true

        // Seed immediately with best last known location for fast True North lock
        val bestLastKnown = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.FUSED_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).mapNotNull { provider ->
            runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }

        if (bestLastKnown != null) {
            updateFromLocation(bestLastKnown)
        }

        // Request live updates from GPS and Network providers if available
        requestProviderUpdates(LocationManager.GPS_PROVIDER, 2000L, 1f)
        requestProviderUpdates(LocationManager.NETWORK_PROVIDER, 5000L, 10f)
    }

    @SuppressLint("MissingPermission")
    private fun requestProviderUpdates(provider: String, minTimeMs: Long, minDistanceM: Float) {
        runCatching {
            if (locationManager.isProviderEnabled(provider)) {
                locationManager.requestLocationUpdates(
                    provider,
                    minTimeMs,
                    minDistanceM,
                    this,
                    Looper.getMainLooper()
                )
            }
        }
    }

    fun stop() {
        if (!isTracking) return
        isTracking = false
        runCatching { locationManager.removeUpdates(this) }
    }

    override fun onLocationChanged(location: Location) {
        updateFromLocation(location)
    }

    @Deprecated("Deprecated in Android API 29")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

    override fun onProviderEnabled(provider: String) {
        if (isTracking) {
            requestProviderUpdates(provider, 2000L, 1f)
        }
    }

    override fun onProviderDisabled(provider: String) = Unit

    private fun updateFromLocation(location: Location) {
        val geoField = GeomagneticField(
            location.latitude.toFloat(),
            location.longitude.toFloat(),
            location.altitude.toFloat(),
            location.time.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
        _locationInfo.value = LocationInfo(
            latitude = location.latitude,
            longitude = location.longitude,
            altitudeMeters = location.altitude,
            horizontalAccuracyMeters = location.accuracy,
            declinationDegrees = geoField.declination,
            hasFix = true,
            provider = location.provider ?: "GPS"
        )
    }
}

package com.itq.fasteat

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

object CampusGeofenceHelper {
    // Coordenadas de referencia del Campus ITQ (ajusta al punto exacto de tu campus)
    const val CAMPUS_LAT = 20.5936
    const val CAMPUS_LNG = -100.4095
    const val MAX_DISTANCE_KM = 3.0

    @SuppressLint("MissingPermission")
    suspend fun getDistanceToCampusKm(context: Context): Double? {
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            val location: Location? = client.lastLocation.await()
                ?: client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()

            location?.let { loc ->
                val results = FloatArray(1)
                Location.distanceBetween(
                    loc.latitude,
                    loc.longitude,
                    CAMPUS_LAT,
                    CAMPUS_LNG,
                    results
                )
                results[0] / 1000.0
            }
        } catch (_: Exception) {
            null
        }
    }

    fun isWithinCampusRadius(distanceKm: Double?): Boolean =
        distanceKm != null && distanceKm < MAX_DISTANCE_KM
}

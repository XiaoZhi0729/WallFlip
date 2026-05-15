package com.xz.wallflip.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

object LocationHelper {
    private const val CURRENT_LOCATION_TIMEOUT_MS = 10_000L
    private const val LOCATION_FRESHNESS_MS = 10 * 60 * 1000L

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): Location? {
        if (!PermissionHelper.hasLocationPermission(context)) {
            return null
        }

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = enabledProviders(locationManager)
        if (providers.isEmpty()) {
            return null
        }

        val lastKnown = getBestLastKnownLocation(locationManager, providers)
        if (lastKnown != null && System.currentTimeMillis() - lastKnown.time < LOCATION_FRESHNESS_MS) {
            return lastKnown
        }

        val hasBackgroundPermission = PermissionHelper.hasBackgroundLocationPermission(context)
        if (!hasBackgroundPermission) {
            return lastKnown
        }

        val currentLocation = withTimeoutOrNull(CURRENT_LOCATION_TIMEOUT_MS) {
            getFreshLocation(locationManager, providers)
        }

        return currentLocation ?: lastKnown
    }

    private fun enabledProviders(locationManager: LocationManager): List<String> {
        return listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).filter { locationManager.isProviderEnabled(it) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFreshLocation(
        locationManager: LocationManager,
        providers: List<String>
    ): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return null
        }

        for (provider in providers) {
            val location = suspendCancellableCoroutine<Location?> { continuation ->
                val cancellationSignal = CancellationSignal()
                continuation.invokeOnCancellation { cancellationSignal.cancel() }
                locationManager.getCurrentLocation(
                    provider,
                    cancellationSignal,
                    { command -> command.run() }
                ) { currentLocation ->
                    if (continuation.isActive) {
                        continuation.resume(currentLocation)
                    }
                }
            }
            if (location != null) {
                return location
            }
        }

        return null
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(
        locationManager: LocationManager,
        providers: List<String>
    ): Location? {
        var bestLocation: Location? = null
        for (provider in providers) {
            val location = locationManager.getLastKnownLocation(provider)
            if (location != null && (bestLocation == null || location.accuracy < bestLocation.accuracy)) {
                bestLocation = location
            }
        }
        return bestLocation
    }
}

package com.xz.wallflip.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.util.Log
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

object LocationHelper {
    private const val TAG = "LocationHelper"
    private const val CURRENT_LOCATION_TIMEOUT_MS = 10_000L
    private const val LOCATION_FRESHNESS_MS = 10 * 60 * 1000L

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): Location? {
        if (!PermissionHelper.hasLocationPermission(context)) {
            Log.w(TAG, "getCurrentLocation: no location permission")
            return null
        }

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = enabledProviders(locationManager)
        if (providers.isEmpty()) {
            Log.w(TAG, "getCurrentLocation: no enabled location providers")
            return null
        }

        val lastKnown = getBestLastKnownLocation(locationManager, providers)
        val isFresh = lastKnown != null &&
                      System.currentTimeMillis() - lastKnown.time < LOCATION_FRESHNESS_MS

        if (isFresh) {
            Log.d(TAG, "getCurrentLocation: using fresh cached location (age=${System.currentTimeMillis() - lastKnown!!.time}ms)")
            return lastKnown
        }

        val hasBackgroundPermission = PermissionHelper.hasBackgroundLocationPermission(context)
        if (!hasBackgroundPermission) {
            Log.i(TAG, "getCurrentLocation: no background permission, using cached location")
            return lastKnown
        }

        val currentLocation = withTimeoutOrNull(CURRENT_LOCATION_TIMEOUT_MS) {
            getFreshLocation(locationManager, providers)
        }

        if (currentLocation != null) {
            Log.d(TAG, "getCurrentLocation: got fresh location")
            return currentLocation
        }

        if (lastKnown != null) {
            Log.i(TAG, "getCurrentLocation: timeout getting fresh location, using cached (age=${System.currentTimeMillis() - lastKnown.time}ms)")
        } else {
            Log.w(TAG, "getCurrentLocation: no location available")
        }

        return lastKnown
    }

    private fun enabledProviders(locationManager: LocationManager): List<String> {
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).filter { locationManager.isProviderEnabled(it) }

        Log.d(TAG, "enabledProviders: $providers")
        return providers
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFreshLocation(
        locationManager: LocationManager,
        providers: List<String>
    ): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            Log.d(TAG, "getFreshLocation: API < 30, not supported")
            return null
        }

        for (provider in providers) {
            try {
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
                    Log.d(TAG, "getFreshLocation: got location from $provider")
                    return location
                }
            } catch (e: Exception) {
                Log.w(TAG, "getFreshLocation: error from $provider", e)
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

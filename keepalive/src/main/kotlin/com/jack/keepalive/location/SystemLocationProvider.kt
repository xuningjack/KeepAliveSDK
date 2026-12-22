package com.jack.keepalive.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.jack.keepalive.KeepAliveLogger
import com.jack.keepalive.util.AppLifecycleMonitor
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 基于 Android 原生 LocationManager 的合规低功耗定位保活默认实现。
 * 严格校验运行时定位权限及 Android 10+ 后台定位权限，未授权时安全跳过绝不越权或抛异常。
 */
class SystemLocationProvider : ILocationKeepAliveProvider {

    private val running = AtomicBoolean(false)
    private var locationManager: LocationManager? = null
    private var activeListener: LocationListener? = null

    @SuppressLint("MissingPermission")
    override fun startLocationUpdates(
        context: Context,
        minIntervalMillis: Long,
        listener: (Location) -> Unit
    ) {
        if (running.get()) return
        val appContext = context.applicationContext
        if (!hasRequiredLocationPermission(appContext)) {
            KeepAliveLogger.i(TAG, "skip location updates: required location permission not granted")
            return
        }

        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val provider = when {
            lm.isProviderEnabled(LocationManager.PASSIVE_PROVIDER) -> LocationManager.PASSIVE_PROVIDER
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> {
                KeepAliveLogger.i(TAG, "skip location updates: no passive/network provider enabled")
                return
            }
        }

        val androidListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                listener(location)
            }

            @Deprecated("Deprecated in Android API 29")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        try {
            lm.requestLocationUpdates(
                provider,
                minIntervalMillis.coerceAtLeast(60_000L),
                100f,
                androidListener,
                Looper.getMainLooper()
            )
            locationManager = lm
            activeListener = androidListener
            running.set(true)
            KeepAliveLogger.i(TAG, "started system location updates via provider=$provider")
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
        }
    }

    override fun stopLocationUpdates() {
        if (!running.compareAndSet(true, false)) return
        try {
            activeListener?.let { listener ->
                locationManager?.removeUpdates(listener)
            }
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
        } finally {
            activeListener = null
            locationManager = null
        }
    }

    override fun isRunning(): Boolean = running.get()

    private fun hasRequiredLocationPermission(context: Context): Boolean {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            return false
        }
        if (!AppLifecycleMonitor.isForeground() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasBg = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasBg) {
                return false
            }
        }
        return true
    }

    companion object {
        private const val TAG = "SystemLocationProvider"
    }
}

package com.example.day34

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

/**
 * 骑行记录 App 的低功耗定位策略示例。
 * 根据应用前后台状态自动切换定位精度与频率，
 * 后台时启用批量定位（setMaxWaitTime）以减少硬件唤醒次数。
 */
class LocationOptimizer(context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private var locationCallback: LocationCallback? = null

    @SuppressLint("MissingPermission")
    fun startTracking(callback: (lat: Double, lng: Double) -> Unit) {
        stopTracking()

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            1000L // 前台每秒更新
        ).apply {
            setWaitForAccurateLocation(false)
            setMinUpdateIntervalMillis(500L)
        }.build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let {
                    callback(it.latitude, it.longitude)
                }
            }
        }

        fusedClient.requestLocationUpdates(
            request,
            locationCallback!!,
            Looper.getMainLooper()
        )
    }

    @SuppressLint("MissingPermission")
    fun enterBackgroundBatchMode(callback: (lat: Double, lng: Double) -> Unit) {
        stopTracking()

        val request = LocationRequest.Builder(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            30000L // 后台每 30 秒一次
        ).apply {
            setMaxUpdateDelayMillis(300000L) // 批量等待最多 5 分钟
            setMinUpdateIntervalMillis(30000L)
        }.build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let {
                    callback(it.latitude, it.longitude)
                }
            }
        }

        fusedClient.requestLocationUpdates(
            request,
            locationCallback!!,
            Looper.getMainLooper()
        )
    }

    fun stopTracking() {
        locationCallback?.let {
            fusedClient.removeLocationUpdates(it)
            locationCallback = null
        }
    }
}

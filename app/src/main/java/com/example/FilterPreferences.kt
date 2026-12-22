package com.example

import android.content.Context
import android.content.SharedPreferences

class FilterPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("rapido_captain_filters", Context.MODE_PRIVATE)

    fun getMinFare(): Int = prefs.getInt("min_fare", 40)
    fun setMinFare(fare: Int) = prefs.edit().putInt("min_fare", fare).apply()

    fun getMaxPickupKm(): Double = prefs.getFloat("max_pickup_km", 1.0f).toDouble()
    fun setMaxPickupKm(km: Double) = prefs.edit().putFloat("max_pickup_km", km.toFloat()).apply()

    fun getAllowShareRide(): Boolean = prefs.getBoolean("allow_share_ride", false)
    fun setAllowShareRide(allow: Boolean) = prefs.edit().putBoolean("allow_share_ride", allow).apply()

    fun getAutoAcceptDelayMs(): Long = prefs.getLong("auto_accept_delay_ms", 150L)
    fun setAutoAcceptDelayMs(delay: Long) = prefs.edit().putLong("auto_accept_delay_ms", delay).apply()

    fun getWakeScreenOnOrder(): Boolean = prefs.getBoolean("wake_screen_on_order", true)
    fun setWakeScreenOnOrder(wake: Boolean) = prefs.edit().putBoolean("wake_screen_on_order", wake).apply()

    fun getKeepScreenAwake(): Boolean = prefs.getBoolean("keep_screen_awake", true)
    fun setKeepScreenAwake(awake: Boolean) = prefs.edit().putBoolean("keep_screen_awake", awake).apply()
}

package com.example

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.util.Log

object WakeLockManager {
    private const val TAG = "WakeLockManager"
    private var wakeLock: PowerManager.WakeLock? = null

    fun wakeUpScreen(context: Context, durationMs: Long = 12000) {
        try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            releaseWakeLock()

            val flags = PowerManager.FULL_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE

            wakeLock = powerManager.newWakeLock(flags, "RapidoAutoAccept:ScreenWakeAccept").apply {
                setReferenceCounted(false)
                acquire(durationMs)
            }

            Log.d(TAG, "Screen powered ON from sleep mode successfully for $durationMs ms")

            val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val activity = context as? Activity
                if (activity != null) {
                    keyguardManager.requestDismissKeyguard(activity, object : KeyguardManager.KeyguardDismissCallback() {
                        override fun onDismissSucceeded() {
                            Log.d(TAG, "Keyguard dismissed successfully - Ready to tap Accept")
                        }
                    })
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to wake up screen from sleep mode", e)
        }
    }

    fun acquireCpuKeepAwake(context: Context) {
        try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val partialLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "RapidoAutoAccept:BackgroundKeepAwake"
            )
            partialLock.acquire()
            Log.d(TAG, "CPU KeepAwake acquired - Android will not put assistant to sleep")
        } catch (e: Exception) {
            Log.e(TAG, "Error acquiring partial wake lock", e)
        }
    }

    fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
                wakeLock = null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing wakelock", e)
        }
    }
}

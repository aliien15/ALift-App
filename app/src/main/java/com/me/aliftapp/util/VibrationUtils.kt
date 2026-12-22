package com.me.aliftapp.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object VibrationUtils {
    fun vibrate(context: Context) {
        val vibrator =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                context.getSystemService(Vibrator::class.java)
            }

        if (vibrator?.hasVibrator() != true) {
            return
        }

        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 200L, 100L, 200L), -1))
    }
}

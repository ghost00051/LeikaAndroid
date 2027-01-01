package ru.checktheplants.leika.core

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager


@SuppressLint("InlinedApi")
class Haptics(context: Context) {
    private val appContext = context.applicationContext

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    fun tick() = vibratePredefined(
        predefined = VibrationEffect.EFFECT_TICK,
        fallbackMs = 12L,
        fallbackAmplitude = 80
    )

    fun click() = vibratePredefined(
        predefined = VibrationEffect.EFFECT_CLICK,
        fallbackMs = 22L,
        fallbackAmplitude = VibrationEffect.DEFAULT_AMPLITUDE
    )

    fun success() = vibrate(longArrayOf(0L, 35L))

    fun error() = vibrate(longArrayOf(0L, 70L, 70L, 70L))

    private fun vibrate(pattern: LongArray) {
        val device = vibrator ?: return
        runCatching {
            if (!device.hasVibrator()) return
            device.vibrate(VibrationEffect.createWaveform(pattern, -1))
        }
    }

    private fun vibratePredefined(
        predefined: Int,
        fallbackMs: Long,
        fallbackAmplitude: Int
    ) {
        val device = vibrator ?: return
        val result = runCatching {
            if (!device.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                device.vibrate(VibrationEffect.createPredefined(predefined))
            } else {
                device.vibrate(VibrationEffect.createOneShot(fallbackMs, fallbackAmplitude))
            }
        }
        if (result.isFailure) {
            runCatching {
                device.vibrate(VibrationEffect.createOneShot(fallbackMs, fallbackAmplitude))
            }
        }
    }
}

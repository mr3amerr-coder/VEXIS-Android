package com.vexis.game.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.vexis.game.engine.GameEvent

class HapticsEngine(context: Context) {

    @Volatile
    var enabled: Boolean = true

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun trigger(event: GameEvent) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = when (event) {
                    GameEvent.RING_SWITCH -> VibrationEffect.createOneShot(14, 70)
                    GameEvent.REVERSE_ORBIT -> VibrationEffect.createOneShot(18, 90)
                    GameEvent.NODE_COLLECT -> VibrationEffect.createOneShot(16, 110)
                    GameEvent.GRAZE -> VibrationEffect.createWaveform(longArrayOf(0, 14, 24, 18), intArrayOf(0, 160, 0, 210), -1)
                    GameEvent.NOVA_SHATTER -> VibrationEffect.createOneShot(55, 240)
                    GameEvent.PHASE_UP -> VibrationEffect.createOneShot(32, 160)
                    GameEvent.CRASH -> VibrationEffect.createOneShot(85, 255)
                }
                v.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(20)
            }
        } catch (_: Exception) {
            // Safe fallback on devices restricting vibration
        }
    }
}

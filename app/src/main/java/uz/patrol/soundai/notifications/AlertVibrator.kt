package uz.patrol.soundai.notifications

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object AlertVibrator {
    /** Ogohlantirish naqshi: qisqa-qisqa-uzun. */
    private val PATTERN = longArrayOf(0, 400, 200, 400, 200, 800)

    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    /** @return tebranish bajarildimi. */
    fun vibrateAlert(context: Context): Boolean {
        val v = vibrator(context) ?: return false
        if (!v.hasVibrator()) return false
        return try {
            v.vibrate(VibrationEffect.createWaveform(PATTERN, -1))
            true
        } catch (e: Exception) {
            false
        }
    }
}

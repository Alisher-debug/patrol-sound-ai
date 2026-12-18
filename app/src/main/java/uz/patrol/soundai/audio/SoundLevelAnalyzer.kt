package uz.patrol.soundai.audio

import kotlin.math.log10
import kotlin.math.sqrt

/**
 * PCM buferidan taxminiy ovoz darajasini hisoblaydi.
 *
 * MUHIM: telefon mikrofoni kalibrlangan SPL bermaydi. Biz dBFS (raqamli to'liq shkalaga
 * nisbatan) qiymatini hisoblab, unga [REFERENCE_OFFSET_DB] va foydalanuvchi kalibrlash
 * ofsetini qo'shamiz. Natija — "Taxminiy dB", professional dB(A) emas.
 */
class SoundLevelAnalyzer(private val smoothing: Float = 0.3f) {

    companion object {
        /** Odatiy smartfon mikrofoni uchun dBFS -> taxminiy dB SPL ga yaqinlashtirish. */
        const val REFERENCE_OFFSET_DB = 90f
        const val MIN_DB = 0f
        const val MAX_DB = 130f

        /** Normallashtirilgan RMS (0..1). DC siljish olib tashlanadi. */
        fun rms(buffer: ShortArray, count: Int): Double {
            if (count <= 0) return 0.0
            var mean = 0.0
            for (i in 0 until count) mean += buffer[i]
            mean /= count
            var sum = 0.0
            for (i in 0 until count) {
                val s = (buffer[i] - mean) / 32768.0
                sum += s * s
            }
            return sqrt(sum / count)
        }

        fun dbfs(rms: Double): Double = if (rms <= 1e-9) -120.0 else 20.0 * log10(rms)

        fun estimateDb(rms: Double, calibrationOffsetDb: Float): Float =
            (dbfs(rms) + REFERENCE_OFFSET_DB + calibrationOffsetDb).toFloat().coerceIn(MIN_DB, MAX_DB)
    }

    private var smoothed: Float? = null

    /** Silliqlangan (eksponensial o'rtacha) taxminiy dB qaytaradi. */
    fun process(buffer: ShortArray, count: Int, calibrationOffsetDb: Float): Float =
        smooth(estimateDb(rms(buffer, count), calibrationOffsetDb))

    fun smooth(value: Float): Float {
        val prev = smoothed
        val next = if (prev == null) value else prev + smoothing * (value - prev)
        smoothed = next
        return next
    }

    fun reset() { smoothed = null }
}

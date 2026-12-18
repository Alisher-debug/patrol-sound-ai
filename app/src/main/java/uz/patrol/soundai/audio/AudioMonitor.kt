package uz.patrol.soundai.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import uz.patrol.soundai.domain.model.MonitorError
import kotlin.math.max

/**
 * AudioRecord orqali mikrofondan PCM o'qiydi va faqat taxminiy dB qiymatlarini chiqaradi.
 * Xom audio hech qachon saqlanmaydi va hech qayerga yuborilmaydi.
 */
class AudioMonitor(private val context: Context) {

    companion object {
        const val SAMPLE_RATE = 16_000
        private const val CHANNEL = AudioFormat.CHANNEL_IN_MONO
        private const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        /** 100 ms lik kadr -> soniyasiga ~10 ta o'lchov. */
        private const val FRAME_SAMPLES = SAMPLE_RATE / 10
        private const val MAX_CONSECUTIVE_READ_ERRORS = 20
    }

    /** Joriy AudioRecord sessiya ID si (qo'ng'iroq/to'xtatilishni aniqlash uchun). */
    @Volatile
    var audioSessionId: Int = 0
        private set

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun createRecord(bufferSize: Int): AudioRecord? {
        // VOICE_RECOGNITION odatda kamroq avtomatik kuchaytirish (AGC) ishlatadi — o'lchov uchun yaxshiroq.
        val sources = intArrayOf(MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC)
        for (src in sources) {
            val record = try {
                AudioRecord(src, SAMPLE_RATE, CHANNEL, ENCODING, bufferSize)
            } catch (e: IllegalArgumentException) {
                null
            } catch (e: SecurityException) {
                throw MicrophoneException(MonitorError.PERMISSION_DENIED, e)
            }
            if (record != null && record.state == AudioRecord.STATE_INITIALIZED) return record
            record?.release()
        }
        return null
    }

    /**
     * Sovuq oqim: yig'ilganda mikrofonni ochadi, bekor qilinganda AudioRecord'ni bo'shatadi.
     * @param calibrationOffset har bir o'lchovda joriy kalibrlash ofsetini qaytaradi.
     */
    fun levels(calibrationOffset: () -> Float): Flow<Float> = flow {
        if (!hasPermission()) throw MicrophoneException(MonitorError.PERMISSION_DENIED)

        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL, ENCODING)
        if (minBuffer <= 0) throw MicrophoneException(MonitorError.MIC_UNAVAILABLE)
        val bufferSize = max(minBuffer, FRAME_SAMPLES * 2 * 2)

        val record = createRecord(bufferSize) ?: throw MicrophoneException(MonitorError.MIC_UNAVAILABLE)
        audioSessionId = record.audioSessionId
        val analyzer = SoundLevelAnalyzer()
        val buffer = ShortArray(FRAME_SAMPLES)

        try {
            try {
                record.startRecording()
            } catch (e: IllegalStateException) {
                throw MicrophoneException(MonitorError.MIC_UNAVAILABLE, e)
            }
            if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                // Masalan, boshqa ilova mikrofonni band qilgan yoki qo'ng'iroq davom etmoqda.
                throw MicrophoneException(MonitorError.MIC_UNAVAILABLE)
            }
            var errors = 0
            while (currentCoroutineContext().isActive) {
                val read = record.read(buffer, 0, buffer.size)
                if (read > 0) {
                    errors = 0
                    emit(analyzer.process(buffer, read, calibrationOffset()))
                } else {
                    errors++
                    if (read == AudioRecord.ERROR_DEAD_OBJECT || errors > MAX_CONSECUTIVE_READ_ERRORS) {
                        throw MicrophoneException(MonitorError.MIC_UNAVAILABLE)
                    }
                    delay(50)
                }
            }
        } finally {
            try { record.stop() } catch (_: IllegalStateException) { }
            record.release()
            audioSessionId = 0
        }
    }.flowOn(Dispatchers.IO)
}

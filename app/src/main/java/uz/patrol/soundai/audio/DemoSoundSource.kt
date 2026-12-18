package uz.patrol.soundai.audio

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * DEMO rejimi: mikrofonsiz simulyatsiya qilingan qiymatlar.
 * Taxminan har 25 soniyada 5–7 soniyalik baland shovqin "portlashi" hosil qilinadi,
 * shunda ogohlantirish mexanizmini sinab ko'rish mumkin.
 */
object DemoSoundSource {
    fun levels(calibrationOffset: () -> Float): Flow<Float> = flow {
        val analyzer = SoundLevelAnalyzer(smoothing = 0.35f)
        var t = 0
        while (true) {
            val seconds = t / 10.0
            val cycle = seconds % 25.0
            val base = 48.0 + 6.0 * sin(seconds * 2 * PI / 9.0) + Random.nextDouble(-3.0, 3.0)
            val burst = when {
                cycle in 14.0..15.0 -> 12.0 + (cycle - 14.0) * 14.0       // ko'tarilish
                cycle in 15.0..20.5 -> 28.0 + Random.nextDouble(-4.0, 8.0) // baland
                else -> 0.0
            }
            val value = (base + burst + calibrationOffset()).toFloat()
                .coerceIn(SoundLevelAnalyzer.MIN_DB, SoundLevelAnalyzer.MAX_DB)
            emit(analyzer.smooth(value))
            t++
            delay(100)
        }
    }
}

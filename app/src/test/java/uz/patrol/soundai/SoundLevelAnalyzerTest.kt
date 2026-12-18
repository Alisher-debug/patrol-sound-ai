package uz.patrol.soundai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.patrol.soundai.audio.SoundLevelAnalyzer
import kotlin.math.PI
import kotlin.math.sin

class SoundLevelAnalyzerTest {
    @Test fun silenceIsMinimum() {
        val buf = ShortArray(1600)
        assertEquals(0.0, SoundLevelAnalyzer.rms(buf, buf.size), 1e-9)
    }

    @Test fun fullScaleSineIsAboutMinus3Dbfs() {
        val buf = ShortArray(1600) { (32767 * sin(2 * PI * 1000 * it / 16000.0)).toInt().toShort() }
        val dbfs = SoundLevelAnalyzer.dbfs(SoundLevelAnalyzer.rms(buf, buf.size))
        assertEquals(-3.01, dbfs, 0.1)
    }

    @Test fun calibrationOffsetIsApplied() {
        val buf = ShortArray(1600) { (3000 * sin(2 * PI * 440 * it / 16000.0)).toInt().toShort() }
        val rms = SoundLevelAnalyzer.rms(buf, buf.size)
        val a = SoundLevelAnalyzer.estimateDb(rms, 0f)
        val b = SoundLevelAnalyzer.estimateDb(rms, 5f)
        assertEquals(5f, b - a, 0.01f)
    }

    @Test fun louderSignalGivesHigherLevel() {
        val quiet = ShortArray(1600) { (500 * sin(it * 0.3)).toInt().toShort() }
        val loud = ShortArray(1600) { (15000 * sin(it * 0.3)).toInt().toShort() }
        val q = SoundLevelAnalyzer.estimateDb(SoundLevelAnalyzer.rms(quiet, 1600), 0f)
        val l = SoundLevelAnalyzer.estimateDb(SoundLevelAnalyzer.rms(loud, 1600), 0f)
        assertTrue(l > q + 25f)
    }
}

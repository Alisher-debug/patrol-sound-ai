package uz.patrol.soundai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.patrol.soundai.domain.model.AlertSeverity
import uz.patrol.soundai.domain.model.NoiseStatus
import uz.patrol.soundai.domain.model.statusFor
import uz.patrol.soundai.domain.usecase.AlertEngine

class AlertEngineTest {
    private fun engine() = AlertEngine(thresholdDb = 70f, minDurationMs = 2_000, cooldownMs = 30_000)

    /** 100 ms qadam bilan doimiy daraja beradi, ogohlantirishlar sonini qaytaradi. */
    private fun AlertEngine.feed(level: Float, fromMs: Long, toMs: Long): List<AlertEngine.Decision.Trigger> =
        (fromMs..toMs step 100).mapNotNull { process(level, it) as? AlertEngine.Decision.Trigger }

    @Test fun noAlertBelowThreshold() {
        assertTrue(engine().feed(65f, 0, 10_000).isEmpty())
    }

    @Test fun alertAfterTwoSecondsAbove() {
        val e = engine()
        assertTrue(e.feed(75f, 0, 1_900).isEmpty())
        val t = e.feed(75f, 2_000, 2_000)
        assertEquals(1, t.size)
        assertEquals(2_000L, t[0].durationAboveMs)
        assertEquals(AlertSeverity.WARNING, t[0].severity)
    }

    @Test fun timerResetsWhenLevelDrops() {
        val e = engine()
        e.feed(75f, 0, 1_500)
        e.process(60f, 1_600)
        assertTrue(e.feed(75f, 1_700, 3_600).isEmpty())
        assertEquals(1, e.feed(75f, 3_700, 3_700).size)
    }

    @Test fun cooldownPreventsRepeatedAlerts() {
        val e = engine()
        val alerts = e.feed(80f, 0, 40_000)
        // 2 s da birinchi, 32 s da ikkinchi
        assertEquals(2, alerts.size)
    }

    @Test fun criticalSeverityWhenTenDbAbove() {
        val t = engine().feed(85f, 0, 2_000)
        assertEquals(AlertSeverity.CRITICAL, t.single().severity)
    }

    @Test fun statusMapping() {
        assertEquals(NoiseStatus.NORMAL, statusFor(60f, 70f))
        assertEquals(NoiseStatus.WARNING, statusFor(66f, 70f))
        assertEquals(NoiseStatus.CRITICAL, statusFor(70f, 70f))
    }
}

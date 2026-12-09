package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.domain.ai.ExportConfig
import com.example.mymenuapp.domain.ai.Granularity
import com.example.mymenuapp.domain.ai.MetricType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The consent must name what is copied; it used to promise set notes the app cannot write. */
class AiExportPrivacyTextTest {

    @Test
    fun `the prompt consent names only the sections that are included`() {
        val body = promptDisclosure(ExportConfig(includedMetrics = setOf(MetricType.Recovery)))

        assertTrue(body, body.contains("sleep, stress and bodyweight"))
        assertFalse(body, body.contains("exercise notes"))
        assertFalse(body, body.contains("e1RM trends"))
        assertFalse(body, body.contains("Nothing leaves the app"))
    }

    @Test
    fun `exercise notes are named when notes are included`() {
        val body = promptDisclosure(ExportConfig(includedMetrics = setOf(MetricType.Notes)))

        assertTrue(body, body.contains("exercise notes"))
    }

    @Test
    fun `the consent never promises set notes`() {
        MetricType.entries.forEach { metric ->
            val body = promptDisclosure(ExportConfig(includedMetrics = setOf(metric)))

            assertFalse("set notes do not exist: $body", body.contains("set notes"))
        }
    }

    @Test
    fun `the granularity decides how much of the log is copied`() {
        assertTrue(
            promptDisclosure(ExportConfig(granularity = Granularity.Raw))
                .contains("every logged set")
        )
        assertTrue(
            promptDisclosure(ExportConfig(granularity = Granularity.Insight))
                .contains("weekly summary")
        )
    }

    @Test
    fun `the csv consent names the scope in one line`() {
        val body = csvDisclosure()

        assertEquals("Every logged set with session context, as CSV", body)
    }

    @Test
    fun `full prompt consent groups disclosures into three sections`() {
        val body = promptDisclosure(ExportConfig())

        assertTrue(body, body.contains("• Workouts:"))
        assertTrue(body, body.contains("• Trends & notes:"))
        assertTrue(body, body.contains("• Program & recovery:"))
    }
}

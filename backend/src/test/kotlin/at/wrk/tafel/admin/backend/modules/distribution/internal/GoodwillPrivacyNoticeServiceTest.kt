package at.wrk.tafel.admin.backend.modules.distribution.internal

import at.wrk.tafel.admin.backend.common.pdf.PDFService
import at.wrk.tafel.admin.backend.config.properties.TafelAdminProperties
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.Period
import java.time.ZoneId

class GoodwillPrivacyNoticeServiceTest {

    private val clock: Clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneId.of("UTC"))
    private val properties = TafelAdminProperties()

    // A real PDFService, so the stylesheet is actually rendered.
    private val service = GoodwillPrivacyNoticeService(PDFService(), properties, clock)

    @Test
    fun `renders on one page with the default retention period`() {
        val pdfBytes = service.generatePrivacyNoticePdf()

        Loader.loadPDF(pdfBytes).use { document ->
            assertThat(document.numberOfPages).isEqualTo(1)

            val text = PDFTextStripper().getText(document).replace(Regex("\\s+"), " ")
            assertThat(text).contains("Datenschutzerklärung für Kulanzpakete")
            assertThat(text).contains("Stand 18.12.2026")
            assertThat(text).contains("werden nach 1 Jahr, gerechnet ab dem Tag der Ausgabe, automatisch gelöscht")
            assertThat(text).contains("Widerspruchsrecht")
            assertThat(text).contains("datenschutz@wrk.at")
        }
    }

    @Test
    fun `states the configured retention period`() {
        properties.goodwillDeletion.retentionTime = Period.ofMonths(6)

        Loader.loadPDF(service.generatePrivacyNoticePdf()).use { document ->
            assertThat(PDFTextStripper().getText(document)).contains("6 Monaten")
        }
    }
}

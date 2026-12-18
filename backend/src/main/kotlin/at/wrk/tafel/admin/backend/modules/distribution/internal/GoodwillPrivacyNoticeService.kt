package at.wrk.tafel.admin.backend.modules.distribution.internal

import at.wrk.tafel.admin.backend.common.pdf.PDFService
import at.wrk.tafel.admin.backend.common.retention.RetentionPeriodFormatter
import at.wrk.tafel.admin.backend.config.properties.TafelAdminProperties
import at.wrk.tafel.admin.backend.modules.distribution.internal.model.GoodwillPrivacyNoticePdfData
import org.apache.commons.io.IOUtils
import org.springframework.stereotype.Service
import org.springframework.util.MimeTypeUtils
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * The Art. 13 GDPR privacy notice for recipients of a goodwill package ("Kulanzpaket", GDPR gap G30):
 * they are recorded by name and birth date but never sign the customer notice. Informational only
 * and the same for everyone, so it is printed ahead and handed out at check-in - not audit-logged,
 * since nothing in it is anyone's personal data.
 */
@Service
class GoodwillPrivacyNoticeService(
    private val pdfService: PDFService,
    private val tafelAdminProperties: TafelAdminProperties,
    private val clock: Clock,
) {

    companion object {
        private const val LOGO_RESOURCE_PATH = "/assets/logo.png"
        private const val PDF_STYLESHEET_PATH = "/pdf-templates/goodwill-pdf/privacy-notice-document.xsl"
        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    }

    fun generatePrivacyNoticePdf(): ByteArray {
        val data = GoodwillPrivacyNoticePdfData(
            logoContentType = MimeTypeUtils.IMAGE_PNG_VALUE,
            logoBytes = IOUtils.toByteArray(javaClass.getResourceAsStream(LOGO_RESOURCE_PATH)),
            issuedAtDate = LocalDate.now(clock).format(DATE_FORMATTER),
            retentionText = RetentionPeriodFormatter.format(tafelAdminProperties.goodwillDeletion.retentionTime),
        )
        return pdfService.generatePdf(data, PDF_STYLESHEET_PATH)
    }
}

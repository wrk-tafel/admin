package at.wrk.tafel.admin.backend.modules.distribution.internal.model

import at.wrk.tafel.admin.backend.common.ExcludeFromTestCoverage
import com.fasterxml.jackson.annotation.JsonRootName

/** The XML payload behind `GoodwillPrivacyNoticeService`'s notice PDF - generic, nobody's data. */
@JsonRootName("data")
@ExcludeFromTestCoverage
class GoodwillPrivacyNoticePdfData(
    val logoContentType: String,
    val logoBytes: ByteArray,
    val issuedAtDate: String,
    val retentionText: String,
)

package at.wrk.tafel.admin.backend.modules.distribution.internal.model

import at.wrk.tafel.admin.backend.common.ExcludeFromTestCoverage
import java.time.LocalDate

/**
 * Who received a goodwill package ("Kulanzpaket") - not a registered customer, so only as much as
 * check-in needs to recognise them the next time: the name and, when known, the birth date.
 */
@ExcludeFromTestCoverage
data class GoodwillRecipient(
    val firstname: String,
    val lastname: String,
    val birthDate: LocalDate? = null,
)

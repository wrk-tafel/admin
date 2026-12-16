package at.wrk.tafel.admin.backend.database.model.household

import java.time.LocalDate

/** One registered person found by [HouseholdRepository.findPersonsMatchingGoodwillRecipient]. */
interface GoodwillCustomerMatchRow {
    /** The business household number - the customer number check-in takes. */
    val householdId: Long
    val firstname: String?
    val lastname: String?
    val birthDate: LocalDate?
    val mainPerson: Boolean
    val validUntil: LocalDate
    val locked: Boolean

    /** The name is the same as the one looked up (case and word order aside), not only similar. */
    val exactName: Boolean

    /** The birth date is the same as the one looked up. */
    val sameBirthDate: Boolean?
}

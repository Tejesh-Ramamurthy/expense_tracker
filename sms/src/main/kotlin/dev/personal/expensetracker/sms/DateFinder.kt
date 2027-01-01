package dev.personal.expensetracker.sms

import java.time.DateTimeException
import java.time.LocalDate

/** Finds the payment date in the text, falling back to the day the SMS arrived. */
internal object DateFinder {
    private const val MONTHS = "janfebmaraprmayjunjulaugsepoctnovdec"
    private val YEAR_FIRST = Regex("""(?<!\d)(20\d{2})[-/:](\d{1,2})[-/:](\d{1,2})(?!\d)""")
    private val DAY_FIRST = Regex("""(?<!\d)(\d{1,2})[-/.](\d{1,2})[-/.](20\d{2}|\d{2})(?!\d)""")
    private val NAMED_MONTH =
        Regex("""(?<!\d)(\d{1,2})[- /]?(${MONTHS.chunked(3).joinToString("|")})[a-z]*[- /]?(20\d{2}|\d{2})(?!\d)""", RegexOption.IGNORE_CASE)

    fun find(text: String, received: LocalDate): LocalDate {
        val dates = YEAR_FIRST.findAll(text).map { (_, y, m, d) -> date(y, m.toInt(), d) } +
            DAY_FIRST.findAll(text).map { (_, d, m, y) -> date(y, m.toInt(), d) } +
            NAMED_MONTH.findAll(text).map { (_, d, m, y) -> date(y, MONTHS.indexOf(m.lowercase()) / 3 + 1, d) }
        // Banks text about recent payments. Anything else is a due date or a misread number.
        return dates.filterNotNull().firstOrNull { it <= received && it >= received.minusDays(31) } ?: received
    }

    private operator fun MatchResult.component1() = value
    private operator fun MatchResult.component2() = groupValues[1]
    private operator fun MatchResult.component3() = groupValues[2]
    private operator fun MatchResult.component4() = groupValues[3]

    private fun date(year: String, month: Int, day: String): LocalDate? = try {
        LocalDate.of(year.toInt().let { if (it < 100) 2000 + it else it }, month, day.toInt())
    } catch (_: DateTimeException) {
        null
    }
}

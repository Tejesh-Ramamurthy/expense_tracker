package dev.personal.expensetracker.sms

/** Finds who was paid, or who paid, from the wording around the name. */
internal object MerchantFinder {
    fun find(text: String, direction: Direction): String? {
        if (direction == Direction.OUT && CASH.containsMatchIn(text)) return "ATM withdrawal"
        val useful = withoutFooter(text)
        val patterns = if (direction == Direction.OUT) PAID_TO else PAID_BY
        return patterns.firstNotNullOfOrNull { pattern ->
            pattern.findAll(useful).firstNotNullOfOrNull { clean(it.groupValues[1]) }
        }
    }

    /** The facts, without the "not you? call..." help that follows them. */
    fun withoutFooter(text: String): String = text.split(FOOTER, limit = 2).first()

    private fun clean(raw: String): String? = raw
        .substringBefore('@')
        .replace(Regex("\\s+"), " ")
        .replace(rx("""^M/S\.?\s+"""), "")
        .replace(Regex("""-\d+$"""), "")
        .replace(rx("""\s+(?:autopay|mandate)$"""), "")
        .trim(' ', '.', ',', '-', ':', ';')
        .takeIf { it.isNotEmpty() && !OWN_ACCOUNT.containsMatchIn(it) }

    private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

    // A name runs until one of these. A dot only ends it when a space or the end follows (BOOKING.COM).
    private const val END =
        """(?=\s+(?:on|ref|refno|upi|via|from|using|has|is|was|for|by|received)\b|\s*[\n;(]|\.\s|\.?$|\.UPI)"""
    private const val NAME = """([A-Za-z0-9][^\n;(]{0,60}?)"""
    private const val DATE = """\d{1,2}[-/ ]?(?:\d{1,2}|[A-Za-z]{3})[-/ ]?\d{2,4}"""

    private val CASH = rx("""\bwithdrawn\b|\bATM\s+(?:cash|wdl)""")

    /** Help text after the facts, full of numbers and the word "to". */
    private val FOOTER = rx("""\bnot\s+(?:you|u)\b|\bif\s+not\b|\bnot\s+done\s+by\b|\bcall\s+\d|\bsms\s+block|\bconvert\b|\bapply\s+now\b|\bav(?:ai)?l(?:able)?\.?\s*(?:bal|lmt|limit)""")

    /** Names that are really the user's own account or a payment channel. */
    private val OWN_ACCOUNT = rx("""\b(?:a/?c|acc?t|account|your|card|wallet)\b|^(?:neft|imps|upi|rtgs|\d{1,4})$|\bX{2,}\d+""")

    private val PAID_TO = listOf(
        rx("""UPI/P2[AM]/\d+/$NAME$END"""),
        rx("""[;&]\s*$NAME\s+credited\b"""),
        rx("""\bto\s+(?:VPA\s+)?$NAME$END"""),
        rx("""\bat\s+$NAME$END"""),
        rx("""\bon\s+$DATE\s+on\s+$NAME$END"""),
        rx("""\bInfo:?\s*(?:ACH\s+D-\s*)?$NAME$END"""),
        rx("""$DATE[ ,]+\d{2}:\d{2}(?::\d{2})?(?:\s+IST)?\n$NAME$END"""),
        rx("""\b(?:for|towards)\s+$NAME$END"""),
    )

    private val PAID_BY = listOf(
        rx("""\bNEFT\s+Cr-[A-Z0-9]+-([^-\n]+)"""),
        rx("""\bVPA\s+$NAME$END"""),
        rx("""\bfrom\s+$NAME$END"""),
        rx("""\bby\s+$NAME$END"""),
    )
}

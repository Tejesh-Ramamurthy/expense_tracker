package dev.personal.expensetracker.sms

enum class PaymentType {
    UPI,
    DEBIT_CARD,
    CREDIT_CARD,

    /** Bank transfers, auto-debits, cheques and wallets. */
    OTHER,
}

/** Which account a payment used, and how. Anything the message doesn't say is null. */
data class PaymentSource(
    val bank: String? = null,
    /** The last three or four digits, as the bank shows them. */
    val accountDigits: String? = null,
    val type: PaymentType? = null,
)

/** Reads the payment source on its own, so it can never change how amounts or merchants are read. */
object SourceReader {
    fun read(sms: SmsMessage, direction: Direction): PaymentSource {
        val text = sms.body.replace(SECURITY_TIP, " ")
        val facts = MerchantFinder.withoutFooter(text)
        val account = ownAccount(facts, direction)
        return PaymentSource(
            bank = Banks.ofSender(sms.sender) ?: Banks.inText(facts, account?.range?.first),
            accountDigits = account?.groupValues?.get(2)?.takeLast(4),
            type = typeOf(sms.sender, text, facts, direction, account),
        )
    }

    /** The user's own account or card, not the one at the other end of the payment. */
    private fun ownAccount(facts: String, direction: Direction): MatchResult? {
        val all = ACCOUNT_WITH_DIGITS.findAll(facts).toList()
        return all.firstOrNull { YOURS.containsMatchIn(facts.before(it)) }
            ?: all.firstOrNull { !isOtherSide(facts, it, direction) }
    }

    private fun isOtherSide(facts: String, match: MatchResult, direction: Direction): Boolean {
        val before = facts.before(match)
        if (YOURS.containsMatchIn(before)) return false
        return (if (direction == Direction.OUT) PAID_INTO else PAID_FROM).containsMatchIn(before)
    }

    private fun typeOf(sender: String, text: String, facts: String, direction: Direction, account: MatchResult?): PaymentType? {
        val namedCard = NAMED_CARD.findAll(facts).firstOrNull { !isOtherSide(facts, it, direction) }
        val isCard = account?.groupValues?.get(1).equals("card", ignoreCase = true)
        return when {
            namedCard != null ->
                if (namedCard.groupValues[1].equals("credit", ignoreCase = true)) PaymentType.CREDIT_CARD else PaymentType.DEBIT_CARD
            UPI.containsMatchIn(facts) || BLOCK_UPI.containsMatchIn(text) || sender.contains("UPI", ignoreCase = true) -> PaymentType.UPI
            BANK_TRANSFER.containsMatchIn(facts) -> PaymentType.OTHER
            CASH_MACHINE.containsMatchIn(facts) || BLOCK_DEBIT.containsMatchIn(text) -> PaymentType.DEBIT_CARD
            !isCard -> null
            CARD_LIMIT.containsMatchIn(text) || BLOCK_CREDIT.containsMatchIn(text) -> PaymentType.CREDIT_CARD
            WITHDRAWN.containsMatchIn(facts) -> PaymentType.DEBIT_CARD
            else -> null
        }
    }

    private fun String.before(match: MatchResult) = substring(0, match.range.first).takeLast(60)

    private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

    // "A/c XX1234", "Card ending 1234", "account no. 1234" or "HDFC Bank XX1234", but not a date or an amount
    private val ACCOUNT_WITH_DIGITS =
        rx("""\b(a/?c|acc?t|account|card|bank(?=\s*[X*]))\b(?:\s*(?:no\b\.?|number|ending|with|in\b|:|-))*[\sX*.]*(\d{3,})\b(?![-/.]\d)""")
    private val YOURS = rx("""\byour\s+(?:\w+\s+){0,3}$""")
    private val PAID_INTO = rx("""(?<!\bdebited\s)\b(?:to|towards)\s+(?:\w+\s+){0,3}$""")
    private val PAID_FROM = rx("""\b(?:from|by)\s+(?:\w+\s+){0,3}$""")

    private val NAMED_CARD = rx("""\b(credit|debit)\s+card\b(?!\s+(?:bill|payment|dues))""")
    private val UPI = rx("""\b(?:upi|vpa)\b|\w@[a-z]+\b(?!\.\w)""")
    private val BLOCK_UPI = rx("""\bblock\s*upi\b""")
    private val BLOCK_CREDIT = rx("""\bblock\s*cc\b""")
    private val BLOCK_DEBIT = rx("""\bblock\s*dc\b""")
    private val CARD_LIMIT = rx("""\bav(?:ai)?l(?:able)?\.?\s*(?:credit\s+)?(?:lmt|limit)\b""")
    private val BANK_TRANSFER =
        rx("""\b(?:neft|imps|rtgs|n?ach|ecs|emi|cheque|chq|wallet|auto[- ]?debit|standing\s+instruction|net\s?banking)\b""")
    private val CASH_MACHINE = rx("""\bATM\b""")
    private val WITHDRAWN = rx("""\bwithdrawn\b""")
}

private object Banks {
    private class Bank(val name: String, senders: String, inText: String) {
        val sender = Regex(senders, RegexOption.IGNORE_CASE)
        val besideAccount = Regex("""\b(?:$inText)(?:\s+(?:bank|credit|debit|savings|current|salary))*\s*$""", RegexOption.IGNORE_CASE)
        val signature = Regex("""(?:^|[-.\n])\s*(?:$inText)(?:\s+bank)?[\s.]*$""", RegexOption.IGNORE_CASE)
    }

    private val ALL = listOf(
        Bank("HDFC Bank", "HDFC", "HDFC"),
        Bank("SBI", "SBI", "SBI|State Bank of India"),
        Bank("ICICI Bank", "ICICI", "ICICI"),
        Bank("Axis Bank", "AXIS", "Axis"),
        Bank("Kotak Bank", "KOTAK", "Kotak(?: Mahindra)?"),
        Bank("Canara Bank", "CANBNK|CANARA", "Canara"),
        Bank("PNB", "PNB", "PNB|Punjab National"),
        Bank("Bank of Baroda", "BOB|BARODA", "BOB|Bank of Baroda"),
        Bank("Bank of India", "BOIIND|BOITXN", "BOI|Bank of India"),
        Bank("Union Bank", "UNIONB|UBINBK", "Union"),
        Bank("Indian Bank", "INDBNK|INDIANB", "Indian"),
        Bank("Indian Overseas Bank", "IOBCHN|IOBBNK", "IOB|Indian Overseas"),
        Bank("Central Bank", "CENTBK|CBOI", "Central"),
        Bank("IDFC First Bank", "IDFC", "IDFC(?: First)?"),
        Bank("IndusInd Bank", "INDUS", "IndusInd"),
        Bank("Yes Bank", "YESB", "Yes"),
        Bank("Federal Bank", "FEDBNK|FEDERAL|FEDFIB", "Federal"),
        Bank("IDBI Bank", "IDBI", "IDBI"),
        Bank("RBL Bank", "RBLBNK|RBLCRD", "RBL"),
        Bank("AU Bank", "AUBANK|AUBNK|AUSFB", "AU"),
        Bank("Bandhan Bank", "BANDHN|BDNSMS", "Bandhan"),
        Bank("HSBC", "HSBC", "HSBC"),
        Bank("Standard Chartered", "SCBANK|STANCH", "Standard Chartered"),
        Bank("DBS Bank", "DBSBNK|DBSBANK", "DBS"),
        Bank("American Express", "AMEX", "American Express|Amex"),
        Bank("Airtel Payments Bank", "AIRBNK", "Airtel Payments"),
        Bank("Paytm", "PAYTM", "Paytm(?: Payments)?"),
    )

    fun ofSender(sender: String): String? = ALL.firstOrNull { it.sender.containsMatchIn(sender) }?.name

    /** The bank named right before the user's account, or signed at the end. */
    fun inText(facts: String, accountStart: Int?): String? {
        val before = accountStart?.let { facts.substring(0, it).takeLast(60) }
        return (ALL.firstOrNull { before != null && it.besideAccount.containsMatchIn(before) }
            ?: ALL.firstOrNull { it.signature.containsMatchIn(facts.takeLast(60)) })?.name
    }
}

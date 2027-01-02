package dev.personal.expensetracker.sms

import java.math.BigDecimal
import java.security.MessageDigest
import java.time.Duration

/** Turns one SMS into a transaction, or says why it isn't one. */
object SmsReader {
    fun read(sms: SmsMessage): SmsResult {
        if (!sms.sender.any(Char::isLetter)) return skip(SkipReason.PHONE_NUMBER_SENDER)

        // Safety tips ("never share your OTP") would otherwise look like an OTP message.
        val text = sms.body.replace(SECURITY_TIP, " ")
        // What is left once "will be debited", "if already paid" and the like are taken out.
        val done = text.replace(NOT_DONE_YET, " ")
        val moves = MOVE.findAll(done).toList()
        val refund = REFUND.containsMatchIn(done) && CREDITED.containsMatchIn(done)

        skipReason(sms.sender, text, done, moves, refund)?.let { return skip(it) }

        val direction = if (refund || moves.first().isCredit()) Direction.IN else Direction.OUT
        val amount = findAmount(done, moves.first().range) ?: return skip(SkipReason.NOT_UNDERSTOOD)
        val merchant = MerchantFinder.find(done, direction)
        return SmsResult.Found(
            Transaction(
                amountPaise = amount,
                direction = direction,
                merchant = merchant,
                date = DateFinder.find(text, sms.receivedAt.toLocalDate()),
                reference = REFERENCE.find(text)?.groupValues?.drop(1)?.first { it.isNotEmpty() },
                isCardBill = direction == Direction.OUT && isCardBill(done, merchant),
            ),
        )
    }

    private fun skipReason(
        sender: String,
        text: String,
        done: String,
        moves: List<MatchResult>,
        refund: Boolean,
    ): SkipReason? {
        val moved = moves.isNotEmpty()
        val strongMove = STRONG_MOVE.containsMatchIn(done)
        val credited = moved && moves.first().isCredit()
        return when {
            OTP.containsMatchIn(text) -> SkipReason.OTP
            FAILED.containsMatchIn(done) && !refund -> SkipReason.FAILED
            REQUEST.containsMatchIn(text) && !strongMove -> SkipReason.PAYMENT_REQUEST
            DUE.containsMatchIn(text) && !strongMove -> SkipReason.DUE_REMINDER
            sender.endsWith("-P", ignoreCase = true) -> SkipReason.OFFER // the telecom tag for promotional SMS
            OFFER.containsMatchIn(text) && !(moved && ACCOUNT_NUMBER.containsMatchIn(text)) -> SkipReason.OFFER
            !moved -> SkipReason.NOT_A_TRANSACTION
            credited && !refund && BILL_RECEIPT.containsMatchIn(text) -> SkipReason.BILL_RECEIPT
            !ACCOUNT.containsMatchIn(text) -> SkipReason.NOT_A_TRANSACTION
            else -> null
        }
    }

    private fun isCardBill(text: String, merchant: String?): Boolean {
        if (merchant != null && CARD_BILL_APP.matches(merchant)) return true
        val facts = MerchantFinder.withoutFooter(text)
        return BANK_ACCOUNT.containsMatchIn(facts) && CARD_BILL.containsMatchIn(facts)
    }

    /** The amount closest to the word that says money moved, never a balance or limit. */
    private fun findAmount(text: String, move: IntRange): Long? {
        val marked = AMOUNT.findAll(text)
            .filterNot { BALANCE_BEFORE.containsMatchIn(text.substring(0, it.range.first)) }
            .filterNot { BALANCE_AFTER.containsMatchIn(text.substring(it.range.last + 1)) }
            .filterNot { LOAN_BEFORE.containsMatchIn(text.substring(0, it.range.first)) }
            .minByOrNull { distance(it.range, move) }
        // A spend in dollars leaves no rupee amount near it; don't reach across the message for one.
        if (FOREIGN_AMOUNT.containsMatchIn(text)) return null
        val digits = (marked ?: BARE_AMOUNT.find(text))?.groupValues?.get(1) ?: return null
        val rupees = BigDecimal(digits.replace(",", ""))
        return if (rupees.signum() > 0 && rupees < TOO_BIG) rupees.movePointRight(2).toLong() else null
    }

    private fun distance(a: IntRange, b: IntRange) = maxOf(a.first - b.last, b.first - a.last, 0)

    private fun MatchResult.isCredit() = CREDIT_WORD.containsMatchIn(value)

    private fun skip(reason: SkipReason) = SmsResult.Skipped(reason)
}

/** How far apart two deliveries of the same message can be. */
val REPEAT_WINDOW: Duration = Duration.ofMinutes(10)

/** True when the network delivered the same message twice, perhaps by another route. */
fun SmsMessage.isRepeatOf(other: SmsMessage): Boolean =
    fingerprint() == other.fingerprint() &&
        Duration.between(receivedAt, other.receivedAt).abs() <= REPEAT_WINDOW

/** Identifies a message by bank and text, without keeping the text itself. */
fun SmsMessage.fingerprint(): String =
    MessageDigest.getInstance("SHA-256")
        .digest("${bankCode()}\n${body.squash()}".toByteArray())
        .joinToString("") { "%02x".format(it) }

/** "VM-MYBANK-S" and "AD-MYBANK" are the same bank: the ends only describe the route. */
private fun SmsMessage.bankCode() =
    sender.uppercase().replace(Regex("^[A-Z]{2}-"), "").replace(Regex("-[A-Z]$"), "")

private fun String.squash() = trim().replace(Regex("\\s+"), " ")

private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

private const val MONEY = """(?:\bRs\.?|\bINR|₹)\s*:?\s*(\d[\d,]*(?:\.\d{1,2})?)"""
private val AMOUNT = rx(MONEY)
/** A hundred crore. Past this it is an ID or a garbled number. */
private val TOO_BIG = BigDecimal("1000000000")
private val FOREIGN_AMOUNT =
    rx("""\b(?:USD|EUR|GBP|AED|SGD|AUD|CAD|JPY|THB)\s*[\d,.]+\s+(?:\w+\s+)?(?:spent|debited)|\b(?:spent|debited)\s+(?:\w+\s+)?(?:USD|EUR|GBP|AED|SGD|AUD|CAD|JPY|THB)\b""")
private val BARE_AMOUNT = rx("""(?:debited|credited)\s+(?:by|for|with)\s+(\d[\d,]*(?:\.\d{1,2})?)\b""")

// "bal", "limit" and so on, earlier in the same sentence
private val BALANCE_BEFORE = rx("""(?:\bbal|balance|limit|\blmt|outstanding|\bo/s)\b[^.;,\n\d]{0,12}(?:[X*]*\d+)?[^.;,\n\d]{0,10}$""")
private val BALANCE_AFTER = rx("""^(?:/-)?\s*(?:(?:is|as|your|the|total)\s+)*(?:avl|available|balance|limit)\b""")
private val LOAN_BEFORE = rx("""\bloan\s+(?:amount\s+)?of\s*$""")

internal val SECURITY_TIP =
    rx("""(?:never|do\s+not|don'?t)\s+(?:share|disclose|reveal)\b[^.\d]{0,60}\b(?:otp|pin|cvv|password)\b[^.\n]*""")
private val OTP = rx("""\botp\b|one[- ]?time\s+pass(?:word|code)|verification\s+code""")
private val FAILED =
    rx("""\b(?:declined|failed|unsuccessful|insufficient)\b|(?:not|n't)\s+(?:be\s+)?(?:processed|completed|successful)""")
private val REQUEST = rx("""\brequested\b|payment\s+request|collect\s+request|request(?:ing)?\s+(?:for\s+)?(?:money|payment)""")
private val DUE =
    rx("""\b(?:due|overdue|statement|mandate|autopay|scheduled|upcoming|reminder)\b|will\s+be\s+(?:auto[- ]?)?(?:debited|deducted)""")
private val OFFER =
    rx("""apply\s+now|pre-?approved|hurry|limited\s+period|t&c|up\s?to\s+(?:rs|inr|₹|\d+%)|\d%\s+off|shop\s+now|voucher|coupon|eligible|congratulations""")
private val BILL_RECEIPT =
    rx("""\bpayment\b[\s\S]*\b(?:received|credited)\b[\s\S]*\bcard\b|\breceived\s+(?:your\s+|a\s+)?payment\b[\s\S]*\b(?:for|towards|against|card)\b|\bpayment\b[^.]*(?:\.\d\d)?[^.]*\breceived\s+(?:for|towards|against)\b""")

private val NOT_DONE_YET = rx(
    """\b(?:will|shall|to|would|can|may|could)\s+(?:be\s+)?(?:auto[- ]?)?(?:debited|credited|deducted|paid|reversed|refunded)\b""" +
        """|\bif\s+(?:already\s+)?(?:paid|debited)\b""" +
        """|\bget\b[^.]{0,40}\bcredited\b""" +
        """|\b(?:in\s+case\s+of|if)\b[^.\n]{0,40}\b(?:failed|declined|unsuccessful)\b""",
)

private const val STRONG = """\b(?:debited|deducted|spent|withdrawn|credited|deposited)\b"""
private val STRONG_MOVE = rx(STRONG)
private val MOVE = rx(
    STRONG +
        """|\b(?:sent|paid|received)\s+(?:your\s+|a\s+)?(?:payment\s+)?(?:of\s+)?$MONEY""" +
        """|$MONEY\s+(?:(?:has\s+been|is|was)\s+)?(?:sent|paid|received|transferred|refunded|reversed|dr|cr)\b""" +
        """|\b(?:txn|transaction|purchase)\s+of\s+$MONEY""" +
        """|\bpayment\s+of\s+$MONEY[^.]*\breceived\b""",
)
private val CREDIT_WORD = rx("""credited|deposited|received|refunded|reversed|\bcr\b""")
private val REFUND = rx("""refund|reversed|reversal""")
private val CREDITED = rx("""\b(?:credited|reversed|refunded)\b""")

private val ACCOUNT = rx("""\b(?:a/?c|acc?t|account|card|upi|vpa|wallet|bank|neft|imps)\b""")
private val ACCOUNT_NUMBER = rx("""(?:\ba/?c|acc?t|account|card|bank)\b[^.\n]{0,15}?[X*]*\d{3,4}\b""")

private val BANK_ACCOUNT = rx("""\b(?:a/?c|acc?t|account)\b""")
private val CARD_BILL = rx("""\b(?:card|cc)\s+(?:bill|payment|dues)\b|\b(?:to|towards)\s+(?:\w+\s+){0,3}credit\s+card\b""")
private val CARD_BILL_APP = rx("""cred(?:\.club)?""")

private val REFERENCE = rx("""\b(?:ref(?:erence)?|txn\s*id|upi)(?:\s*no)?\.?\s*[:\-]?\s*(\d{9,})|UPI/P2[AM]/(\d{9,})""")

/** True if the text has an amount of money in it, in any currency. */
fun mentionsMoney(text: String): Boolean = ANY_MONEY.any { it.containsMatchIn(text) }

private val ANY_MONEY =
    listOf(AMOUNT, BARE_AMOUNT, rx("""\b(?:USD|EUR|GBP|AED|SGD|AUD|CAD|JPY|THB)\s*\d|[$€£]\s*\d|\d\s*(?:rupees\b|/-)"""))

package dev.personal.expensetracker.sms

/** The built-in categories, in the order the picker shows them. */
object Categories {
    const val FOOD = "Food"
    const val GROCERIES = "Groceries"
    const val TRANSPORT = "Transport"
    const val SHOPPING = "Shopping"
    const val BILLS = "Bills"
    const val ENTERTAINMENT = "Entertainment"
    const val HEALTH = "Health"
    const val TRAVEL = "Travel"

    /** Money that only changes place, so it is never counted as spent or received. */
    const val TRANSFERS = "Transfers"
    const val OTHER = "Other"

    val BUILT_IN = listOf(FOOD, GROCERIES, TRANSPORT, SHOPPING, BILLS, ENTERTAINMENT, HEALTH, TRAVEL, TRANSFERS, OTHER)

    /** Suggests a category from a merchant's name, or null when it isn't a name we know. */
    fun guess(merchant: String): String? {
        val words = merchant.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        val joined = words.joinToString("")
        return KNOWN.firstOrNull { (_, names) -> names.any { matches(it, words, joined) } }?.first
    }

    /** Short names must match more strictly, or "ola" would be found inside "Nicola". */
    private fun matches(name: String, words: List<String>, joined: String) = when {
        name.length >= 6 -> name in joined
        name.length >= 4 -> words.any { it.startsWith(name) }
        else -> name in words
    }

    /** First match wins, so "Swiggy Instamart" has to meet Groceries before Food. */
    private val KNOWN: List<Pair<String, List<String>>> = listOf(
        GROCERIES to "instamart blinkit grofers zepto bigbasket bbnow dmart jiomart supermarket hypermarket kirana grocer " +
            "provision vegetable licious freshtohome countrydelight milkbasket naturesbasket",
        ENTERTAINMENT to "primevideo netflix spotify hotstar bookmyshow pvr inox cinepolis cinema sonyliv zee5 youtube playstation",
        FOOD to "swiggy zomato eatclub eatsure restaurant cafe coffee starbucks chaipoint chaayos bakery dominos pizza " +
            "mcdonald burger kfc subway biryani haldiram dhaba sweets juice",
        TRAVEL to "irctc makemytrip goibibo cleartrip ixigo yatra easemytrip airindia goindigo interglobe akasaair spicejet " +
            "redbus abhibus oyo airbnb agoda bookingcom",
        TRANSPORT to "uber ola rapido nammayatri blusmart metro petrol fuel filling hpcl bpcl iocl indianoil fastag parking",
        HEALTH to "pharm chemist medical medplus netmeds 1mg hospital clinic apollo diagnostic lalpath dental cultfit",
        BILLS to "airtel jio vodafone bsnl actfibernet broadband electric bescom tatapower tneb insurance lic gas recharge",
        SHOPPING to "amazon flipkart myntra ajio meesho nykaa croma decathlon ikea reliancedigital lifestyle pantaloons " +
            "westside zudio zara tatacliq lenskart homecentre",
    ).map { (category, names) -> category to names.split(" ") }
}

/** "SWIGGY", "Swiggy" and "swiggy." are one merchant. Null when nothing usable is left. */
fun merchantKey(merchant: String): String? =
    merchant.lowercase().filter(Char::isLetterOrDigit).ifEmpty { null }

/** The merchant behind a [merchantKey], without the company ending: "Swiggy Limited" and "SWIGGY" are one. */
fun merchantGroup(key: String): String {
    // Short leftovers are kept whole, so "Air India" doesn't become "air".
    val ending = COMPANY_ENDINGS.firstOrNull { key.endsWith(it) && key.length - it.length >= 4 } ?: return key
    return merchantGroup(key.removeSuffix(ending))
}

private val COMPANY_ENDINGS = listOf("limited", "private", "india", "ltd", "pvt", "llp")

package com.masroof.app.category

/** Stored by [name] in the database, so don't rename entries. */
enum class Category(val label: String) {
    GROCERIES("Groceries"),
    DINING("Dining & coffee"),
    TRANSPORT("Transport & fuel"),
    SHOPPING("Shopping"),
    BILLS("Bills & phone"),
    HEALTH("Health"),
    ENTERTAINMENT("Entertainment"),
    EDUCATION("Education"),
    TRAVEL("Travel"),
    TRANSFERS("Transfers"),
    CASH("Cash withdrawals"),
    OTHER("Other");

    companion object {
        fun fromName(name: String?): Category = entries.firstOrNull { it.name == name } ?: OTHER
    }
}

/**
 * Guesses a category from the merchant and message text.
 * Pure Kotlin, so it can be tested on the JVM.
 */
object Categorizer {

    // Latin and Arabic names. Words of 3 letters or fewer, or written with a trailing space, must match
    // a whole word; longer ones also match the start of a word. The longest match wins.
    private val rawKeywords: Map<Category, List<String>> = mapOf(
        Category.GROCERIES to listOf(
            "carrefour", "spinneys", "seoudi", "metro market", "gourmet", "hyperone", "hyper one", "kazyon",
            "bim ", "kheir zaman", "lulu", "supermarket", "super market", "hypermarket", "market", "grocery",
            "groceries", "breadfast", "instashop", "rabbit", "talabat mart", "oscar",
            "كارفور", "سعودي ماركت", "خير زمان", "كازيون", "بيم", "سوبر ماركت", "سوبرماركت", "ماركت", "بقالة", "خضار",
        ),
        Category.DINING to listOf(
            "talabat", "elmenus", "uber eats", "restaurant", "cafe", "coffee", "starbucks", "costa", "cilantro",
            "beano", "mcdonald", "kfc", "burger", "pizza", "hardees", "hardee", "cook door", "bakery", "grill",
            "shawerma", "shawarma", "tbs", "dunkin", "cinnabon", "lunch", "dinner", "breakfast",
            "طلبات", "مطعم", "كافيه", "قهوة", "كوفي", "بيتزا", "برجر", "ماكدونالدز", "كنتاكي", "غدا", "عشا", "فطار", "مخبز",
        ),
        Category.TRANSPORT to listOf(
            "uber", "careem", "indrive", "didi", "swvl", "taxi", "metro", "parking", "fuel", "petrol", "gas station",
            "benzine", "wataniya", "chillout", "chill out", "total ", "totalenergies", "mobil ", "shell", "misr petroleum", "bus ",
            "اوبر", "كريم", "تاكسي", "مترو", "بنزين", "وقود", "جراج", "مواصلات", "وطنية",
        ),
        Category.SHOPPING to listOf(
            "amazon", "noon ", "jumia", "zara", "h&m", "ikea", "lc waikiki", "defacto", "max fashion", "decathlon",
            "btech", "b.tech", "2b", "raya", "shein", "aliexpress", "temu", "namshi", "adidas", "nike", "store",
            "امازون", "نون", "جوميا", "ملابس", "هدوم",
        ),
        Category.BILLS to listOf(
            "vodafone", "orange", "etisalat", "e&", "telecom egypt", "te data", "we ", "fawry", "electricity",
            "water bill", "natural gas", "internet", "bill", "rent ", "insurance",
            "فودافون", "اورنج", "اتصالات", "فوري", "كهرباء", "مياه", "غاز", "فاتورة", "انترنت", "ايجار", "تامين",
        ),
        Category.HEALTH to listOf(
            "pharmacy", "pharmacies", "seif", "el ezaby", "elezaby", "ezaby", "hospital", "clinic", "vezeeta", "medical",
            "dental", "doctor", "alborg", "al borg", "al mokhtabar", "laboratory", "gym", "chefaa",
            "صيدلية", "صيدليات", "العزبي", "سيف", "مستشفى", "عيادة", "دكتور", "معمل", "دواء", "علاج", "جيم",
        ),
        Category.ENTERTAINMENT to listOf(
            "netflix", "spotify", "shahid", "anghami", "youtube", "cinema", "vox", "playstation", "steam", "watch it",
            "osn", "disney", "google play", "apple.com", "itunes",
            "نتفليكس", "سينما", "شاهد", "انغامي",
        ),
        Category.EDUCATION to listOf(
            "udemy", "coursera", "school", "university", "academy", "college", "nursery", "bookstore", "diwan",
            "مدرسة", "جامعة", "اكاديمية", "حضانة", "كورس", "دروس", "مكتبة",
        ),
        Category.TRAVEL to listOf(
            "booking", "airbnb", "hotel", "egyptair", "airline", "airways", "flight", "expedia", "almosafer", "go bus",
            "gobus", "train", "resort",
            "فندق", "طيران", "سفر", "قطار", "جو باص",
        ),
    )

    private val keywords: List<Pair<String, Category>> = rawKeywords
        .flatMap { (cat, words) ->
            words.map { w ->
                val n = clean(w)
                val wholeWord = w.endsWith(' ') || n.length <= 3
                (if (wholeWord) " $n " else " $n") to cat
            }
        }
        .sortedByDescending { it.first.trim().length }

    private val cashWords = listOf("atm ", "cash withdrawal", "سحب نقدي", "سحب نقدية", "ماكينة صراف").map(::phrase)
    private val weakCashWords = listOf("withdraw", "سحب ").map(::phrase)
    private val transferWords = listOf(
        "instapay", "ipn ", "transfer", "sent to", "تحويل", "انستاباي", "انستا باي",
    ).map(::phrase)

    private fun phrase(w: String) = " " + clean(w) + if (w.endsWith(' ')) " " else ""

    /** Lowercases, unifies Arabic letter forms, drops "ال" and punctuation, and leaves single spaces. */
    private fun clean(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text.lowercase()) {
            when (c) {
                'أ', 'إ', 'آ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                in '\u064B'..'\u0652', 'ـ', '\'', '’' -> {} // vowel marks, stretching, apostrophes
                else -> sb.append(if (c.isLetterOrDigit() || c == '&') c else ' ')
            }
        }
        return sb.split(' ').filter { it.isNotEmpty() }
            .joinToString(" ") { if (it.length > 4 && it.startsWith("ال")) it.drop(2) else it }
    }

    /** Key for remembering a merchant's category. Branch and reference numbers are dropped. */
    fun merchantKey(merchant: String?): String? =
        merchant?.let { m -> clean(m).split(' ').filterNot { w -> w.all(Char::isDigit) }.joinToString(" ") }
            ?.ifEmpty { null }

    fun guess(merchant: String?, body: String?): Category {
        val text = " " + clean(body ?: "") + " "
        if (cashWords.any { text.contains(it) }) return Category.CASH
        if (merchant != null) {
            val m = " " + clean(merchant) + " "
            keywords.firstOrNull { m.contains(it.first) }?.let { return it.second }
        }
        if (weakCashWords.any { text.contains(it) }) return Category.CASH
        if (transferWords.any { text.contains(it) }) return Category.TRANSFERS
        return Category.OTHER
    }
}

package com.masroof.app.sms

/**
 * Pure-Kotlin parser for Egyptian bank SMS (English and Arabic).
 * No Android dependencies, so it can be unit-tested on the JVM.
 */

enum class TxType { EXPENSE, INCOME, CARD_PAYMENT, IGNORED }

data class ParsedSms(
    val type: TxType,
    val amount: Double?,
    val merchant: String?,
    val cardHint: String?,
    val reason: String,
)

data class ParserConfig(
    /** Extra keywords (lowercase) that make a message ignored, e.g. transfers between own accounts. */
    val extraIgnoreKeywords: List<String> = emptyList(),
)

object SmsParser {

    private val arabicDigits = mapOf(
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9',
        '٫' to '.', '٬' to ',',
    )

    fun normalize(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text) sb.append(arabicDigits[c] ?: c)
        return sb.toString().replace(' ', ' ')
    }

    // Currency markers seen in Egyptian bank SMS.
    private const val CUR = """(?:EGP|E\.G\.P|L\.?E\.?|LE|E£|جنيه(?:ا)?(?:\s*مصري)?|ج\.?\s?م\.?)"""
    private const val NUM = """(\d{1,3}(?:,\d{3})+(?:\.\d+)?|\d+(?:\.\d+)?)"""

    private val amountBefore = Regex("""$CUR\s*:?\s*$NUM""", RegexOption.IGNORE_CASE)
    private val amountAfter = Regex("""$NUM\s*$CUR""", RegexOption.IGNORE_CASE)

    private val balanceWords = listOf(
        "balance", "bal.", "bal:", "available", "avail", "limit", "remaining", "outstanding",
        "min due", "minimum", "due amount", "total due",
        "رصيد", "الرصيد", "المتاح", "متاح", "الحد", "المستحق", "الحد الأدنى", "المتبقي",
    )

    private val otpWords = listOf(
        "otp", "one time password", "one-time password", "verification code", "passcode",
        "do not share", "don't share", "كلمة المرور", "رمز التحقق", "كود التحقق", "الرمز السري",
        "رمز", "لا تشارك",
    )

    // Payments TO a credit card (auto-debit, bill payment) - counting these would double count purchases.
    private val cardPaymentWords = listOf(
        "payment received", "payment has been received", "has been received on your", "received on your credit card",
        "has been paid to your card",
        "credit card payment", "card payment", "repayment", "auto debit", "autodebit", "auto-debit",
        "direct debit", "standing order", "thank you for your payment",
        "سداد", "تم السداد", "تم سداد", "مدفوعات البطاقة", "خصم تلقائي",
    )

    private val declinedWords = listOf(
        "declined", "was rejected", "has been rejected", "failed", "unsuccessful", "not completed",
        "insufficient", "مرفوضة", "مرفوض", "تم رفض", "رفض", "لم تتم", "غير ناجحة", "فشل",
    )

    // Marketing messages also contain amounts ("cashback up to EGP 500").
    private val promoWords = listOf(
        "offer", "enjoy", "win ", "chance", "discount", "promo", "valid till", "valid until",
        "apply now", "t&c", "up to egp", "عرض", "استمتع", "اربح", "فرصة", "بدون فوائد",
        "لفترة محدودة", "حتى ",
    )

    private val incomeWords = listOf(
        "credited", "has been credited", "deposit", "deposited", "refund", "refunded", "reversal",
        "reversed", "received", "incoming", "salary", "cashback", "cash back", "added to your",
        "إيداع", "ايداع", "تم إضافة", "تم اضافة", "أضيف", "اضيف", "مرتب", "راتب", "استرداد",
        "استرجاع", "تحويل وارد", "وارد", "إضافة", "استلام", "تم استلام",
    )

    // A real transaction SMS confirms something happened; adverts don't.
    private val confirmationWords = listOf(
        "تم ", "was ", "were ", "has been", "have been", "debited", "credited", "successful",
        "بنجاح", "is made", "was made",
    )

    // Words that clearly mean money went out.
    private val strongExpenseWords = listOf(
        "purchase", "purchased", "debited", "debit of", "debit transaction", "spent", "withdrawal",
        "withdrawn", "withdraw", "charged", "deducted", "paid", "payment at", "was used", "used for",
        "used at", "transfer to",
        "transferred to", "sent to",
        "شراء", "مشتريات", "تم خصم", "خصم مبلغ", "سحب", "مدين", "دفع", "تحويل صادر",
        "تحويل إلى", "تحويل الى",
    )

    // Generic words that usually mean spending, but lose to an income word.
    private val weakExpenseWords = listOf(
        "transaction", "trx", "txn", "pos", "atm", "عملية", "معاملة", "حركة", "خصم",
    )

    private fun containsAny(haystack: String, words: List<String>): String? =
        words.firstOrNull { haystack.contains(it) }

    /** Returns all amounts in the text with their start index, skipping ones that are balances/limits. */
    fun findAmounts(text: String): List<Pair<Int, Double>> {
        val found = mutableListOf<Pair<Int, Double>>()
        for (r in listOf(amountBefore, amountAfter)) {
            for (m in r.findAll(text)) {
                val raw = m.groupValues[1].replace(",", "")
                val value = raw.toDoubleOrNull() ?: continue
                if (value <= 0.0) continue
                found += m.range.first to value
            }
        }
        // Deduplicate matches that overlap the same number (both regexes can hit "EGP 50 EGP").
        val distinct = found.sortedBy { it.first }
            .fold(mutableListOf<Pair<Int, Double>>()) { acc, p ->
                if (acc.isEmpty() || p.first - acc.last().first > 3 || p.second != acc.last().second) acc += p
                acc
            }
        val lower = text.lowercase()
        return distinct.filter { (idx, _) ->
            val windowStart = (idx - 28).coerceAtLeast(0)
            val before = lower.substring(windowStart, idx)
            balanceWords.none { before.contains(it) }
        }
    }

    private val cardHintRegex = Regex(
        """(?:\*|(?<![A-Za-z])x+|\bending(?: with| in)?|\b(?:card|account|a/c)(?: no\.?| number)?|رقم|المنتهية ب|المنتهي ب|المنتهيه ب)\s*[*x]*\s*(\d{4})\b""",
        RegexOption.IGNORE_CASE
    )

    /** The card or account's last four digits, if the message shows them. */
    fun cardDigits(rawBody: String): String? = cardHintRegex.find(normalize(rawBody))?.groupValues?.get(1)

    private val merchantRegexes = listOf(
        Regex("""\b(?:at|@)\s+([A-Za-z0-9&'._\- ]{2,40}?)(?=\s+(?:on|in|at|for|with|using|via|was|is|has|dated|ref|\d{1,2}[/-])\b|[.,;]|$)""", RegexOption.IGNORE_CASE),
        Regex("""\b(?:to|from)\s+([A-Za-z0-9&'._\- ]{2,40}?)(?=\s+(?:on|in|at|for|with|using|via|was|is|has|dated|ref|\d{1,2}[/-])\b|[.,;]|$)""", RegexOption.IGNORE_CASE),
        Regex("""(?:لدى|لدي|في|من|إلى|الى|لصالح)\s+([^\d.,،:\n]{2,30}?)(?=\s+(?:بتاريخ|يوم|في|رصيد|الرصيد|المتاح)|[.,،:\n]|$)"""),
    )

    private val merchantStopWords = setOf(
        "your", "card", "account", "the", "egp", "le", "you", "بطاقتك", "حسابك", "البطاقة", "الحساب",
        "بطاقة", "حساب", "رقم",
    )

    fun extractMerchant(text: String): String? {
        for (r in merchantRegexes) {
            for (m in r.findAll(text)) {
                val cand = m.groupValues[1].trim().trim('-', '.', '_')
                if (cand.length < 2) continue
                val firstWord = cand.lowercase().split(' ').first()
                if (firstWord in merchantStopWords) continue
                if (cand.any { it.isDigit() } && cand.count { it.isDigit() } > cand.length / 2) continue
                return cand.take(40)
            }
        }
        return null
    }

    fun parse(rawBody: String, config: ParserConfig = ParserConfig()): ParsedSms {
        val text = normalize(rawBody)
        val lower = text.lowercase()

        containsAny(lower, otpWords)?.let {
            return ParsedSms(TxType.IGNORED, null, null, null, "Looks like a code/OTP message (\"$it\")")
        }
        containsAny(lower, config.extraIgnoreKeywords.map { it.lowercase().trim() }.filter { it.isNotEmpty() })?.let {
            return ParsedSms(TxType.IGNORED, null, null, null, "Matches your ignore word \"$it\"")
        }

        val amounts = findAmounts(text)
        if (amounts.isEmpty()) {
            return ParsedSms(TxType.IGNORED, null, null, null, "No transaction amount found")
        }
        val amount = amounts.first().second
        val card = cardDigits(text)
        val merchant = extractMerchant(text)

        containsAny(lower, declinedWords)?.let {
            return ParsedSms(TxType.IGNORED, amount, merchant, card, "Declined/failed transaction (\"$it\")")
        }

        containsAny(lower, cardPaymentWords)?.let {
            return ParsedSms(TxType.CARD_PAYMENT, amount, merchant, card,
                "Payment towards a card (\"$it\") - not counted, so purchases aren't counted twice")
        }

        val strongHit = containsAny(lower, strongExpenseWords)
        val incomeHit = containsAny(lower, incomeWords)
        val weakHit = containsAny(lower, weakExpenseWords)

        val promoHit = containsAny(lower, promoWords)
        if (promoHit != null && containsAny(lower, confirmationWords) == null) {
            return ParsedSms(TxType.IGNORED, amount, merchant, card, "Looks like an advert (\"$promoHit\")")
        }

        // When both appear, the earliest keyword usually describes the transaction.
        if (strongHit != null && incomeHit != null) {
            val e = lower.indexOf(strongHit)
            val i = lower.indexOf(incomeHit)
            return if (i < e) ParsedSms(TxType.INCOME, amount, merchant, card, "Money in (\"$incomeHit\")")
            else ParsedSms(TxType.EXPENSE, amount, merchant, card, "Spending (\"$strongHit\")")
        }
        if (strongHit != null) return ParsedSms(TxType.EXPENSE, amount, merchant, card, "Spending (\"$strongHit\")")
        if (incomeHit != null) return ParsedSms(TxType.INCOME, amount, merchant, card, "Money in (\"$incomeHit\")")
        if (weakHit != null) return ParsedSms(TxType.EXPENSE, amount, merchant, card, "Spending (\"$weakHit\")")

        return ParsedSms(TxType.IGNORED, amount, merchant, card, "Has an amount but no spending keyword")
    }

    /** Quick check used to suggest which senders are banks. */
    fun looksFinancial(body: String): Boolean = findAmounts(normalize(body)).isNotEmpty()
}

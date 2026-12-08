package com.masroof.app.sms

// Plain main() so it runs without JUnit. Sample texts are made up in the style of Egyptian bank SMS.
fun main() {
    data class Case(val body: String, val type: TxType, val amount: Double?)

    val cases = listOf(
        Case("Purchase transaction of EGP 250.00 was made using your CIB credit card ending with 1234 at CARREFOUR MAADI on 08/12/26. Available limit EGP 24,720.00", TxType.EXPENSE, 250.0),
        Case("Your credit card **5678 was used for EGP 1,150.50 at UBER EGYPT on 07-12-2026. Avail. bal: EGP 43,000.00", TxType.EXPENSE, 1150.5),
        Case("تم خصم مبلغ 320.00 ج.م من بطاقتك رقم ***1234 لدى طلبات في 08/12/2026. الرصيد المتاح 24400.00 ج.م", TxType.EXPENSE, 320.0),
        Case("تم شراء بمبلغ ٤٥٠٫٧٥ جنيه ببطاقة بنك مصر المنتهية ب 9876 من كارفور. الحد المتاح ٤٤٠٠٠ جنيه", TxType.EXPENSE, 450.75),
        Case("ATM cash withdrawal of EGP 2,000.00 from your account on 08/12. Balance EGP 7,807.00", TxType.EXPENSE, 2000.0),
        Case("Your account has been credited with EGP 21,000.00 Salary. Balance EGP 30,807.00", TxType.INCOME, 21000.0),
        Case("تم إيداع مبلغ 21000 جنيه في حسابك. رصيدك الحالي 30807 جنيه", TxType.INCOME, 21000.0),
        Case("You have received EGP 500.00 via InstaPay from AHMED. Balance EGP 1,500.00", TxType.INCOME, 500.0),
        Case("Payment of EGP 830.28 has been received on your credit card ending 4321. Thank you.", TxType.CARD_PAYMENT, 830.28),
        Case("تم سداد مبلغ 17095 ج.م لبطاقتك الائتمانية المنتهية ب 1234", TxType.CARD_PAYMENT, 17095.0),
        Case("Your OTP for the online purchase of EGP 99.00 at NETFLIX is 482913. Do not share it.", TxType.IGNORED, null),
        Case("Enjoy 10% cashback up to EGP 500 when you purchase with your CIB card! T&C apply.", TxType.IGNORED, null),
        Case("استمتع بخصم 20% حتى 300 جنيه عند الشراء ببطاقتك", TxType.IGNORED, null),
        Case("Transaction of EGP 1,200.00 at AMAZON was declined due to insufficient limit.", TxType.IGNORED, null),
        Case("Your credit card statement is ready. Total due EGP 17,095.00, min due EGP 0.00, due date 05/01/2027", TxType.IGNORED, null),
        Case("InstaPay: EGP 150.00 sent to MOHAMED A. from your account ending 1111. Balance EGP 850.00", TxType.EXPENSE, 150.0),
        Case("Refund of EGP 99.00 from NETFLIX has been credited to your card ending 1234", TxType.INCOME, 99.0),
    )

    var pass = 0
    for (c in cases) {
        val r = SmsParser.parse(c.body)
        val okType = r.type == c.type
        val okAmount = c.amount == null || r.amount == c.amount
        val ok = okType && okAmount
        if (ok) pass++
        println("${if (ok) "PASS" else "FAIL"} | ${r.type} ${r.amount} | merchant=${r.merchant} card=${r.cardHint} | ${r.reason}")
        if (!ok) println("      expected ${c.type} ${c.amount}: ${c.body}")
    }
    println("$pass/${cases.size} passed")
}

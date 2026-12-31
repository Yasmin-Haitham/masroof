package com.masroof.app.sms

import kotlin.math.abs

/**
 * Tells a repeat purchase (same text, different time) from the same SMS seen twice:
 * once when it arrives and again when the inbox is scanned.
 */
object SmsTiming {
    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR

    private const val SAME_MESSAGE = 2 * MINUTE
    // Without a sent time, a late delivery can't be told from a repeat, so prefer not to double count.
    private const val SAME_MESSAGE_NO_SENT_TIME = 12 * HOUR

    /** The network's sent time, or null when it's missing or clearly wrong. */
    fun validSent(sent: Long, received: Long): Long? =
        sent.takeIf { it > 0 && it <= received + DAY && it >= received - 7 * DAY }

    fun isSameMessage(storedTime: Long, sent: Long?, received: Long): Boolean =
        if (sent == null) abs(storedTime - received) <= SAME_MESSAGE_NO_SENT_TIME
        else abs(storedTime - sent) <= SAME_MESSAGE || abs(storedTime - received) <= SAME_MESSAGE
}

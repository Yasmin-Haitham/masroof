package com.masroof.app.data

import android.content.Context
import android.content.SharedPreferences
import com.masroof.app.category.Category

/** Small wrapper around SharedPreferences for app settings. */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("masroof_prefs", Context.MODE_PRIVATE)

    var setupDone: Boolean
        get() = sp.getBoolean("setup_done", false)
        set(v) = sp.edit().putBoolean("setup_done", v).apply()

    /** For the greeting. Null until the person has been asked, empty if they skipped it. */
    var name: String?
        get() = sp.getString("name", null)
        set(v) = sp.edit().putString("name", v?.trim()).apply()

    /** Day of month salary arrives (1-31). */
    var payday: Int
        get() = sp.getInt("payday", 26)
        set(v) = sp.edit().putInt("payday", v.coerceIn(1, 31)).apply()

    /** Start (inclusive) and end (exclusive) of the current budget period, epoch millis. */
    var periodStart: Long
        get() = sp.getLong("period_start", 0L)
        set(v) = sp.edit().putLong("period_start", v).apply()

    var periodEnd: Long
        get() = sp.getLong("period_end", 0L)
        set(v) = sp.edit().putLong("period_end", v).apply()

    /** Amount allowed to spend in the current period. */
    var periodBudget: Double
        get() = sp.getFloat("period_budget", 0f).toDouble()
        set(v) = sp.edit().putFloat("period_budget", v.toFloat()).apply()

    /** Budget used for each new period after payday. */
    var monthlyBudget: Double
        get() = sp.getFloat("monthly_budget", 0f).toDouble()
        set(v) = sp.edit().putFloat("monthly_budget", v.toFloat()).apply()

    /** Bank sender IDs to read, lowercase. */
    var senders: Set<String>
        get() = sp.getStringSet("senders", DEFAULT_SENDERS) ?: DEFAULT_SENDERS
        set(v) = sp.edit().putStringSet("senders", v.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()).apply()

    /** Comma-separated extra words that make an SMS ignored. */
    var ignoreWords: String
        get() = sp.getString("ignore_words", "") ?: ""
        set(v) = sp.edit().putString("ignore_words", v).apply()

    var notifyEachTx: Boolean
        get() = sp.getBoolean("notify_each_tx", true)
        set(v) = sp.edit().putBoolean("notify_each_tx", v).apply()

    /** Ask for fingerprint, face or PIN when the app opens. */
    var appLock: Boolean
        get() = sp.getBoolean("app_lock", false)
        set(v) = sp.edit().putBoolean("app_lock", v).apply()

    /** Show dots instead of amounts on the home screen widgets. */
    var hideAmounts: Boolean
        get() = sp.getBoolean("hide_widget_amounts", false)
        set(v) = sp.edit().putBoolean("hide_widget_amounts", v).apply()

    /** Warn when today's spending reaches this share of today's allowance (0.5-0.95). */
    var warnAt: Float
        get() = sp.getFloat("warn_at", 0.8f)
        set(v) = sp.edit().putFloat("warn_at", v.coerceIn(0.5f, 0.95f)).apply()

    /** Spending limit per budget period for a category, or null for no limit. */
    fun categoryLimit(c: Category): Double? =
        sp.getFloat("limit_${c.name}", 0f).toDouble().takeIf { it > 0 }

    fun setCategoryLimit(c: Category, limit: Double?) =
        sp.edit().putFloat("limit_${c.name}", limit?.toFloat() ?: 0f).apply()

    fun alertSent(key: String): Boolean = sp.getStringSet("alerts_sent", emptySet())!!.contains(key)

    fun markAlert(key: String) {
        val cur = sp.getStringSet("alerts_sent", emptySet())!!.toMutableSet()
        // Keep the set small: drop old keys once it grows.
        if (cur.size > 200) cur.clear()
        cur.add(key)
        sp.edit().putStringSet("alerts_sent", cur).apply()
    }

    fun ignoreWordList(): List<String> =
        ignoreWords.split(',', '،', '\n').map { it.trim().lowercase() }.filter { it.isNotEmpty() }

    companion object {
        val DEFAULT_SENDERS = setOf("cib", "banquemisr", "banque misr", "bm", "bmisr", "cibeg")
    }
}

package com.masroof.app.budget

import com.masroof.app.data.Db
import com.masroof.app.data.Prefs
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.max

data class BudgetStatus(
    val periodStart: LocalDate,
    val periodEnd: LocalDate,      // payday (exclusive)
    val periodBudget: Double,
    val spentPeriod: Double,
    val spentToday: Double,
    val remaining: Double,
    val daysLeft: Int,             // including today
    val todayAllowance: Double,    // fair share for today, recalculated each morning
    val leftToday: Double,
    val projectedTotal: Double,    // if you keep spending at the current pace
    val runOutDate: LocalDate?,    // when the money would run out at current pace, if before payday
) {
    val periodUsedFraction: Double get() = if (periodBudget <= 0) 0.0 else spentPeriod / periodBudget
    val todayUsedFraction: Double get() = if (todayAllowance <= 0) (if (spentToday > 0) 1.0 else 0.0) else spentToday / todayAllowance
}

object Budget {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun toMillis(d: LocalDate): Long = d.atStartOfDay(zone).toInstant().toEpochMilli()
    fun toDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    /** The first payday strictly after [after]. Paydays past the month's end fall on its last day. */
    fun nextPayday(after: LocalDate, payday: Int): LocalDate {
        var month = after.withDayOfMonth(1)
        repeat(3) {
            val day = minOf(payday, month.lengthOfMonth())
            val candidate = month.withDayOfMonth(day)
            if (candidate.isAfter(after)) return candidate
            month = month.plusMonths(1)
        }
        return after.plusMonths(1)
    }

    /** Starts a fresh period if payday has passed. Returns true if it rolled over. */
    fun rolloverIfNeeded(prefs: Prefs, today: LocalDate = LocalDate.now(zone)): Boolean {
        if (!prefs.setupDone) return false
        var rolled = false
        var end = toDate(prefs.periodEnd)
        while (!today.isBefore(end)) {
            val newStart = end
            end = nextPayday(newStart, prefs.payday)
            prefs.periodStart = toMillis(newStart)
            prefs.periodEnd = toMillis(end)
            prefs.periodBudget = prefs.monthlyBudget
            rolled = true
        }
        return rolled
    }

    fun status(db: Db, prefs: Prefs, today: LocalDate = LocalDate.now(zone)): BudgetStatus {
        rolloverIfNeeded(prefs, today)
        val start = toDate(prefs.periodStart)
        val end = toDate(prefs.periodEnd)
        val budget = prefs.periodBudget

        val todayStartMillis = max(toMillis(today), prefs.periodStart)
        val tomorrowMillis = toMillis(today.plusDays(1))
        val spentPeriod = db.sumExpenses(prefs.periodStart, prefs.periodEnd)
        val spentToday = db.sumExpenses(todayStartMillis, tomorrowMillis)
        val spentBeforeToday = spentPeriod - spentToday

        val daysLeft = max(1, ChronoUnit.DAYS.between(today, end).toInt())
        val todayAllowance = max(0.0, (budget - spentBeforeToday) / daysLeft)
        val remaining = budget - spentPeriod

        val daysElapsed = max(1, ChronoUnit.DAYS.between(start, today).toInt() + 1)
        val avgPerDay = spentPeriod / daysElapsed
        val projected = spentPeriod + avgPerDay * (daysLeft - 1)

        val runOut: LocalDate? = if (avgPerDay > 0 && projected > budget) {
            val daysUntilEmpty = (remaining / avgPerDay).toLong()
            today.plusDays(max(0L, daysUntilEmpty)).takeIf { it.isBefore(end) }
        } else null

        return BudgetStatus(
            periodStart = start,
            periodEnd = end,
            periodBudget = budget,
            spentPeriod = spentPeriod,
            spentToday = spentToday,
            remaining = remaining,
            daysLeft = daysLeft,
            todayAllowance = todayAllowance,
            leftToday = todayAllowance - spentToday,
            projectedTotal = projected,
            runOutDate = runOut,
        )
    }
}

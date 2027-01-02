package com.masroof.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.budget.BudgetStatus
import com.masroof.app.data.CategorySpend
import com.masroof.app.data.Repo.Companion.money

@Composable
fun CategoriesScreen(vm: MainViewModel, onSetLimits: () -> Unit) {
    SheetPage(
        header = {
            Text("Categories", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            vm.status?.let { PeriodSummary(it) }
        }
    ) {
        Text("Spent this period", style = MaterialTheme.typography.titleMedium)
        if (vm.categories.isEmpty()) Text("Nothing yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        vm.categories.forEach { CategoryRow(it) }
        OutlinedButton(onClick = onSetLimits) { Text("Set category limits") }
    }
}

@Composable
private fun PeriodSummary(s: BudgetStatus) {
    Column(Modifier.padding(top = 18.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Text("Left until payday · ${s.periodEnd.format(dayFmt)}", color = muted, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                money(s.remaining), fontSize = 32.sp, fontWeight = FontWeight.Bold,
                color = if (s.remaining < 0) BadOnDark else Color.White
            )
            Text("of ${money(s.periodBudget)}", Modifier.padding(bottom = 5.dp), color = muted)
        }
        LinearProgressIndicator(
            progress = { s.periodUsedFraction.toFloat().coerceIn(0f, 1f) },
            color = levelColor(s.periodUsedFraction, onDark = true), trackColor = DarkPanel,
            modifier = Modifier.fillMaxWidth().height(8.dp)
        )
        val pace = when {
            s.runOutDate != null -> "At this pace the money runs out around ${s.runOutDate.format(dayFmt)}."
            s.projectedTotal > s.periodBudget -> "At this pace you'd go over by ${money(s.projectedTotal - s.periodBudget)}."
            s.spentPeriod > 0 -> "At this pace you'll finish with about ${money(s.periodBudget - s.projectedTotal)} spare."
            else -> "Fair share per day: ${money(s.periodBudget / s.daysLeft.coerceAtLeast(1))}."
        }
        Text(pace, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CategoryRow(c: CategorySpend) {
    val over = c.limit != null && c.spent > c.limit
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(c.category.icon, c.category.color, 42.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text(c.category.label, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                Text(
                    money(c.spent) + (c.limit?.let { " of ${money(it)}" } ?: ""), fontWeight = FontWeight.SemiBold,
                    color = if (over) Bad else MaterialTheme.colorScheme.onSurface
                )
            }
            if (c.limit != null) {
                val used = c.spent / c.limit
                LinearProgressIndicator(
                    progress = { used.toFloat().coerceIn(0f, 1f) },
                    color = levelColor(used), trackColor = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

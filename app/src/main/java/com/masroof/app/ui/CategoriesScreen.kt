package com.masroof.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.budget.BudgetStatus
import com.masroof.app.data.CategorySpend
import com.masroof.app.data.Repo.Companion.money
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@Composable
fun CategoriesScreen(vm: MainViewModel, onSetLimits: () -> Unit) {
    Column(
        Modifier.fillMaxSize().glow().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("Budgets", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        vm.status?.let { PeriodSummary(it) }
        Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Category budgets", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onSetLimits) { Text("Set limits") }
            }
            if (vm.categories.isEmpty()) Text("Nothing yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            vm.categories.forEach { CategoryRow(it) }
        }
    }
}

@Composable
private fun PeriodSummary(s: BudgetStatus) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Text("Until payday · ${s.periodEnd.format(dayFmt)}", color = muted)
    Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
        Ring(s.periodUsedFraction)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Figure("Spent", money(s.spentPeriod), levelColor(s.periodUsedFraction, onDark = true))
            Figure(if (s.remaining < 0) "Over by" else "Remaining", money(abs(s.remaining)), if (s.remaining < 0) BadOnDark else PanelStroke)
            HorizontalDivider(color = PanelStroke.copy(alpha = 0.55f))
            Figure("Total budget", money(s.periodBudget), null)
        }
    }
    val pace = when {
        s.runOutDate != null -> "At this pace the money runs out around ${s.runOutDate.format(dayFmt)}."
        s.projectedTotal > s.periodBudget -> "At this pace you'd go over by ${money(s.projectedTotal - s.periodBudget)}."
        s.spentPeriod > 0 -> "At this pace you'll finish with about ${money(s.periodBudget - s.projectedTotal)} spare."
        else -> "Fair share per day: ${money(s.periodBudget / s.daysLeft.coerceAtLeast(1))}."
    }
    Text(pace)
}

@Composable
private fun Ring(used: Double) {
    val color = levelColor(used, onDark = true)
    Box(
        Modifier.size(156.dp).drawBehind {
            val stroke = Stroke(18.dp.toPx(), cap = StrokeCap.Round)
            val edge = stroke.width / 2
            val arc = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(Color(0xFF3A4B59), 0f, 360f, false, Offset(edge, edge), arc, style = stroke)
            if (used > 0) drawArc(color, -90f, 360f * used.coerceAtMost(1.0).toFloat(), false, Offset(edge, edge), arc, style = stroke)
        },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${Math.round(used * 100)}%", fontSize = 29.sp, fontWeight = FontWeight.Bold)
            Text("Used", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Figure(label: String, amount: String, dot: Color?) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (dot != null) Box(Modifier.padding(top = 6.dp).size(10.dp).background(dot, CircleShape))
        Column {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Text(amount, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CategoryRow(c: CategorySpend) {
    val used = c.limit?.let { c.spent / it }
    // The category's own colour until it gets close to its limit.
    val level = if (used == null || used < 0.8) c.category.color else levelColor(used, onDark = true)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(c.category.icon, c.category.color, 42.dp, shape = RoundedCornerShape(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row {
                Text(c.category.label, Modifier.weight(1f).padding(end = 8.dp), fontWeight = FontWeight.Medium)
                Text(
                    if (c.limit == null) money(c.spent) else "${money(c.spent).removeSuffix(" EGP")} / ${money(c.limit)}",
                    fontWeight = FontWeight.SemiBold, color = if (used != null && c.spent > c.limit) BadOnDark else Color.Unspecified
                )
            }
            if (used != null) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { used.toFloat().coerceIn(0f, 1f) }, color = level, trackColor = Color(0xFF3A4B59),
                    modifier = Modifier.weight(1f).height(7.dp), drawStopIndicator = {}
                )
                Text("${Math.round(used * 100)}%", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@file:OptIn(ExperimentalMaterial3Api::class)

package com.masroof.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.R
import com.masroof.app.budget.BudgetStatus
import com.masroof.app.category.Categorizer
import com.masroof.app.data.Repo.Companion.money
import com.masroof.app.data.Tx
import com.masroof.app.sms.TxType
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFmt = DateTimeFormatter.ofPattern("d MMM, HH:mm")

@Composable
fun HomeScreen(vm: MainViewModel, requestPerms: () -> Unit, onSettings: () -> Unit, onAdd: () -> Unit, onCategories: () -> Unit) {
    var selected by remember { mutableStateOf<Tx?>(null) }
    var headerHeight by remember { mutableIntStateOf(0) }

    BoxWithConstraints(Modifier.fillMaxSize().glow(wave = false)) {
        // The sheet starts right under the header, but always leaves room for a few transactions.
        val header = with(LocalDensity.current) { headerHeight.toDp() }
        if (headerHeight > 0) BreathingRibbon(Modifier.fillMaxWidth().height(header))
        // Room for the ribbon between the buttons and the panel, less of it on short screens.
        val ribbonGap = ((maxHeight - 600.dp) / 3).coerceIn(4.dp, 84.dp)
        BottomSheetScaffold(
            sheetContent = { SheetTheme { Transactions(vm.txs) { selected = it } } },
            sheetPeekHeight = (maxHeight - header).coerceAtLeast(260.dp),
            sheetShape = SheetShape,
            sheetContainerColor = SheetColor,
            sheetDragHandle = {
                Box(Modifier.padding(top = 10.dp).size(36.dp, 4.dp).background(Color(0xFFC9CCCB), CircleShape))
            },
            containerColor = Color.Transparent,
            contentColor = Color.White,
        ) { pad ->
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = pad.calculateBottomPadding())) {
                Column(
                    Modifier.fillMaxWidth().onSizeChanged { headerHeight = it.height }.statusBarsPadding()
                        .padding(start = 22.dp, end = 22.dp, bottom = 20.dp)
                ) {
                    Row(Modifier.padding(start = 10.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Masroof", Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, "Settings", Modifier.size(26.dp)) }
                    }
                    Text(
                        buildAnnotatedString {
                            append(greeting(LocalTime.now()))
                            vm.name?.takeIf { it.isNotEmpty() }?.let { append(", "); withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(it) } }
                            append(" 👋")
                        },
                        Modifier.padding(start = 10.dp, top = 2.dp), fontSize = 17.sp
                    )
                    if (!vm.smsGranted) Box(Modifier.padding(top = 14.dp)) { SmsOffCard(requestPerms) }
                    vm.status?.let { s ->
                        Today(s, onAdd)
                        Spacer(Modifier.height(ribbonGap + 16.dp))
                        SpendingBar(s, onCategories)
                    }
                }
            }
        }
    }
    if (vm.name == null) SheetTheme { AskName(vm::saveName) }
    selected?.let { tx -> SheetTheme { TxDialog(tx, vm, onDismiss = { selected = null }) } }
}

@Composable
private fun SmsOffCard(requestPerms: () -> Unit) = SheetTheme {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.errorContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("SMS access is off, so bank messages aren't being tracked.", fontWeight = FontWeight.SemiBold)
            Button(onClick = requestPerms) { Text("Allow SMS access") }
            RestrictedSettingsHint()
        }
    }
}

@Composable
private fun Today(s: BudgetStatus, onAdd: () -> Unit) {
    val over = s.leftToday < 0
    Column(Modifier.padding(start = 10.dp, top = 20.dp)) {
        Text("Left to spend today", fontSize = 17.sp)
        Row {
            Text(
                money(s.leftToday).removeSuffix(" EGP"), Modifier.alignByBaseline(), fontSize = 50.sp, lineHeight = 58.sp,
                fontWeight = FontWeight.Bold, color = if (over) BadOnDark else Color.White
            )
            Text(" EGP", Modifier.alignByBaseline(), fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        val days = if (s.daysLeft == 1) "1 day" else "${s.daysLeft} days"
        Text(
            if (s.remaining >= 0) "${money(s.remaining)} until payday · $days" else "${money(-s.remaining)} over budget · $days to payday",
            color = Color(0xFFD9E0E4), fontSize = 16.sp
        )
        if (over) Text("The rest of the days get a little less to make up for it.", color = BadOnDark, style = MaterialTheme.typography.bodySmall)
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onAdd, Modifier.height(46.dp), contentPadding = PaddingValues(start = 18.dp, end = 22.dp)) {
                Icon(Icons.Filled.Add, null, Modifier.padding(end = 8.dp).size(22.dp))
                Text("Add expense", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            val level = levelColor(s.todayUsedFraction, onDark = true)
            Box(
                Modifier.height(46.dp).clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(level.copy(alpha = 0.5f), level.copy(alpha = 0.3f))))
                    .border(1.dp, level.copy(alpha = 0.4f), CircleShape).padding(horizontal = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(if (over) "Over today" else "${Math.round(s.todayUsedFraction * 100)}% used", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SpendingBar(s: BudgetStatus, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xE0203441), Color(0xCC2A3047), Color(0xCC513F7C))))
            .border(1.dp, PanelStroke.copy(alpha = 0.6f), shape)
            .clickable(onClickLabel = "See budgets", onClick = onClick).padding(start = 24.dp, end = 20.dp, top = 13.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Spent this period", color = Color(0xFFD9E0E4), fontSize = 15.sp)
            Text(money(s.spentPeriod), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.height(34.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
            listOf(0.4f, 0.68f, 1f).forEach {
                Box(Modifier.width(8.dp).fillMaxHeight(it).background(Brush.verticalGradient(listOf(Color(0xFFB79CF5), Color(0xFF8468C4))), RoundedCornerShape(2.dp)))
            }
        }
    }
}

@Composable
private fun Transactions(txs: List<Tx>, onOpen: (Tx) -> Unit) {
    var filter by rememberSaveable { mutableStateOf(TxFilter.ALL) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = filter.apply(txs, query)

    Column(Modifier.fillMaxWidth().fillMaxHeight(0.92f)) {
        Row(Modifier.padding(start = 20.dp, end = 12.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                var open by remember { mutableStateOf(false) }
                IconButton(onClick = { open = true }) { Icon(painterResource(R.drawable.ic_filter), "Filter") }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    TxFilter.entries.forEach { f ->
                        DropdownMenuItem(
                            text = { Text(f.label) }, onClick = { filter = f; open = false },
                            trailingIcon = { if (f == filter) Icon(Icons.Filled.Check, "Selected") }
                        )
                    }
                }
            }
            if (searching) OutlinedTextField(
                query, { query = it }, Modifier.weight(1f), placeholder = { Text("Shop, note or category") },
                singleLine = true, shape = CircleShape
            ) else Text(
                if (filter == TxFilter.ALL) "Transactions" else filter.label, Modifier.weight(1f).padding(horizontal = 8.dp),
                fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
            IconButton(onClick = { searching = !searching; query = "" }) {
                if (searching) Icon(Icons.Filled.Close, "Close search") else Icon(Icons.Filled.Search, "Search")
            }
        }
        LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(bottom = 120.dp)) {
            if (shown.isEmpty()) item {
                Text(
                    if (txs.isEmpty()) "Nothing yet. New messages from your bank will show up here. Use Add expense for cash spending."
                    else "No matching transactions.",
                    Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(shown, key = { it.id }) { tx -> TxRow(tx) { onOpen(tx) } }
        }
    }
}

@Composable
private fun TxRow(tx: Tx, onClick: () -> Unit) {
    val title = (tx.merchant ?: tx.note ?: tx.sender ?: "Cash").replaceFirstChar { it.uppercase() }
    val time = Instant.ofEpochMilli(tx.time).atZone(ZoneId.systemDefault()).format(timeFmt)
    val counted = tx.type == TxType.EXPENSE && !tx.excluded
    val label = when {
        tx.excluded -> "Not counted"
        tx.type == TxType.EXPENSE -> tx.category.label + if (tx.source == "manual") " · Cash" else ""
        tx.type == TxType.INCOME -> "Money in"
        tx.type == TxType.CARD_PAYMENT -> "Card payment"
        else -> "Ignored"
    }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        RoundIcon(if (tx.type == TxType.EXPENSE) tx.category.icon else R.drawable.ic_money_in, Color(0xFF2C3A4E), 46.dp)
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$time · $label", style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            when (tx.type) { TxType.INCOME -> "+"; TxType.EXPENSE -> "-"; else -> "" } + money(tx.amount),
            fontWeight = FontWeight.SemiBold,
            color = if (counted) MaterialTheme.colorScheme.onSurface else if (tx.type == TxType.INCOME && !tx.excluded) GoodText else muted,
            textDecoration = if (tx.excluded) TextDecoration.LineThrough else null
        )
    }
}

@Composable
private fun TxDialog(tx: Tx, vm: MainViewModel, onDismiss: () -> Unit) {
    val hasMerchant = Categorizer.merchantKey(tx.merchant) != null
    var forMerchant by remember { mutableStateOf(hasMerchant) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(money(tx.amount)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tx.sender?.let { Text("From: $it${tx.card?.let { c -> " •••• $c" } ?: ""}", style = MaterialTheme.typography.labelMedium) }
                Text(tx.body ?: tx.note ?: "Added by hand", style = MaterialTheme.typography.bodyMedium)
                HorizontalDivider()
                if (tx.type == TxType.EXPENSE) {
                    CategoryPicker(tx.category) { c ->
                        if (c != null) vm.setCategory(tx, c, forMerchant)
                        onDismiss()
                    }
                    if (hasMerchant) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = forMerchant, onCheckedChange = { forMerchant = it })
                            Text("Use my choice for everything from ${tx.merchant}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    TextButton(onClick = { vm.setExcluded(tx, !tx.excluded); onDismiss() }) {
                        Text(if (tx.excluded) "Count this again" else "Don't count this (e.g. moving money between my accounts)")
                    }
                    TextButton(onClick = { vm.setType(tx, TxType.INCOME); onDismiss() }) { Text("This is money in, not spending") }
                } else {
                    TextButton(onClick = { vm.setType(tx, TxType.EXPENSE); vm.setExcluded(tx, false); onDismiss() }) {
                        Text("This is actually spending - count it")
                    }
                }
                TextButton(onClick = { vm.delete(tx); onDismiss() }) { Text("Delete", color = BadText) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

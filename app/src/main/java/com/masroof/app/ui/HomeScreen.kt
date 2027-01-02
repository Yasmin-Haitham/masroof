@file:OptIn(ExperimentalMaterial3Api::class)

package com.masroof.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.R
import com.masroof.app.budget.BudgetStatus
import com.masroof.app.category.Categorizer
import com.masroof.app.data.CardKey
import com.masroof.app.data.CardSpend
import com.masroof.app.data.CategorySpend
import com.masroof.app.data.Repo.Companion.money
import com.masroof.app.data.Tx
import com.masroof.app.data.cardKey
import com.masroof.app.data.cardSpending
import com.masroof.app.sms.TxType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFmt = DateTimeFormatter.ofPattern("d MMM, HH:mm")

@Composable
fun HomeScreen(vm: MainViewModel, requestPerms: () -> Unit, onSettings: () -> Unit, onAdd: () -> Unit, onCategories: () -> Unit, onCards: () -> Unit) {
    var selected by remember { mutableStateOf<Tx?>(null) }
    var headerHeight by remember { mutableIntStateOf(0) }

    BoxWithConstraints(Modifier.fillMaxSize().glow()) {
        // The sheet starts right under the header, but always leaves room for a few transactions.
        val header = with(LocalDensity.current) { headerHeight.toDp() }
        BottomSheetScaffold(
            sheetContent = { SheetTheme { Transactions(vm.txs, vm.knownCards) { selected = it } } },
            sheetPeekHeight = (maxHeight - header).coerceAtLeast(260.dp),
            sheetShape = SheetShape,
            sheetContainerColor = Color.White,
            sheetDragHandle = {
                Box(Modifier.padding(top = 10.dp).size(36.dp, 4.dp).background(Color(0xFFDADADD), CircleShape))
            },
            containerColor = Color.Transparent,
            contentColor = Color.White,
        ) { pad ->
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = pad.calculateBottomPadding())) {
                Column(
                    Modifier.fillMaxWidth().onSizeChanged { headerHeight = it.height }.statusBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Masroof", Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    if (!vm.smsGranted) SmsOffCard(requestPerms)
                    vm.status?.let { s ->
                        Today(s, onAdd)
                        CardRow(cardSpending(vm.txs), vm.knownCards, onCards)
                        SpendingBar(s, vm.categories, onCategories)
                    }
                }
            }
        }
    }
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
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val over = s.leftToday < 0
    Column {
        Text("Left to spend today", color = muted)
        Row {
            Text(
                money(s.leftToday).removeSuffix(" EGP"), Modifier.alignByBaseline(), fontSize = 48.sp, lineHeight = 56.sp,
                fontWeight = FontWeight.Bold, color = if (over) BadOnDark else Color.White
            )
            Text(" EGP", Modifier.alignByBaseline(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = muted)
        }
        val days = if (s.daysLeft == 1) "1 day" else "${s.daysLeft} days"
        Text(if (s.remaining >= 0) "${money(s.remaining)} until payday · $days" else "${money(-s.remaining)} over budget · $days to payday", color = muted)
        if (over) Text("The rest of the days get a little less to make up for it.", color = BadOnDark, style = MaterialTheme.typography.bodySmall)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = onAdd, contentPadding = PaddingValues(start = 14.dp, end = 18.dp)) {
            Icon(Icons.Filled.Add, null, Modifier.padding(end = 6.dp).size(20.dp))
            Text("Add cash", fontWeight = FontWeight.SemiBold)
        }
        val level = levelColor(s.todayUsedFraction, onDark = true)
        Text(
            if (over) "Over today" else "${Math.round(s.todayUsedFraction * 100)}% used",
            Modifier.background(level.copy(alpha = 0.18f), CircleShape).padding(horizontal = 16.dp, vertical = 10.dp),
            color = level, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge
        )
    }
}

/** Swipeable, with the next card peeking in. Reaches the screen's edges, so it cancels the header's side padding. */
@Composable
private fun CardRow(cards: List<CardSpend>, known: List<CardKey>, onClick: () -> Unit) {
    if (cards.isEmpty()) return
    LazyRow(
        Modifier.layout { measurable, constraints ->
            val side = 20.dp.roundToPx()
            val row = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + side * 2, maxWidth = constraints.maxWidth + side * 2))
            layout(constraints.maxWidth, row.height) { row.place(-side, 0) }
        },
        contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(cards, key = { "${it.key.bank}|${it.key.last4}" }) {
            BankCard(it, cardColor(it.key, known), Modifier.size(276.dp, 148.dp).clickable(onClickLabel = "See cards", onClick = onClick))
        }
    }
}

@Composable
private fun SpendingBar(s: BudgetStatus, categories: List<CategorySpend>, onClick: () -> Unit) {
    val top = categories.filter { it.spent > 0 }.take(4)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF383B40), Color(0xFF222528))))
            .clickable(onClickLabel = "See categories", onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Spent this period", color = Color(0xFFB9BDC2), style = MaterialTheme.typography.bodyMedium)
            Text(money(s.spentPeriod), fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        // A loose cluster: the biggest category is the biggest circle, and every other one sits higher.
        top.forEachIndexed { i, c ->
            RoundIcon(c.category.icon, c.category.color, (42 - i * 4).dp, Modifier.offset(y = if (i % 2 == 0) 4.dp else (-6).dp))
        }
    }
}

@Composable
private fun Transactions(txs: List<Tx>, knownCards: List<CardKey>, onOpen: (Tx) -> Unit) {
    var filter by rememberSaveable { mutableStateOf(TxFilter.ALL) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = filter.apply(txs, query)

    Column(Modifier.fillMaxWidth().fillMaxHeight(0.92f)) {
        Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center
            )
            IconButton(onClick = { searching = !searching; query = "" }) {
                if (searching) Icon(Icons.Filled.Close, "Close search") else Icon(Icons.Filled.Search, "Search")
            }
        }
        LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(bottom = 120.dp)) {
            if (shown.isEmpty()) item {
                Text(
                    if (txs.isEmpty()) "Nothing yet. New messages from your bank will show up here. Use Add cash for cash spending."
                    else "No matching transactions.",
                    Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(shown, key = { it.id }) { tx -> TxRow(tx, cardColor(tx.cardKey, knownCards)) { onOpen(tx) } }
        }
    }
}

@Composable
private fun TxRow(tx: Tx, card: Color, onClick: () -> Unit) {
    val title = tx.merchant ?: tx.note ?: tx.sender ?: "Cash"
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
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            RoundIcon(if (tx.type == TxType.EXPENSE) tx.category.icon else R.drawable.ic_money_in, Color(0xFF17191B), 40.dp)
            Box(Modifier.align(Alignment.BottomEnd).size(14.dp).background(Color.White, CircleShape).padding(2.dp).background(card, CircleShape))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$time · $label", style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            when (tx.type) { TxType.INCOME -> "+"; TxType.EXPENSE -> "-"; else -> "" } + money(tx.amount),
            fontWeight = FontWeight.SemiBold,
            color = if (counted) MaterialTheme.colorScheme.onSurface else if (tx.type == TxType.INCOME && !tx.excluded) Good else muted,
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
                TextButton(onClick = { vm.delete(tx); onDismiss() }) { Text("Delete", color = Bad) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

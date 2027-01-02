@file:OptIn(ExperimentalMaterial3Api::class)

package com.masroof.app.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.budget.BudgetStatus
import com.masroof.app.category.Categorizer
import com.masroof.app.category.Category
import com.masroof.app.data.CategorySpend
import com.masroof.app.data.Repo.Companion.money
import com.masroof.app.data.Tx
import com.masroof.app.sms.TxType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class Screen { HOME, SETTINGS }

private val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM")
private val timeFmt = DateTimeFormatter.ofPattern("d MMM, HH:mm")

private fun smsPermissions(): Array<String> = buildList {
    add(Manifest.permission.READ_SMS)
    add(Manifest.permission.RECEIVE_SMS)
    if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

private fun String.toAmount(): Double? = trim().replace(",", "").toDoubleOrNull()

@Composable
fun MasroofApp(vm: MainViewModel) {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    val askPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.refresh()
        vm.loadSuggestions()
    }
    val requestPerms = { askPermissions.launch(smsPermissions()) }

    if (!vm.setupDone) {
        SetupScreen(vm, requestPerms)
        return
    }
    when (screen) {
        Screen.HOME -> HomeScreen(vm, requestPerms, onSettings = { screen = Screen.SETTINGS })
        Screen.SETTINGS -> {
            BackHandler { screen = Screen.HOME }
            SettingsScreen(vm, requestPerms, onBack = { screen = Screen.HOME })
        }
    }
}

// ---------------------------------------------------------------- Setup

@Composable
private fun SetupScreen(vm: MainViewModel, requestPerms: () -> Unit) {
    var untilPayday by rememberSaveable { mutableStateOf("4800") }
    var monthly by rememberSaveable { mutableStateOf("8900") }
    var payday by rememberSaveable { mutableStateOf("26") }

    Scaffold(topBar = { TopAppBar(title = { Text("Masroof · مصروف") }) }) { pad ->
        Column(
            Modifier.padding(pad).padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Set your budget", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Masroof reads your bank SMS on this phone, adds up what you spend, and warns you before you go over. " +
                    "It has no internet access, so nothing leaves your phone.",
                style = MaterialTheme.typography.bodyMedium
            )
            NumberField("Money to spend until next payday (EGP)", untilPayday) { untilPayday = it }
            NumberField("Budget for each month after that (EGP)", monthly) { monthly = it }
            NumberField("Payday (day of month)", payday, decimal = false) { payday = it }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SMS access", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (vm.smsGranted) "Granted. Spending from bank messages will be counted from today."
                        else "Needed to read CIB and Banque Misr messages. Notifications are used for budget warnings.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!vm.smsGranted) {
                        Button(onClick = requestPerms) { Text("Allow SMS & notifications") }
                        RestrictedSettingsHint()
                    }
                }
            }

            val ok = untilPayday.toAmount() != null && monthly.toAmount() != null &&
                (payday.toIntOrNull() ?: 0) in 1..31
            Button(
                onClick = {
                    vm.completeSetup(untilPayday.toAmount()!!, monthly.toAmount()!!, payday.toInt())
                },
                enabled = ok,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Start tracking") }
        }
    }
}

@Composable
private fun RestrictedSettingsHint() {
    val ctx = LocalContext.current
    Text(
        "If Android won't let you allow SMS (apps installed from a file are blocked by default): open App info, " +
            "tap ⋮ in the top corner, choose \"Allow restricted settings\", then come back and tap the button again.",
        style = MaterialTheme.typography.bodySmall
    )
    OutlinedButton(onClick = {
        ctx.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }) { Text("Open App info") }
}

@Composable
private fun NumberField(
    label: String, value: String, decimal: Boolean = true, modifier: Modifier = Modifier, onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() || (decimal && (it == '.' || it == ',')) }) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier.fillMaxWidth()
    )
}

// ---------------------------------------------------------------- Home

@Composable
private fun HomeScreen(vm: MainViewModel, requestPerms: () -> Unit, onSettings: () -> Unit) {
    var showAdd by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Tx?>(null) }
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(vm.message) {
        vm.message?.let { snack.showSnackbar(it); vm.message = null }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Masroof") },
                actions = { IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, "Settings") } }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Filled.Add, "Add cash spending") }
        },
        snackbarHost = { SnackbarHost(snack) }
    ) { pad ->
        val s = vm.status
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!vm.smsGranted) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("SMS access is off, so bank messages aren't being tracked.", fontWeight = FontWeight.SemiBold)
                            Button(onClick = requestPerms) { Text("Allow SMS access") }
                            RestrictedSettingsHint()
                        }
                    }
                }
            }
            if (s != null) {
                item { TodayCard(s) }
                item { PeriodCard(s) }
            }
            if (vm.categories.isNotEmpty()) item { CategoryCard(vm.categories) }
            item {
                Text(
                    "This period's transactions",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            if (vm.txs.isEmpty()) {
                item {
                    Text(
                        "Nothing yet. New CIB / Banque Misr messages will show up here. Use + for cash spending.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            items(vm.txs, key = { it.id }) { tx -> TxRow(tx) { selected = tx } }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showAdd) AddDialog(initialCategory = null, onDismiss = { showAdd = false }) { amount, note, category ->
        vm.addManual(amount, note, category); showAdd = false
    }
    selected?.let { tx -> TxDialog(tx, vm, onDismiss = { selected = null }) }
}

@Composable
private fun TodayCard(s: BudgetStatus) {
    val color = levelColor(s.todayUsedFraction)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Left to spend today", style = MaterialTheme.typography.labelLarge)
            Text(
                money(s.leftToday),
                fontSize = 40.sp, fontWeight = FontWeight.Bold,
                color = if (s.leftToday < 0) Bad else MaterialTheme.colorScheme.onSurface
            )
            LinearProgressIndicator(
                progress = { s.todayUsedFraction.toFloat().coerceIn(0f, 1f) },
                color = color,
                modifier = Modifier.fillMaxWidth().height(8.dp)
            )
            Text(
                "Spent ${money(s.spentToday)} of today's ${money(s.todayAllowance)}",
                style = MaterialTheme.typography.bodyMedium
            )
            if (s.leftToday < 0) {
                Text(
                    "Over by ${money(-s.leftToday)}. The rest of the days get a little less to make up for it.",
                    style = MaterialTheme.typography.bodySmall, color = Bad
                )
            }
        }
    }
}

@Composable
private fun PeriodCard(s: BudgetStatus) {
    val color = levelColor(s.periodUsedFraction)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Until payday · ${s.periodEnd.format(dayFmt)}", style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(money(s.remaining), fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    color = if (s.remaining < 0) Bad else MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.width(8.dp))
                Text("left of ${money(s.periodBudget)}", style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 4.dp))
            }
            LinearProgressIndicator(
                progress = { s.periodUsedFraction.toFloat().coerceIn(0f, 1f) },
                color = color,
                modifier = Modifier.fillMaxWidth().height(8.dp)
            )
            Text("${s.daysLeft} days left · spent ${money(s.spentPeriod)} so far", style = MaterialTheme.typography.bodyMedium)
            val pace = when {
                s.runOutDate != null -> "At this pace the money runs out around ${s.runOutDate.format(dayFmt)}."
                s.projectedTotal > s.periodBudget -> "At this pace you'd go over by ${money(s.projectedTotal - s.periodBudget)}."
                s.spentPeriod > 0 -> "At this pace you'll finish with about ${money(s.periodBudget - s.projectedTotal)} spare."
                else -> "Fair share per day: ${money(s.periodBudget / s.daysLeft.coerceAtLeast(1))}."
            }
            Text(pace, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun CategoryCard(categories: List<CategorySpend>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("By category", style = MaterialTheme.typography.labelLarge)
            categories.forEach { c ->
                val over = c.limit != null && c.spent > c.limit
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Text(c.category.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            money(c.spent) + (c.limit?.let { " of ${money(it)}" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                            color = if (over) Bad else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (c.limit != null) {
                        val used = c.spent / c.limit
                        LinearProgressIndicator(
                            progress = { used.toFloat().coerceIn(0f, 1f) },
                            color = levelColor(used),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

/** Button that opens the category list. [auto] adds a "choose for me" entry, passed on as null. */
@Composable
private fun CategoryPicker(current: Category?, auto: Boolean = false, onPick: (Category?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text("Category: ${current?.label ?: "Automatic"}") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (auto) DropdownMenuItem(text = { Text("Automatic") }, onClick = { open = false; onPick(null) })
            Category.entries.forEach { c ->
                DropdownMenuItem(text = { Text(c.label) }, onClick = { open = false; onPick(c) })
            }
        }
    }
}

@Composable
private fun TxRow(tx: Tx, onClick: () -> Unit) {
    val title = tx.merchant ?: tx.note ?: tx.sender ?: "Cash"
    val time = Instant.ofEpochMilli(tx.time).atZone(ZoneId.systemDefault()).format(timeFmt)
    val (label, amountColor) = when (tx.type) {
        TxType.EXPENSE -> (tx.category.label + if (tx.source == "manual") " · Cash" else "") to MaterialTheme.colorScheme.onSurface
        TxType.INCOME -> "Money in · not counted" to Good
        TxType.CARD_PAYMENT -> "Card payment · not counted" to MaterialTheme.colorScheme.outline
        TxType.IGNORED -> "Ignored" to MaterialTheme.colorScheme.outline
    }
    val counted = tx.type == TxType.EXPENSE && !tx.excluded
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(
                    "$time · ${if (tx.excluded) "Not counted" else label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                (if (tx.type == TxType.INCOME) "+" else "") + money(tx.amount),
                fontWeight = FontWeight.SemiBold,
                color = if (counted) amountColor else MaterialTheme.colorScheme.outline,
                textDecoration = if (tx.excluded) TextDecoration.LineThrough else null
            )
        }
        HorizontalDivider()
    }
}

/** Also used by the widget. The amount is focused first, so the keyboard is ready. */
@Composable
internal fun AddDialog(initialCategory: Category?, onDismiss: () -> Unit, onAdd: (Double, String?, Category?) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(initialCategory) }
    val amountFocus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add cash spending") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField("Amount (EGP)", amount, modifier = Modifier.focusRequester(amountFocus)) { amount = it }
                OutlinedTextField(note, { note = it }, label = { Text("What for (optional)") }, singleLine = true)
                CategoryPicker(category, auto = true) { category = it }
            }
            // Inside the dialog, because the field doesn't exist before its content does.
            LaunchedEffect(Unit) { amountFocus.requestFocus() }
        },
        confirmButton = {
            TextButton(onClick = { amount.toAmount()?.let { onAdd(it, note, category) } }, enabled = (amount.toAmount() ?: 0.0) > 0) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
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
                tx.sender?.let { Text("From: $it", style = MaterialTheme.typography.labelMedium) }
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

// ---------------------------------------------------------------- Settings

@Composable
private fun SettingsScreen(vm: MainViewModel, requestPerms: () -> Unit, onBack: () -> Unit) {
    val p = vm.repo.prefs
    var periodBudget by rememberSaveable { mutableStateOf(p.periodBudget.toLong().toString()) }
    var monthly by rememberSaveable { mutableStateOf(p.monthlyBudget.toLong().toString()) }
    var payday by rememberSaveable { mutableStateOf(p.payday.toString()) }
    var limits by rememberSaveable {
        mutableStateOf(Category.entries.map { p.categoryLimit(it)?.toLong()?.toString() ?: "" })
    }
    var ignore by rememberSaveable { mutableStateOf(p.ignoreWords) }
    var notifyEach by remember { mutableStateOf(p.notifyEachTx) }
    var warnAt by remember { mutableFloatStateOf(p.warnAt) }
    var newSender by remember { mutableStateOf("") }
    var testBody by rememberSaveable { mutableStateOf("") }
    val snack = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { vm.loadSuggestions() }
    LaunchedEffect(vm.message) { vm.message?.let { snack.showSnackbar(it); vm.message = null } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }
            )
        },
        snackbarHost = { SnackbarHost(snack) }
    ) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Section("Budget") {
                val end = vm.status?.periodEnd?.format(dayFmt) ?: "payday"
                NumberField("Budget for this period, until $end (EGP)", periodBudget) { periodBudget = it }
                NumberField("Budget for each month after payday (EGP)", monthly) { monthly = it }
                NumberField("Payday (day of month)", payday, decimal = false) { payday = it }
                Button(
                    onClick = { vm.saveBudget(periodBudget.toAmount() ?: 0.0, monthly.toAmount() ?: 0.0, payday.toIntOrNull()?.coerceIn(1, 31) ?: 26) },
                    enabled = periodBudget.toAmount() != null && monthly.toAmount() != null
                ) { Text("Save budget") }
            }

            Section("Category limits") {
                Text("The most you want to spend in each budget period. Leave empty for no limit. " +
                    "You're warned at 80% and when you go over.", style = MaterialTheme.typography.bodySmall)
                Category.entries.forEachIndexed { i, c ->
                    NumberField("${c.label} (EGP)", limits[i]) { v -> limits = limits.toMutableList().also { it[i] = v } }
                }
                Button(
                    onClick = { vm.saveCategoryLimits(Category.entries.associateWith { limits[it.ordinal].toAmount() }) },
                    enabled = limits.all { it.isBlank() || it.toAmount() != null }
                ) { Text("Save limits") }
            }

            Section("Alerts") {
                Text("Warn me when I've used ${(warnAt * 100).toInt()}% of today's money")
                Slider(value = warnAt, onValueChange = { warnAt = it }, onValueChangeFinished = { vm.setWarnAt(warnAt) },
                    valueRange = 0.5f..0.95f, steps = 8)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Show a note after every purchase", Modifier.weight(1f))
                    Switch(checked = notifyEach, onCheckedChange = { notifyEach = it; vm.setNotifyEach(it) })
                }
                Text("You're also warned at 90% and 100% of the whole period's budget.", style = MaterialTheme.typography.bodySmall)
            }

            Section("Bank senders") {
                if (!vm.smsGranted) {
                    Button(onClick = requestPerms) { Text("Allow SMS access") }
                    RestrictedSettingsHint()
                }
                Text(
                    "Only messages from ticked senders are read. These are senders on your phone whose messages contain amounts:",
                    style = MaterialTheme.typography.bodySmall
                )
                if (vm.suggestions.isEmpty()) Text("No suggestions yet.", style = MaterialTheme.typography.bodySmall)
                vm.suggestions.forEach { sg ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = sg.selected, onCheckedChange = { vm.toggleSender(sg.address, it) })
                        Text("${sg.address}  (${sg.count} messages)")
                    }
                }
                Text("Currently reading: ${p.senders.sorted().joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(newSender, { newSender = it }, label = { Text("Add a sender name") },
                        singleLine = true, modifier = Modifier.weight(1f))
                    TextButton(onClick = { if (newSender.isNotBlank()) { vm.toggleSender(newSender, true); newSender = "" } }) { Text("Add") }
                }
            }

            Section("Messages to skip") {
                OutlinedTextField(
                    ignore, { ignore = it; vm.setIgnoreWords(it) },
                    label = { Text("Ignore messages containing (comma separated)") },
                    supportingText = { Text("For example the name on transfers between your own accounts.") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = { vm.rebuildFromSms() }, enabled = !vm.busy) {
                    Text(if (vm.busy) "Reading…" else "Re-read this period's messages")
                }
                Text(
                    "Use this after changing senders or ignore words. Cash entries you added are kept; " +
                        "changes you made to this period's SMS entries are reset, and deleted ones come back. " +
                        "Categories you chose for a merchant are remembered.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Section("Test a message") {
                Text("Paste a bank SMS to see how Masroof reads it.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(testBody, { testBody = it }, label = { Text("SMS text") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                if (testBody.isNotBlank()) {
                    val r = vm.testParse(testBody)
                    val typeText = when (r.type) {
                        TxType.EXPENSE -> "Counted as spending"
                        TxType.INCOME -> "Money in (not counted)"
                        TxType.CARD_PAYMENT -> "Card payment (not counted)"
                        TxType.IGNORED -> "Ignored"
                    }
                    Text("$typeText${r.amount?.let { " · ${money(it)}" } ?: ""}", fontWeight = FontWeight.SemiBold)
                    r.merchant?.let { Text("Where: $it") }
                    r.cardHint?.let { Text("Card/account: …$it") }
                    Text("Why: ${r.reason}", style = MaterialTheme.typography.bodySmall)
                }
            }

            Section("Privacy") {
                Text(
                    "Masroof has no internet permission. Your messages and spending stay in this app's storage on this phone.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}


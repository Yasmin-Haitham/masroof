package com.masroof.app.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.R
import com.masroof.app.category.Category
import com.masroof.app.data.Repo.Companion.money
import com.masroof.app.sms.TxType
import com.masroof.app.lock.AppLock
import com.masroof.app.lock.rememberOwnerCheck
import com.masroof.app.widget.QuickAddActivity
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

private enum class Screen { HOME, SETTINGS }

val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM")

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
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(vm.message) { vm.message?.let { snack.showSnackbar(it); vm.message = null } }

    Surface(Modifier.fillMaxSize()) {
        Box {
            when {
                !vm.setupDone -> SetupScreen(vm, requestPerms)
                screen == Screen.HOME -> MainPages(vm, requestPerms, onSettings = { screen = Screen.SETTINGS })
                else -> {
                    BackHandler { screen = Screen.HOME }
                    SettingsScreen(vm, requestPerms, onBack = { screen = Screen.HOME })
                }
            }
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 80.dp))
        }
    }
}

// ---------------------------------------------------------------- Pages

private enum class Page(val label: String) { CATEGORIES("Budgets"), HOME("Home"), CARDS("Cards") }

/** Pages side by side: swipe between them or use the floating bar. */
@Composable
private fun MainPages(vm: MainViewModel, requestPerms: () -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = Page.HOME.ordinal) { Page.entries.size }
    fun open(page: Page) { scope.launch { pager.animateScrollToPage(page.ordinal) } }
    BackHandler(enabled = pager.currentPage != Page.HOME.ordinal) { open(Page.HOME) }

    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager) { i ->
            when (Page.entries[i]) {
                Page.CATEGORIES -> CategoriesScreen(vm, onSetLimits = onSettings)
                Page.HOME -> HomeScreen(
                    vm, requestPerms, onSettings,
                    onAdd = { context.startActivity(Intent(context, QuickAddActivity::class.java)) },
                    onCategories = { open(Page.CATEGORIES) }
                )
                Page.CARDS -> CardsScreen(vm)
            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp)
                .shadow(12.dp, CircleShape).background(Color(0xFF1E2C38), CircleShape).border(1.dp, PanelStroke.copy(alpha = 0.55f), CircleShape).padding(5.dp).selectableGroup()
        ) {
            Page.entries.forEach { page ->
                val selected = pager.targetPage == page.ordinal
                Box(
                    Modifier.size(80.dp, 48.dp).clip(CircleShape).then(
                        when {
                            !selected -> Modifier
                            page == Page.HOME -> Modifier.background(SheetColor)
                            else -> Modifier.background(Brush.linearGradient(listOf(SheetColor, Color(0xFFA8D8F0))))
                        }
                    )
                        .selectable(selected, role = Role.Tab) { open(page) },
                    contentAlignment = Alignment.Center
                ) {
                    val tint = if (selected) Color(0xFF34404E) else Color.White
                    when (page) {
                        Page.CATEGORIES -> Icon(painterResource(R.drawable.ic_tab_categories), page.label, tint = tint)
                        Page.HOME -> Icon(Icons.Filled.Home, page.label, tint = tint)
                        Page.CARDS -> Icon(painterResource(R.drawable.ic_tab_cards), page.label, tint = tint)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Setup

@Composable
private fun SetupScreen(vm: MainViewModel, requestPerms: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var untilPayday by rememberSaveable { mutableStateOf("4800") }
    var monthly by rememberSaveable { mutableStateOf("8900") }
    var payday by rememberSaveable { mutableStateOf("26") }

    SheetPage(header = { Text("Masroof · مصروف", fontSize = 26.sp, fontWeight = FontWeight.Bold) }) {
        Text("Set your budget", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Masroof reads your bank SMS on this phone, adds up what you spend, and warns you before you go over. " +
                "It has no internet access, so nothing leaves your phone.",
            style = MaterialTheme.typography.bodyMedium
        )
        NameField(name) { name = it }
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
                vm.saveName(name)
                vm.completeSetup(untilPayday.toAmount()!!, monthly.toAmount()!!, payday.toInt())
            },
            enabled = ok,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Start tracking") }
    }
}

@Composable
fun RestrictedSettingsHint() {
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

// ---------------------------------------------------------------- Settings

@Composable
private fun SettingsScreen(vm: MainViewModel, requestPerms: () -> Unit, onBack: () -> Unit) {
    val p = vm.repo.prefs
    var name by rememberSaveable { mutableStateOf(vm.name.orEmpty()) }
    var periodBudget by rememberSaveable { mutableStateOf(p.periodBudget.toLong().toString()) }
    var monthly by rememberSaveable { mutableStateOf(p.monthlyBudget.toLong().toString()) }
    var payday by rememberSaveable { mutableStateOf(p.payday.toString()) }
    var limits by rememberSaveable {
        mutableStateOf(Category.entries.map { p.categoryLimit(it)?.toLong()?.toString() ?: "" })
    }
    var ignore by rememberSaveable { mutableStateOf(p.ignoreWords) }
    var notifyEach by remember { mutableStateOf(p.notifyEachTx) }
    val context = LocalContext.current
    var appLock by remember { mutableStateOf(p.appLock) }
    fun setLock(on: Boolean) {
        appLock = on
        p.appLock = on
        (context as? Activity)?.let { AppLock.hideFromRecents(it, on) }
    }
    val turnOnLock = rememberOwnerCheck("Turn on the lock") { AppLock.unlock(); setLock(true) }
    var hideAmounts by remember { mutableStateOf(p.hideAmounts) }
    var warnAt by remember { mutableFloatStateOf(p.warnAt) }
    var newSender by remember { mutableStateOf("") }
    var testBody by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { vm.loadSuggestions() }

    SheetPage(
        header = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("Settings", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }
    ) {
        Section("Profile") {
            NameField(name) { name = it; vm.saveName(it) }
        }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Lock Masroof")
                    Text(
                        "Asks for your fingerprint, face or phone PIN. Widgets and notifications still show amounts.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(checked = appLock, onCheckedChange = {
                    when {
                        !it -> setLock(false)
                        AppLock.available(context) -> turnOnLock()
                        else -> vm.message = "Set a screen lock in your phone's settings first"
                    }
                })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Hide amounts on home screen widgets", Modifier.weight(1f))
                Switch(checked = hideAmounts, onCheckedChange = { hideAmounts = it; vm.setHideAmounts(it) })
            }
            Text(
                "Masroof has no internet permission. Your messages and spending stay in this app's storage on this phone.",
                style = MaterialTheme.typography.bodySmall
            )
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


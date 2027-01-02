package com.masroof.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.R
import com.masroof.app.category.Category
import com.masroof.app.data.Repo.Companion.money
import kotlin.math.hypot
import kotlin.math.roundToInt

/** What was just saved, for the green confirmation. */
data class Added(val amount: Double, val category: Category, val leftToday: Double?)

private fun leftTodayText(left: Double) = if (left >= 0) "${money(left)} left today" else "${money(-left)} over for today"

private val Action = Brush.linearGradient(listOf(Color(0xFF9BE3D6), Teal))
private val keys = listOf("123", "456", "789", ".0${Calculator.BACKSPACE}")

/** Keypad for adding cash spending, shown over the app or the home screen. Fills with colour once [added] is set. */
@Composable
fun AddScreen(
    initialCategory: Category?, leftToday: Double?, added: Added?,
    onAdd: (Double, String?, Category?) -> Unit, onClose: () -> Unit,
) = MasroofTheme {
    // Keys and sums read left to right in Arabic too.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        AddContent(initialCategory, leftToday, added, onAdd, onClose)
    }
}

@Composable
private fun AddContent(
    initialCategory: Category?, leftToday: Double?, added: Added?,
    onAdd: (Double, String?, Category?) -> Unit, onClose: () -> Unit,
) {
    var sum by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(initialCategory) }
    val amount = Calculator.result(sum)

    Box(Modifier.fillMaxSize()) {
        // Behind the sheet, not around it: a clickable parent would turn the whole sheet into one button for screen readers.
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(null, null, onClickLabel = "Close", onClick = onClose))
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(shown, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }) {
            Surface(
                Modifier.fillMaxWidth().statusBarsPadding().padding(top = 24.dp),
                shape = SheetShape, border = BorderStroke(1.dp, PanelStroke.copy(alpha = 0.55f))
            ) {
                Column(
                    Modifier.glow().imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryPicker(category, auto = true) { category = it }
                    NoteField(note) { note = it }
                    AmountText(sum)
                    Box(Modifier.heightIn(min = 36.dp), contentAlignment = Alignment.Center) {
                        if (sum.any { it in Calculator.OPERATORS }) Surface(
                            onClick = { if (amount != null && amount > 0) sum = Calculator.plain(amount) },
                            shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                if (amount == null) "Can't divide by zero" else "= ${Calculator.plain(amount)} EGP",
                                Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.SemiBold
                            )
                        } else if (leftToday != null) Text(
                            leftTodayText(leftToday), color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SwipeToAdd(enabled = amount != null && amount > 0) { amount?.let { onAdd(it, note, category) } }
                    Keypad { sum = Calculator.press(sum, it) }
                }
            }
        }
        if (added != null) Confirmation(added, onClose)
    }
}

@Composable
private fun NoteField(note: String, onChange: (String) -> Unit) {
    val style = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
    BasicTextField(
        note, onChange, Modifier.fillMaxWidth().semantics { contentDescription = "What for (optional)" },
        singleLine = true, textStyle = style, cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { field ->
            Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                if (note.isEmpty()) Text("What for? (optional)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                field()
            }
        }
    )
}

@Composable
private fun AmountText(sum: String) {
    val faint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
    Text(
        buildAnnotatedString {
            if (sum.isEmpty()) withStyle(SpanStyle(faint)) { append("0") }
            sum.forEach { if (it in Calculator.OPERATORS) withStyle(SpanStyle(faint)) { append(" $it ") } else append(it) }
            if (sum.none { it in Calculator.OPERATORS }) withStyle(SpanStyle(faint, fontSize = 26.sp)) { append(" EGP") }
        },
        Modifier.heightIn(min = 64.dp),
        fontSize = when { sum.length <= 7 -> 54.sp; sum.length <= 12 -> 38.sp; else -> 25.sp },
        lineHeight = 64.sp, fontWeight = FontWeight.Bold, maxLines = 1
    )
}

@Composable
private fun Keypad(onKey: (Char) -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val keyHeight = if (LocalConfiguration.current.screenHeightDp < 720) 44.dp else 52.dp
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Calculator.OPERATORS.forEach { op ->
            Box(Modifier.size(56.dp, 48.dp).clip(CircleShape).clickable { onKey(op) }, contentAlignment = Alignment.Center) {
                Text("$op", fontSize = 27.sp, color = muted)
            }
        }
    }
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(28.dp)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        keys.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    Surface(onClick = { onKey(key) }, modifier = Modifier.weight(1f).height(keyHeight), shape = CircleShape, color = Color(0xFF304352)) {
                        Box(contentAlignment = Alignment.Center) {
                            if (key == Calculator.BACKSPACE) Icon(painterResource(R.drawable.ic_backspace), "Delete last", tint = muted)
                            else Text("$key", fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

/** Adds only after a swipe most of the way across. Screen readers can press it like a button. */
@Composable
private fun SwipeToAdd(enabled: Boolean, onAdd: () -> Unit) {
    val thumb = 48.dp
    var x by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(56.dp).alpha(if (enabled) 1f else 0.45f).clip(CircleShape).background(DeepTeal.copy(alpha = 0.55f))
            .semantics {
                contentDescription = "Swipe to add"
                if (enabled) onClick("Add") { onAdd(); true } else disabled()
            }
    ) {
        val end = constraints.maxWidth - with(LocalDensity.current) { (thumb + 8.dp).toPx() }
        Box(
            Modifier.fillMaxSize().draggable(
                rememberDraggableState { x = (x + it).coerceIn(0f, end) },
                Orientation.Horizontal, enabled = enabled,
                onDragStopped = {
                    val done = x >= end * 0.8f
                    animate(x, if (done) end else 0f) { value, _ -> x = value }
                    if (done) onAdd()
                }
            )
        ) {
            Text(
                "Swipe to add", Modifier.align(Alignment.Center).alpha(1f - x / end),
                color = Color.White, fontWeight = FontWeight.SemiBold
            )
            Box(
                Modifier.offset { IntOffset(x.roundToInt(), 0) }.padding(4.dp).size(thumb).background(Action, CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Add, null, tint = OnCard) }
        }
    }
}

@Composable
private fun Confirmation(added: Added, onClose: () -> Unit) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(450)) }
    Box(
        Modifier.fillMaxSize()
            .drawBehind { drawCircle(Brush.linearGradient(listOf(DeepTeal, DeepPurple)), grow.value * hypot(size.width, size.height), Offset(size.width, size.height * 0.45f)) }
            .clickable(null, null, onClick = onClose)
            .alpha(grow.value)
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Check, null, Modifier.size(72.dp), tint = Color.White)
            Text("${Calculator.plain(added.amount)} EGP", fontSize = 38.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Added to ${added.category.label}", fontSize = 19.sp, fontWeight = FontWeight.Medium, color = Color.White)
            if (added.leftToday != null) Text(
                leftTodayText(added.leftToday),
                Modifier.padding(top = 12.dp), fontSize = 19.sp, fontWeight = FontWeight.Medium, color = Color.White
            )
        }
        Text("Tap anywhere to close", Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(28.dp), color = Color.White)
    }
}

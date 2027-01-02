package com.masroof.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.masroof.app.R
import com.masroof.app.category.Category
import com.masroof.app.data.CardKey

val SheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

@get:DrawableRes
val Category.icon: Int
    get() = when (this) {
        Category.GROCERIES -> R.drawable.ic_widget_groceries
        Category.DINING -> R.drawable.ic_widget_dining
        Category.TRANSPORT -> R.drawable.ic_widget_transport
        Category.SHOPPING -> R.drawable.ic_cat_shopping
        Category.BILLS -> R.drawable.ic_cat_bills
        Category.HEALTH -> R.drawable.ic_cat_health
        Category.ENTERTAINMENT -> R.drawable.ic_cat_entertainment
        Category.EDUCATION -> R.drawable.ic_cat_education
        Category.TRAVEL -> R.drawable.ic_cat_travel
        Category.TRANSFERS -> R.drawable.ic_cat_transfers
        Category.CASH -> R.drawable.ic_cat_cash
        Category.OTHER -> R.drawable.ic_cat_other
    }

val Category.color: Color
    get() = when (this) {
        Category.GROCERIES -> Color(0xFF86B98A)
        Category.DINING -> Color(0xFFB27F91)
        Category.TRANSPORT -> Color(0xFF78A9D0)
        Category.SHOPPING -> Teal
        Category.BILLS -> Color(0xFFD9A85C)
        Category.HEALTH -> Color(0xFFC47E8A)
        Category.ENTERTAINMENT -> Lavender
        Category.EDUCATION -> Color(0xFF6FA9A0)
        Category.TRAVEL -> Color(0xFF7F92DC)
        Category.TRANSFERS -> Color(0xFF8998A3)
        Category.CASH -> Color(0xFF82BDE0)
        Category.OTHER -> Color(0xFF93A0AA)
    }

/** A card's gradient. [main] is the single colour for its dot on transactions. */
data class CardColors(val main: Color, val start: Color, val end: Color)

private val CashColors = CardColors(Color(0xFF82BDE0), Color(0xFFA8D8F0), Color(0xFF659FC9))
private val bankColors = listOf(
    Regex("^cib") to CardColors(Color(0xFFB2D9B5), Color(0xFFC0E4C2), Color(0xFF76AFA4)),
    Regex("^(banque ?misr|bm)") to CardColors(Color(0xFFA99BE0), Color(0xFFBDB2F0), Color(0xFF9589D2)),
    Regex("^qnb") to CardColors(Color(0xFFF2C878), Color(0xFFFFE0A0), Color(0xFFD9A94F)),
)
private val otherColors = listOf(
    CardColors(Color(0xFFE0A0AE), Color(0xFFF3C6CF), Color(0xFFCB8C99)),
    CardColors(Color(0xFF7CCBC6), Color(0xFFA9E3DE), Color(0xFF5DB0AC)),
    CardColors(Color(0xFFF0B58C), Color(0xFFFFD7B8), Color(0xFFDB9C70)),
    CardColors(Color(0xFF9DB0EC), Color(0xFFC2CEF8), Color(0xFF8799DA)),
)

/**
 * [known] is every card in a fixed order, so a card keeps its colour. A bank's first card gets the bank's colour;
 * its other cards, and other banks, take turns with the rest.
 */
fun cardColors(card: CardKey, known: List<CardKey>): CardColors {
    if (card == CardKey.CASH) return CashColors
    fun own(c: CardKey) = bankColors.firstOrNull { it.first.containsMatchIn(c.bank) }?.second
    fun isFirst(c: CardKey) = known.firstOrNull { own(it) == own(c) }.let { it == null || it == c }
    own(card)?.let { if (isFirst(card)) return it }
    val others = known.filter { it != CardKey.CASH && (own(it) == null || !isFirst(it)) }
    return otherColors[others.indexOf(card).coerceAtLeast(0) % otherColors.size]
}

/** Dark page background: navy, a teal glow top right, a purple one bottom left and, unless the page draws its own, a faint [wave]. */
fun Modifier.glow(wave: Boolean = true): Modifier = drawBehind {
    drawRect(Brush.linearGradient(listOf(Color(0xFF11303E), Ink, Color(0xFF1D1D36)), Offset(size.width, 0f), Offset(0f, size.height)))
    val reach = size.width * 1.05f
    fun light(color: Color, center: Offset) =
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.45f), Color.Transparent), center, reach), reach, center)
    light(DeepTeal, Offset(size.width, 0f))
    light(DeepPurple, Offset(0f, size.height))
    if (!wave) return@drawBehind

    val top = size.height * 0.27f
    val curve = Path().apply {
        moveTo(0f, top + size.width * 0.34f)
        cubicTo(size.width * 0.35f, top + size.width * 0.5f, size.width * 0.55f, top + size.width * 0.02f, size.width, top - size.width * 0.12f)
    }
    val colors = listOf(Teal.copy(alpha = 0.05f), Teal.copy(alpha = 0.22f), Lavender.copy(alpha = 0.32f))
    drawPath(curve, Brush.horizontalGradient(colors), style = Stroke(1.dp.toPx()))
    curve.lineTo(size.width, top + size.width * 0.3f)
    curve.cubicTo(size.width * 0.7f, top + size.width * 0.3f, size.width * 0.4f, top + size.width * 0.75f, 0f, top + size.width * 0.34f)
    drawPath(curve, Brush.horizontalGradient(colors.map { it.copy(alpha = it.alpha * 0.35f) }))
}

/** A see-through panel with a thin border, for the dark pages. */
fun Modifier.glass(shape: Shape): Modifier =
    clip(shape).background(DarkPanel.copy(alpha = 0.72f)).border(1.dp, PanelStroke.copy(alpha = 0.55f), shape)

/** White icon on a darkened [color], so pale colours stay readable. */
@Composable
fun RoundIcon(@DrawableRes icon: Int, color: Color, size: Dp, modifier: Modifier = Modifier, shape: Shape = CircleShape) {
    Box(modifier.size(size).background(lerp(color, Ink, 0.42f), shape), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, Modifier.size(size * 0.52f), tint = Color.White)
    }
}

/** A dark [header] above a light sheet that reaches the bottom of the screen. The whole page scrolls. */
@Composable
fun SheetPage(header: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    var headerHeight by remember { mutableIntStateOf(0) }
    BoxWithConstraints(Modifier.fillMaxSize().glow().imePadding()) {
        val sheetHeight = maxHeight - with(LocalDensity.current) { headerHeight.toDp() }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Column(
                Modifier.fillMaxWidth().onSizeChanged { headerHeight = it.height }.statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                content = header
            )
            SheetTheme {
                Surface(Modifier.fillMaxWidth().heightIn(min = sheetHeight.coerceAtLeast(0.dp)), shape = SheetShape) {
                    Column(
                        Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp), content = content
                    )
                }
            }
        }
    }
}

/** Pill that opens the category list. [auto] adds a "choose for me" entry, passed on as null. */
@Composable
fun CategoryPicker(current: Category?, auto: Boolean = false, onPick: (Category?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Surface(onClick = { open = true }, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
            Row(
                Modifier.padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                if (current != null) Icon(painterResource(current.icon), null, Modifier.size(18.dp))
                Text(current?.label ?: "Category: automatic", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Icon(Icons.Filled.ArrowDropDown, "Change category")
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (auto) DropdownMenuItem(text = { Text("Automatic") }, onClick = { open = false; onPick(null) })
            Category.entries.forEach { c ->
                DropdownMenuItem(
                    text = { Text(c.label) },
                    leadingIcon = { Icon(painterResource(c.icon), null, Modifier.size(20.dp)) },
                    onClick = { open = false; onPick(c) }
                )
            }
        }
    }
}

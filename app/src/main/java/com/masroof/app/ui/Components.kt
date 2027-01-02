package com.masroof.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

/** Dark enough for a white icon on top. */
val Category.color: Color
    get() = when (this) {
        Category.GROCERIES -> Color(0xFF1E8E5A)
        Category.DINING -> Color(0xFFD9651B)
        Category.TRANSPORT -> Color(0xFF1B7FD1)
        Category.SHOPPING -> Color(0xFF6C5CE7)
        Category.BILLS -> Color(0xFF8A6D00)
        Category.HEALTH -> Color(0xFFD6336C)
        Category.ENTERTAINMENT -> Color(0xFF9C36B5)
        Category.EDUCATION -> Color(0xFF0B7285)
        Category.TRAVEL -> Color(0xFF3B5BDB)
        Category.TRANSFERS -> Color(0xFF5F6B7A)
        Category.CASH -> Color(0xFF4B7A1A)
        Category.OTHER -> Color(0xFF6B6E73)
    }

private val CashBlue = Color(0xFF0A74C7)
private val cardColors = listOf(
    Color(0xFFFFE01B), Color(0xFF1FF0C0), Color(0xFFFF9F43), Color(0xFFFF8FB8), Color(0xFFC3A6FF), Color(0xFFB8E04A),
)

/** [known] is every card in a fixed order, so a card keeps its colour. Dark text suits all but cash. */
fun cardColor(card: CardKey, known: List<CardKey>): Color =
    if (card == CardKey.CASH) CashBlue else cardColors[known.indexOf(card).coerceAtLeast(0) % cardColors.size]

/** The blue light in the top corner of each dark page. */
fun Modifier.glow(): Modifier = drawBehind {
    val center = Offset(size.width, 130.dp.toPx())
    val radius = 330.dp.toPx()
    drawCircle(Brush.radialGradient(listOf(Color(0xFF1D4A63), Color.Transparent), center, radius), radius, center)
}

@Composable
fun RoundIcon(@DrawableRes icon: Int, background: Color, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).background(background, CircleShape), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, Modifier.size(size * 0.52f), tint = Color.White)
    }
}

/** A dark [header] above a white sheet that reaches the bottom of the screen. The whole page scrolls. */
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

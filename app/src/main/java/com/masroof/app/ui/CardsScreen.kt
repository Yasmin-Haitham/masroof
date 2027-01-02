package com.masroof.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.masroof.app.R
import com.masroof.app.data.CardKey
import com.masroof.app.data.CardSpend
import com.masroof.app.data.Repo.Companion.money
import com.masroof.app.data.cardSpending

@Composable
fun CardsScreen(vm: MainViewModel) {
    val cards = cardSpending(vm.txs)
    Column(
        Modifier.fillMaxSize().glow().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text("Cards", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Spent this period, by card", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (cards.isEmpty()) Text("Nothing yet. Cards show up here once your bank's messages arrive.")
        cards.forEach { BankCard(it, cardColors(it.key, vm.knownCards), Modifier.fillMaxWidth().height(168.dp)) }
    }
}

/** One card, drawn like the real thing. Fills the width and height it's given. */
@Composable
private fun BankCard(card: CardSpend, colors: CardColors, modifier: Modifier) {
    val cash = card.key == CardKey.CASH
    val last4 = card.key.last4
    val shape = RoundedCornerShape(20.dp)
    val muted = OnCard.copy(alpha = 0.86f)
    Column(
        modifier.clip(shape).background(Brush.linearGradient(listOf(colors.start, colors.end)))
            .drawBehind { waves() }.border(1.dp, Color.White.copy(alpha = 0.33f), shape).padding(horizontal = 18.dp, vertical = 15.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(card.name, Modifier.weight(1f), color = OnCard, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (last4 != null) Icon(painterResource(R.drawable.ic_contactless), null, Modifier.size(22.dp), tint = OnCard)
        }
        if (last4 != null) Row(
            Modifier.clearAndSetSemantics { contentDescription = "Card ending $last4" },
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Chip()
            repeat(3) { Text("••••", color = OnCard, fontSize = 18.sp, letterSpacing = 1.sp) }
            Text(last4, color = OnCard, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
        } else Text(if (cash) "Added by you" else "No card number", color = OnCard)
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("Spent this period", color = muted, fontSize = 13.sp, lineHeight = 16.sp)
                Row {
                    Text(money(card.spent).removeSuffix(" EGP"), Modifier.alignByBaseline(), color = OnCard, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(" EGP", Modifier.alignByBaseline(), color = OnCard, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Column(Modifier.padding(start = 8.dp)) {
                Text(if (cash) "Entries" else "Payments", color = muted, fontSize = 13.sp, lineHeight = 16.sp)
                Text("${card.count}", color = OnCard, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Nearly invisible, so the text stays the focus. */
private fun DrawScope.waves() {
    val (w, h) = size
    fun wave(from: Float, rise: Float) = Path().apply {
        moveTo(w * from, h)
        cubicTo(w * (from + 0.25f), h * 0.95f, w * (from + 0.22f), h * (rise + 0.1f), w, h * rise)
    }
    listOf(wave(0.3f, 0.28f), wave(0.5f, 0.55f)).forEach {
        drawPath(it, Color.White.copy(alpha = 0.28f), style = Stroke(1.dp.toPx()))
        it.lineTo(w, h)
        drawPath(it, Color.White.copy(alpha = 0.09f))
    }
}

@Composable
private fun Chip() = Canvas(Modifier.size(32.dp, 24.dp)) {
    val round = CornerRadius(5.dp.toPx())
    val line = Color(0xFF9A6B1E)
    val stroke = Stroke(1.dp.toPx())
    drawRoundRect(Brush.linearGradient(listOf(Color(0xFFFFE3A3), Color(0xFFD79E45))), cornerRadius = round)
    drawRoundRect(line, cornerRadius = round, style = stroke)
    val (w, h) = size
    listOf(0.35f, 0.65f).forEach { y ->
        drawLine(line, Offset(0f, h * y), Offset(w * 0.34f, h * y), stroke.width)
        drawLine(line, Offset(w * 0.66f, h * y), Offset(w, h * y), stroke.width)
    }
    drawRoundRect(line, Offset(w * 0.34f, h * 0.2f), Size(w * 0.32f, h * 0.6f), CornerRadius(3.dp.toPx()), stroke)
}

package com.masroof.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        cards.forEach { BankCard(it, cardColor(it.key, vm.knownCards), Modifier.fillMaxWidth().height(184.dp)) }
    }
}

/** One card, drawn like the real thing. Fills the width and height it's given. */
@Composable
fun BankCard(card: CardSpend, color: Color, modifier: Modifier) {
    val cash = card.key == CardKey.CASH
    val muted = Ink.copy(alpha = 0.72f)
    Column(
        modifier.clip(RoundedCornerShape(22.dp)).background(color).drawBehind {
            val center = Offset(size.width * 0.86f, size.height * 1.05f)
            listOf(1.25f, 0.9f, 0.55f).forEach { drawCircle(Ink.copy(alpha = 0.06f), size.height * it, center) }
        }.padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(card.name, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val last4 = card.key.last4
        if (last4 != null) Row(
            Modifier.clearAndSetSemantics { contentDescription = "Card ending $last4" },
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { Text("••••", color = Ink, fontSize = 22.sp, letterSpacing = 1.sp) }
            Text(last4, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
        } else Text(if (cash) "Added by you" else "No card number", color = Ink, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("Spent this period", color = muted, fontSize = 12.sp, lineHeight = 15.sp)
                Row {
                    Text(money(card.spent).removeSuffix(" EGP"), Modifier.alignByBaseline(), color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text(" EGP", Modifier.alignByBaseline(), color = muted, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
            Column(Modifier.padding(start = 8.dp, bottom = 3.dp)) {
                Text(if (cash) "Entries" else "Payments", color = muted, fontSize = 12.sp, lineHeight = 15.sp)
                Text("${card.count}", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column {
            Text("Cards", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Spent this period, by card", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (cards.isEmpty()) Text("Nothing yet. Cards show up here once your bank's messages arrive.")
        cards.forEach { BankCard(it, cardColor(it.key, vm.knownCards)) }
    }
}

@Composable
private fun BankCard(card: CardSpend, color: Color) {
    val cash = card.key == CardKey.CASH
    val text = if (cash) Color.White else Ink
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier.fillMaxWidth().height(156.dp).shadow(16.dp, shape, ambientColor = color, spotColor = color).clip(shape).background(color)
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.16f), size.width * 0.62f, Offset(size.width * 0.3f, size.height * 1.5f))
                drawCircle(Color.White.copy(alpha = 0.26f), size.width * 0.27f, Offset(size.width * 0.9f, size.height * 1.15f))
            }
            .padding(18.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Text(card.name, Modifier.weight(1f), color = text, fontWeight = FontWeight.SemiBold)
            Text(
                if (cash) "added by you" else card.key.last4?.let { "•••• $it" } ?: "no card number",
                color = text, fontWeight = FontWeight.Medium
            )
        }
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(money(card.spent), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = text)
            val noun = if (cash) (if (card.count == 1) "entry" else "entries") else (if (card.count == 1) "payment" else "payments")
            Text("${card.count} $noun", color = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.ui.components.BoldText
import com.example.ui.components.EmptyState
import com.example.ui.components.MutedText
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionTitle
import com.example.ui.components.TerbButton
import com.example.ui.components.TerbCard
import com.example.ui.components.etb
import com.example.ui.components.summary
import com.example.ui.components.title
import com.example.ui.components.tr
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbRed
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.TerbViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun shortDate(millis: Long): String = SimpleDateFormat("dd MMM, HH:mm", Locale.ENGLISH).format(Date(millis))

@Composable
fun OrdersScreen(viewModel: TerbViewModel) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val orders by viewModel.customerOrders.collectAsStateWithLifecycle()
    val (past, active) = orders.partition { it.status.isFinished }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ScreenHeader(tr("orders_tab"), onBack = null)
        when {
            user == null -> EmptyState("🧾", tr("sign_in"), tr("sign_in_orders_text")) { TerbButton(tr("sign_in"), { viewModel.navigateTo(AppScreen.AUTH) }) }
            orders.isEmpty() -> EmptyState("🧾", tr("no_orders"), tr("cart_empty_text")) { TerbButton(tr("order_now"), { viewModel.navigateTo(AppScreen.HOME) }) }
            else -> LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                if (active.isNotEmpty()) { item { SectionTitle(tr("active_orders")) }; items(active, key = { it.id }) { OrderCard(it, viewModel) } }
                if (past.isNotEmpty()) { item { SectionTitle(tr("past_orders")) }; items(past, key = { it.id }) { OrderCard(it, viewModel) } }
            }
        }
    }
}

@Composable
private fun OrderCard(o: Order, viewModel: TerbViewModel) {
    TerbCard(Modifier.padding(bottom = 8.dp).testTag("order_${o.orderNo}"), onClick = { viewModel.trackOrder(o.id) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { BoldText(o.title(), Modifier.weight(1f), maxLines = 1); BoldText(etb(o.total)) }
        MutedText(o.summary(), maxLines = 2)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    tr("status_" + o.status.key), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                    color = if (o.status == OrderStatus.CANCELLED) TerbRed else TerbEmerald
                )
                MutedText("${o.orderNo} • ${shortDate(o.createdAt)}")
            }
            if (o.status.isFinished && !o.isParcel) TextButton(onClick = { viewModel.reorder(o) }) {
                Text(tr("reorder"), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

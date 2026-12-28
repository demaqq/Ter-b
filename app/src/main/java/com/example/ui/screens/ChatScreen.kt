package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ChatChannel
import com.example.ui.components.EmptyState
import com.example.ui.components.ScreenHeader
import com.example.ui.components.TerbChip
import com.example.ui.components.TerbField
import com.example.ui.components.tr
import com.example.ui.theme.TerbInk
import com.example.ui.theme.TerbYellow
import com.example.ui.viewmodel.TerbViewModel

@Composable
fun ChatScreen(viewModel: TerbViewModel) {
    val target by viewModel.chat.collectAsStateWithLifecycle()
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    val customerOrders by viewModel.customerOrders.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) list.animateScrollToItem(messages.lastIndex) }
    val isCustomer = customerOrders.any { it.id == target?.orderId }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        ScreenHeader(tr(if (!isCustomer) "chat_customer" else if (target?.channel == ChatChannel.STORE) "chat_store" else "chat_driver"), viewModel::navigateBack)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (messages.isEmpty()) item { EmptyState("💬", tr("chat_empty"), tr("chat_empty_text")) }
            items(messages, key = { it.id }) { m ->
                val mine = m.senderId == user?.uid
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                    Surface(
                        shape = RoundedCornerShape(16.dp, 16.dp, if (mine) 4.dp else 16.dp, if (mine) 16.dp else 4.dp),
                        color = if (mine) TerbYellow else MaterialTheme.colorScheme.surface, shadowElevation = 1.dp, modifier = Modifier.widthIn(max = 290.dp)
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(m.text, color = if (mine) TerbInk else MaterialTheme.colorScheme.onSurface)
                            Text(shortDate(m.at).substringAfter(", "), fontSize = 10.sp, color = if (mine) TerbInk.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.End))
                        }
                    }
                }
            }
        }
        if (isCustomer && target?.channel == ChatChannel.COURIER) LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("quick_gate", "quick_call", "quick_where")) { k -> val text = tr(k); TerbChip(text, false, { viewModel.sendMessage(text) }) }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TerbField(input, { input = it.take(500) }, tr("type_message"), Modifier.weight(1f).testTag("chat_input"))
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = { viewModel.sendMessage(input); input = "" }, enabled = input.isNotBlank(), modifier = Modifier.testTag("chat_send"),
                colors = IconButtonDefaults.iconButtonColors(containerColor = TerbYellow, contentColor = TerbInk)
            ) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = tr("send")) }
        }
    }
}

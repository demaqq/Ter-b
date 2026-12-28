package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.MenuItem
import com.example.ui.components.BoldText
import com.example.ui.components.EmptyState
import com.example.ui.components.ItemImage
import com.example.ui.components.LocalLanguage
import com.example.ui.components.MutedText
import com.example.ui.components.QuantityStepper
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionTitle
import com.example.ui.components.TerbButton
import com.example.ui.components.TerbCard
import com.example.ui.components.displayName
import com.example.ui.components.etb
import com.example.ui.components.tr
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbInk
import com.example.ui.theme.TerbRed
import com.example.ui.theme.TerbYellow
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.TerbViewModel

@Composable
fun StoreDetailScreen(viewModel: TerbViewModel) {
    val selected by viewModel.selectedStore.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val language = LocalLanguage.current
    val store = selected

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ScreenHeader(store?.displayName(language).orEmpty(), viewModel::navigateBack) {
            if (store != null) {
                IconButton(onClick = { viewModel.navigateTo(AppScreen.MAP) }) {
                    Icon(Icons.Default.Map, contentDescription = tr("map_tab"), tint = MaterialTheme.colorScheme.onSurface)
                }
                val fav = store.id in favorites
                IconButton(onClick = { viewModel.toggleFavorite(store.id) }) {
                    Icon(if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = tr("favorite"), tint = if (fav) TerbRed else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        if (store == null) { EmptyState("🏪", tr("no_shops"), tr("no_shops_text")); return@Column }

        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                TerbCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ItemImage(store.emoji, "", 64.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            BoldText(store.address)
                            MutedText(store.tags.joinToString(" • "))
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (store.isOpen) tr("open_now") + " • " + storeEstimate(store, viewModel) else tr("closed_now"),
                                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (store.isOpen) TerbEmerald else TerbRed
                            )
                        }
                    }
                }
                SectionTitle(tr("menu"))
            }
            items(store.menuItems, key = { it.id }) { item ->
                MenuItemRow(
                    item, if (cart.storeId == store.id) cart.lines.firstOrNull { it.item.id == item.id }?.quantity ?: 0 else 0, store.isOpen && item.available,
                    onAdd = { viewModel.addToCart(store, item) }, onChange = { viewModel.changeQuantity(store.id, item.id, it) }
                )
            }
        }
        if (!cart.isEmpty) Surface(
            shape = RoundedCornerShape(18.dp), color = TerbYellow, shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("store_view_cart")
        ) {
            Row(Modifier.clickable { viewModel.navigateTo(AppScreen.CART_CHECKOUT) }.padding(horizontal = 18.dp, vertical = 15.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${tr("view_cart")} (${cart.count})", fontWeight = FontWeight.Bold, color = TerbInk)
                Text(etb(cart.subtotal), fontWeight = FontWeight.Black, color = TerbInk)
            }
        }
    }
}

@Composable
private fun MenuItemRow(item: MenuItem, quantity: Int, canOrder: Boolean, onAdd: () -> Unit, onChange: (Int) -> Unit) {
    val language = LocalLanguage.current
    TerbCard(Modifier.testTag("menu_item_${item.id}").alpha(if (canOrder) 1f else 0.55f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BoldText((if (item.vegetarian) "🌱 " else "") + item.displayName(language))
                if (item.description.isNotBlank()) MutedText(item.description, Modifier.padding(top = 2.dp), maxLines = 3)
                Spacer(Modifier.height(6.dp))
                Text(etb(item.price), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ItemImage(item.emoji, item.imageUrl, 72.dp)
                Spacer(Modifier.height(8.dp))
                when {
                    !item.available -> Text(tr("sold_out"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TerbRed)
                    quantity > 0 -> QuantityStepper(quantity, onChange, item.id)
                    canOrder -> TerbButton(tr("add"), onAdd, Modifier.testTag("menu_add_${item.id}"))
                    else -> Box(Modifier.size(1.dp))
                }
            }
        }
    }
}

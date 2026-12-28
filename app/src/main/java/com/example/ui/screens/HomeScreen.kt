package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.GeoCoordinate
import com.example.model.Store
import com.example.model.StoreCategory
import com.example.ui.components.BoldText
import com.example.ui.components.EmptyState
import com.example.ui.components.ItemImage
import com.example.ui.components.LocalLanguage
import com.example.ui.components.MutedText
import com.example.ui.components.SectionTitle
import com.example.ui.components.TerbButton
import com.example.ui.components.TerbCard
import com.example.ui.components.TerbChip
import com.example.ui.components.displayName
import com.example.ui.components.etb
import com.example.ui.components.title
import com.example.ui.components.tr
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbInk
import com.example.ui.theme.TerbRed
import com.example.ui.theme.TerbYellow
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.TerbViewModel
import com.example.util.Geo

internal fun Store.matches(query: String): Boolean {
    val q = query.trim()
    return q.isEmpty() || (listOf(name, amharicName, neighborhood) + tags + menuItems.flatMap { listOf(it.name, it.amharicName) })
        .any { it.contains(q, ignoreCase = true) }
}

@Composable
fun HomeScreen(viewModel: TerbViewModel) {
    val stores by viewModel.stores.collectAsStateWithLifecycle()
    val category by viewModel.category.collectAsStateWithLifecycle()
    val search by viewModel.search.collectAsStateWithLifecycle()
    val orders by viewModel.customerOrders.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val language = LocalLanguage.current

    val active = orders.filter { !it.status.isFinished }
    // Open shops first; the order inside each group stays stable.
    val shown = remember(stores, category, search) {
        stores.orEmpty().filter { (category == StoreCategory.ALL || it.category == category) && it.matches(search) }.sortedByDescending { it.isOpen }
    }
    val popular = remember(stores) { stores.orEmpty().filter { it.isOpen }.flatMap { s -> s.menuItems.filter { it.popular && it.available }.map { s to it } } }

    LazyColumn(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentPadding = PaddingValues(bottom = 24.dp)) {
        if (!config.acceptingOrders) item {
            TerbCard(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp), border = TerbRed) { BoldText(tr("err_paused")) }
        }
        items(active, key = { "active_" + it.id }) { o ->
            TerbCard(
                Modifier.padding(horizontal = 16.dp).padding(top = 12.dp).testTag("home_active_order"), onClick = { viewModel.trackOrder(o.id) },
                border = TerbEmerald, color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { BoldText(tr("status_" + o.status.key)); MutedText("${o.title()} • ${o.orderNo}", maxLines = 1) }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = tr("track_order"), tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        item {
            OutlinedTextField(
                value = search, onValueChange = viewModel::setSearch, singleLine = true,
                placeholder = { Text(tr("search_hint"), style = MaterialTheme.typography.bodyMedium, maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer) },
                trailingIcon = {
                    if (search.isNotEmpty()) IconButton(onClick = { viewModel.setSearch("") }) {
                        Icon(Icons.Default.Close, contentDescription = tr("clear"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TerbYellow, unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).testTag("home_search")
            )
        }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StoreCategory.entries.filter { it != StoreCategory.PACKAGE }) { c ->
                    TerbChip(tr(c.key), c == category, { viewModel.setCategory(c) }, Modifier.testTag("home_category_${c.key}"), categoryIcon(c))
                }
            }
        }
        if (search.isBlank() && category == StoreCategory.ALL) {
            item { ParcelBanner { viewModel.navigateTo(AppScreen.EXPRESS_PKG) } }
            if (popular.isNotEmpty()) item {
                SectionTitle(tr("featured_items"), Modifier.padding(horizontal = 16.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(popular, key = { (s, i) -> s.id + i.id }) { (store, item) ->
                        Surface(
                            shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.width(168.dp)
                        ) {
                            Column(Modifier.clickable { viewModel.openStore(store.id) }.padding(12.dp)) {
                                ItemImage(item.emoji, item.imageUrl, 88.dp, Modifier.fillMaxWidth())
                                Spacer(Modifier.height(8.dp))
                                BoldText(item.displayName(language), maxLines = 1)
                                MutedText(store.displayName(language), maxLines = 1)
                                Text(etb(item.price), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(vertical = 6.dp))
                                TerbButton(tr("add"), { viewModel.addToCart(store, item) }, Modifier.fillMaxWidth().testTag("home_add_${item.id}"))
                            }
                        }
                    }
                }
            }
        }
        item { SectionTitle(tr("shops"), Modifier.padding(horizontal = 16.dp)) }
        when {
            stores == null -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = TerbYellow) }
            }
            shown.isEmpty() -> item {
                if (stores.isNullOrEmpty()) EmptyState("🏪", tr("no_shops"), tr("no_shops_text"))
                else EmptyState("🔍", tr("no_results"), tr("no_results_text")) {
                    TerbButton(tr("clear"), { viewModel.setSearch(""); viewModel.setCategory(StoreCategory.ALL) })
                }
            }
            else -> items(shown, key = { it.id }) { StoreCard(it, viewModel, Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) }
        }
    }
}

internal fun categoryIcon(c: StoreCategory) = when (c) {
    StoreCategory.ALL -> Icons.Default.GridView
    StoreCategory.RESTAURANTS -> Icons.Default.Restaurant
    StoreCategory.GROCERIES -> Icons.Default.ShoppingBag
    StoreCategory.PACKAGE -> Icons.Default.LocalShipping
    StoreCategory.PHARMACY -> Icons.Default.LocalPharmacy
    StoreCategory.BAKERY -> Icons.Default.BakeryDining
}

/** "about 35 min • 50 ETB". Without an address only the fee is known. */
@Composable
internal fun storeEstimate(store: Store, viewModel: TerbViewModel): String {
    val address by viewModel.address.collectAsStateWithLifecycle()
    val vehicle by viewModel.vehicle.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val fee = tr("delivery_n", etb(config.fee(vehicle)))
    val a = address ?: return fee
    val minutes = store.prepMinutes + Geo.rideMinutes(store.coordinate, GeoCoordinate(a.latitude, a.longitude), vehicle)
    return tr("about_min", minutes) + " • " + fee
}

@Composable
internal fun StoreCard(store: Store, viewModel: TerbViewModel, modifier: Modifier = Modifier) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val language = LocalLanguage.current
    val fav = store.id in favorites
    TerbCard(modifier.testTag("store_card_${store.id}"), onClick = { viewModel.openStore(store.id) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ItemImage(store.emoji, "", 64.dp, Modifier.alpha(if (store.isOpen) 1f else 0.5f))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                BoldText(store.displayName(language), maxLines = 1)
                MutedText((listOf(store.neighborhood) + store.tags.take(2)).joinToString(" • "), maxLines = 1)
                Spacer(Modifier.height(4.dp))
                if (store.isOpen) Text(storeEstimate(store, viewModel), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                else Text(tr("closed_now"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TerbRed)
            }
            IconButton(onClick = { viewModel.toggleFavorite(store.id) }, modifier = Modifier.testTag("fav_${store.id}")) {
                Icon(
                    if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = tr("favorite"),
                    tint = if (fav) TerbRed else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ParcelBanner(onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 14.dp).height(120.dp).clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick).testTag("home_parcel_banner")
    ) {
        Image(painterResource(R.drawable.img_addis_map_banner), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(TerbInk.copy(alpha = 0.92f), TerbInk.copy(alpha = 0.35f)))))
        Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("parcel_banner"), style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(tr("parcel_banner_text"), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
            }
            Surface(shape = androidx.compose.foundation.shape.CircleShape, color = TerbYellow, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TerbInk) }
            }
        }
    }
}

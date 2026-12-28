package com.example.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.TerbInk
import com.example.ui.theme.TerbYellow
import com.example.ui.viewmodel.AppScreen

private data class Tab(val screen: AppScreen, val label: String, val on: ImageVector, val off: ImageVector)

private val tabs = listOf(
    Tab(AppScreen.HOME, "home", Icons.Filled.Home, Icons.Outlined.Home),
    Tab(AppScreen.MAP, "map_tab", Icons.Filled.Map, Icons.Outlined.Map),
    Tab(AppScreen.EXPRESS_PKG, "parcel_tab", Icons.Filled.LocalShipping, Icons.Outlined.LocalShipping),
    Tab(AppScreen.ORDERS, "orders_tab", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    Tab(AppScreen.PROFILE, "account_tab", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun TerbBottomNav(current: AppScreen, onNavigate: (AppScreen) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
        tabs.forEach { t ->
            val selected = t.screen == current
            NavigationBarItem(
                selected = selected, onClick = { onNavigate(t.screen) }, modifier = Modifier.testTag("nav_${t.label}"),
                icon = { Icon(if (selected) t.on else t.off, contentDescription = null, modifier = Modifier.size(23.dp)) },
                label = {
                    Text(tr(t.label), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = TerbInk, selectedTextColor = MaterialTheme.colorScheme.onSurface, indicatorColor = TerbYellow,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant, unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

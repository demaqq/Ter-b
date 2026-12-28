package com.example.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Language
import com.example.model.TerbStrings
import com.example.ui.theme.TerbYellow
import com.example.ui.viewmodel.AppScreen

@Composable
fun TerbBottomNav(
    currentScreen: AppScreen,
    selectedLanguage: Language,
    onNavigate: (AppScreen) -> Unit
) {
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = Color(0xFF0F172A),
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        indicatorColor = TerbYellow,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    NavigationBar(
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        // 1. Home Discovery
        val homeSelected = currentScreen == AppScreen.HOME || currentScreen == AppScreen.STORE_DETAIL
        NavigationBarItem(
            selected = homeSelected,
            onClick = { onNavigate(AppScreen.HOME) },
            modifier = Modifier.testTag("nav_home"),
            icon = {
                Icon(
                    if (homeSelected) Icons.Filled.Home else Icons.Outlined.Home,
                    contentDescription = "Home",
                    modifier = Modifier.size(23.dp)
                )
            },
            label = {
                Text(
                    text = TerbStrings.get("home", selectedLanguage),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (homeSelected) FontWeight.Bold else FontWeight.Medium
                )
            },
            colors = itemColors
        )

        // 2. Dedicated Addis Ababa MapScreen
        val mapSelected = currentScreen == AppScreen.MAP
        NavigationBarItem(
            selected = mapSelected,
            onClick = { onNavigate(AppScreen.MAP) },
            modifier = Modifier.testTag("nav_map"),
            icon = {
                Icon(
                    if (mapSelected) Icons.Filled.Map else Icons.Outlined.Map,
                    contentDescription = "Explore Map",
                    modifier = Modifier.size(23.dp)
                )
            },
            label = {
                Text(
                    text = TerbStrings.get("map_tab", selectedLanguage),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (mapSelected) FontWeight.Bold else FontWeight.Medium
                )
            },
            colors = itemColors
        )

        // 3. Express Package Delivery
        val expressSelected = currentScreen == AppScreen.EXPRESS_PKG
        NavigationBarItem(
            selected = expressSelected,
            onClick = { onNavigate(AppScreen.EXPRESS_PKG) },
            modifier = Modifier.testTag("nav_express"),
            icon = {
                Icon(
                    if (expressSelected) Icons.Filled.LocalShipping else Icons.Outlined.LocalShipping,
                    contentDescription = "Express Package",
                    modifier = Modifier.size(23.dp)
                )
            },
            label = {
                Text(
                    text = TerbStrings.get("express_pkg", selectedLanguage),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (expressSelected) FontWeight.Bold else FontWeight.Medium
                )
            },
            colors = itemColors
        )

        // 4. Live Order Tracking
        val trackSelected = currentScreen == AppScreen.LIVE_TRACKING
        NavigationBarItem(
            selected = trackSelected,
            onClick = { onNavigate(AppScreen.LIVE_TRACKING) },
            modifier = Modifier.testTag("nav_tracking"),
            icon = {
                Icon(
                    if (trackSelected) Icons.Filled.NearMe else Icons.Outlined.NearMe,
                    contentDescription = "Live Order Tracking",
                    modifier = Modifier.size(23.dp)
                )
            },
            label = {
                Text(
                    text = TerbStrings.get("track_tab", selectedLanguage),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (trackSelected) FontWeight.Bold else FontWeight.Medium
                )
            },
            colors = itemColors
        )

        // 5. Wallet & Profile
        val walletSelected = currentScreen == AppScreen.WALLET || currentScreen == AppScreen.PROFILE
        NavigationBarItem(
            selected = walletSelected,
            onClick = { onNavigate(AppScreen.WALLET) },
            modifier = Modifier.testTag("nav_wallet"),
            icon = {
                Icon(
                    if (walletSelected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet,
                    contentDescription = "Wallet",
                    modifier = Modifier.size(23.dp)
                )
            },
            label = {
                Text(
                    text = TerbStrings.get("wallet", selectedLanguage),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (walletSelected) FontWeight.Bold else FontWeight.Medium
                )
            },
            colors = itemColors
        )
    }
}

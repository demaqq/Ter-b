package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.TerbBottomNav
import com.example.ui.components.TerbTopBar
import com.example.ui.screens.CartAndCheckoutScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DriverPortalScreen
import com.example.ui.screens.ExpressPackageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTrackingScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.StoreDetailScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.TerbViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TerbViewModel = viewModel()
            val isDarkTheme by viewModel.isDarkTheme.collectAsState()
            MyApplicationTheme(darkTheme = isDarkTheme) {
                TerbAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun TerbAppRoot(
    viewModel: TerbViewModel = viewModel()
) {
    val currentScreen by viewModel.currentScreen.collectAsState()
    val selectedLanguage by viewModel.selectedLanguage.collectAsState()
    val currentAddress by viewModel.currentAddress.collectAsState()
    val cartItems by viewModel.cartItems.collectAsState()
    val selectedStore by viewModel.selectedStore.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    val totalCartCount = cartItems.sumOf { it.quantity }

    val showTopBar = currentScreen == AppScreen.HOME ||
        currentScreen == AppScreen.EXPRESS_PKG ||
        currentScreen == AppScreen.DRIVER_PORTAL
    val showBottomNav = currentScreen != AppScreen.STORE_DETAIL &&
        currentScreen != AppScreen.CART_CHECKOUT

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (showTopBar) {
                TerbTopBar(
                    currentAddress = currentAddress,
                    selectedLanguage = selectedLanguage,
                    cartItemsCount = totalCartCount,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { viewModel.toggleTheme() },
                    onLanguageChange = { viewModel.setLanguage(it) },
                    onCartClick = { viewModel.navigateTo(AppScreen.CART_CHECKOUT) },
                    onChatClick = { viewModel.navigateTo(AppScreen.CHAT) },
                    onAddressClick = { viewModel.navigateTo(AppScreen.PROFILE) }
                )
            }
        },
        bottomBar = {
            if (showBottomNav) {
                TerbBottomNav(
                    currentScreen = currentScreen,
                    selectedLanguage = selectedLanguage,
                    onNavigate = { viewModel.navigateTo(it) }
                )
            }
        }
    ) { innerPadding ->
        val handlesOwnTopInset = currentScreen == AppScreen.MAP ||
            currentScreen == AppScreen.STORE_DETAIL ||
            currentScreen == AppScreen.CART_CHECKOUT ||
            currentScreen == AppScreen.CHAT

        val contentModifier = if (handlesOwnTopInset) {
            Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        } else {
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        }

        // Render the active destination directly to avoid detached LayoutNode crashes
        // when exiting GoogleMap/WebView/LazyColumn subtrees inside AnimatedContent.
        Box(modifier = contentModifier) {
            when (currentScreen) {
                AppScreen.HOME -> HomeScreen(viewModel = viewModel)
                AppScreen.MAP -> MapScreen(viewModel = viewModel)
                AppScreen.STORE_DETAIL -> {
                    val store = selectedStore
                    if (store != null) {
                        StoreDetailScreen(store = store, viewModel = viewModel)
                    } else {
                        HomeScreen(viewModel = viewModel)
                    }
                }
                AppScreen.EXPRESS_PKG -> ExpressPackageScreen(viewModel = viewModel)
                AppScreen.CART_CHECKOUT -> CartAndCheckoutScreen(viewModel = viewModel)
                AppScreen.LIVE_TRACKING -> LiveTrackingScreen(viewModel = viewModel)
                AppScreen.CHAT -> ChatScreen(viewModel = viewModel)
                AppScreen.WALLET -> WalletScreen(viewModel = viewModel)
                AppScreen.PROFILE -> ProfileSettingsScreen(viewModel = viewModel)
                AppScreen.DRIVER_PORTAL -> DriverPortalScreen(viewModel = viewModel)
            }
        }
    }
}

package com.example

import android.Manifest
import android.app.Application
import android.os.Build
import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.TerbStrings
import com.example.ui.components.AddressSheet
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.LocalLanguage
import com.example.ui.components.TerbBottomNav
import com.example.ui.components.TerbTopBar
import com.example.ui.components.tr
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartAndCheckoutScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DriverPortalScreen
import com.example.ui.screens.ExpressPackageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTrackingScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.MerchantScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.StoreDetailScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.TABS
import com.example.ui.viewmodel.TerbViewModel
import com.example.util.Notifier

class TerbApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        installAppCheck(this)
        Notifier.createChannels(this)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TerbViewModel = viewModel()
            val dark by viewModel.isDarkTheme.collectAsStateWithLifecycle()
            // The theme is chosen in the app, so the clock and battery must follow it and not the phone's setting.
            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    SystemBarStyle.auto(AColor.TRANSPARENT, AColor.TRANSPARENT) { dark || viewModel.isDemo },
                    SystemBarStyle.auto(AColor.argb(0xe6, 0xff, 0xff, 0xff), AColor.argb(0x80, 0x1b, 0x1b, 0x1b)) { dark }
                )
            }
            MyApplicationTheme(darkTheme = dark) { TerbAppRoot(viewModel) }
        }
    }
}

@Composable
fun TerbAppRoot(viewModel: TerbViewModel) {
    val stack by viewModel.stack.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val address by viewModel.address.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val conflict by viewModel.cartConflict.collectAsStateWithLifecycle()
    val customerOrders by viewModel.customerOrders.collectAsStateWithLifecycle()
    val driver by viewModel.driver.collectAsStateWithLifecycle()
    val screen = stack.last()
    val snackbar = remember { SnackbarHostState() }
    var addressSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(message) {
        message?.let { key ->
            viewModel.clearMessage()
            snackbar.showSnackbar(TerbStrings.get(key, language))
        }
    }

    // Ask for notifications only once there is something to notify about.
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val needsNotifications = customerOrders.any { !it.status.isFinished } || driver?.online == true
    LaunchedEffect(needsNotifications) {
        if (needsNotifications && Build.VERSION.SDK_INT >= 33) runCatching { notifications.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }

    CompositionLocalProvider(LocalLanguage provides language) {
        BackHandler(enabled = stack.size > 1) { viewModel.navigateBack() }
        Scaffold(
            topBar = {
                // The one place that keeps content out from under the status bar, on every screen.
                Column(Modifier.background(if (viewModel.isDemo) DEMO_RED else MaterialTheme.colorScheme.surface).statusBarsPadding()) {
                    if (viewModel.isDemo) DemoBanner()
                    if (screen == AppScreen.HOME) TerbTopBar(
                        address = address?.title, cartCount = cart.count, onLanguage = viewModel::setLanguage,
                        onCart = { viewModel.navigateTo(AppScreen.CART_CHECKOUT) }, onAddress = { addressSheet = true }
                    )
                }
            },
            bottomBar = { if (screen in TABS) TerbBottomNav(screen, viewModel::navigateTo) },
            snackbarHost = { SnackbarHost(snackbar) }
        ) { inner ->
            Box(Modifier.fillMaxSize().padding(inner).consumeWindowInsets(inner)) {
                when (screen) {
                    AppScreen.HOME -> HomeScreen(viewModel)
                    AppScreen.MAP -> MapScreen(viewModel)
                    AppScreen.EXPRESS_PKG -> ExpressPackageScreen(viewModel)
                    AppScreen.ORDERS -> OrdersScreen(viewModel)
                    AppScreen.PROFILE -> ProfileSettingsScreen(viewModel, onAddresses = { addressSheet = true })
                    AppScreen.STORE_DETAIL -> StoreDetailScreen(viewModel)
                    AppScreen.CART_CHECKOUT -> CartAndCheckoutScreen(viewModel, onAddress = { addressSheet = true })
                    AppScreen.LIVE_TRACKING -> LiveTrackingScreen(viewModel)
                    AppScreen.CHAT -> ChatScreen(viewModel)
                    AppScreen.DRIVER_PORTAL -> DriverPortalScreen(viewModel)
                    AppScreen.MERCHANT -> MerchantScreen(viewModel)
                    AppScreen.AUTH -> AuthScreen(viewModel)
                }
            }
        }
        if (addressSheet) AddressSheet(
            viewModel, onPick = { viewModel.chooseAddress(it.id); addressSheet = false }, onDismiss = { addressSheet = false }
        )
        if (conflict != null) ConfirmDialog(
            title = tr("new_cart_title"), text = tr("new_cart_text"), confirm = tr("new_cart_confirm"),
            onConfirm = { viewModel.answerCartConflict(true) }, onDismiss = { viewModel.answerCartConflict(false) }
        )
    }
}

private val DEMO_RED = Color(0xFFB91C1C)

@Composable
private fun DemoBanner() = Text(
    tr("demo_banner"), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
    modifier = Modifier.fillMaxWidth().background(DEMO_RED).padding(horizontal = 12.dp, vertical = 4.dp).testTag("demo_banner")
)

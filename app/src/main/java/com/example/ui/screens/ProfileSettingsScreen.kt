package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.model.Language
import com.example.ui.components.BoldText
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.LocalLanguage
import com.example.ui.components.MutedText
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionTitle
import com.example.ui.components.TerbButton
import com.example.ui.components.TerbCard
import com.example.ui.components.TerbChip
import com.example.ui.components.TerbField
import com.example.ui.components.dial
import com.example.ui.components.openWeb
import com.example.ui.components.tr
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.TerbViewModel

@Composable
fun ProfileSettingsScreen(viewModel: TerbViewModel, onAddresses: () -> Unit) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val address by viewModel.address.collectAsStateWithLifecycle()
    val dark by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val owned by viewModel.ownedStores.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val language = LocalLanguage.current
    val context = LocalContext.current
    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ScreenHeader(tr("account_tab"), onBack = null)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                if (user == null) TerbCard {
                    BoldText(tr("welcome")); MutedText(tr("sign_in_why"))
                    Spacer(Modifier.height(10.dp))
                    TerbButton(tr("sign_in"), { viewModel.navigateTo(AppScreen.AUTH) }, Modifier.fillMaxWidth().testTag("profile_sign_in"))
                } else TerbCard(onClick = { editing = !editing }) {
                    BoldText(profile?.name ?: user?.email.orEmpty())
                    MutedText(listOfNotNull(profile?.phone, user?.email).joinToString(" • "))
                    if (editing) {
                        var name by remember { mutableStateOf(profile?.name.orEmpty()) }
                        var phone by remember { mutableStateOf(profile?.phone.orEmpty()) }
                        TerbField(name, { name = it }, tr("full_name"), Modifier.padding(top = 8.dp))
                        TerbField(phone, { phone = it }, tr("phone"), Modifier.padding(vertical = 8.dp), keyboard = KeyboardType.Phone)
                        TerbButton(tr("save"), { viewModel.saveProfile(name, phone); editing = false }, Modifier.fillMaxWidth(), enabled = !busy)
                    }
                }
            }
            if (owned.isNotEmpty()) item { Entry(Icons.Default.Storefront, tr("my_shop"), tr("my_shop_text"), "profile_shop") { viewModel.navigateTo(AppScreen.MERCHANT) } }
            item { Entry(Icons.Default.TwoWheeler, tr("courier_portal"), tr("courier_portal_text"), "profile_driver") { viewModel.navigateTo(if (user == null) AppScreen.AUTH else AppScreen.DRIVER_PORTAL) } }
            item { Entry(Icons.Default.LocationOn, tr("saved_addresses"), address?.fullAddress ?: tr("choose_address"), "profile_addresses", onAddresses) }
            item {
                SectionTitle(tr("language_select"))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Language.entries) { l -> TerbChip(l.nativeName, l == language, { viewModel.setLanguage(l) }, Modifier.testTag("lang_${l.code}")) }
                }
                Spacer(Modifier.height(10.dp))
                TerbCard(onClick = viewModel::toggleTheme) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        BoldText(tr("dark_mode"), Modifier.weight(1f))
                        Switch(checked = dark, onCheckedChange = null)
                    }
                }
            }
            if (config.supportPhone.isNotBlank()) item { Entry(Icons.Default.Call, tr("support"), config.supportPhone, "profile_support") { context.dial(config.supportPhone) } }
            if (config.privacyUrl.startsWith("https://")) item { Entry(Icons.Default.PrivacyTip, tr("privacy"), config.privacyUrl, "profile_privacy") { context.openWeb(config.privacyUrl) } }
            if (user != null) {
                item { Entry(Icons.AutoMirrored.Filled.Logout, tr("sign_out"), user?.email.orEmpty(), "profile_sign_out", viewModel::signOut) }
                item { Entry(Icons.Default.DeleteForever, tr("delete_account"), tr("delete_account_text"), "profile_delete") { deleting = true } }
            }
            item { MutedText("Terb Delivery ${BuildConfig.VERSION_NAME}", Modifier.padding(top = 8.dp)) }
        }
    }
    if (deleting) {
        var password by remember { mutableStateOf("") }
        ConfirmDialog(
            tr("delete_account"), tr("delete_account_confirm"), tr("delete_account"),
            onConfirm = { deleting = false; viewModel.deleteAccount(password) }, onDismiss = { deleting = false }
        ) { TerbField(password, { password = it }, tr("password"), Modifier.padding(top = 12.dp), keyboard = KeyboardType.Password, password = true) }
    }
}

@Composable
private fun Entry(icon: ImageVector, title: String, text: String, tag: String, onClick: () -> Unit) {
    TerbCard(Modifier.testTag(tag), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column { BoldText(title); MutedText(text, maxLines = 2) }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.MutedText
import com.example.ui.components.ScreenHeader
import com.example.ui.components.TerbButton
import com.example.ui.components.TerbField
import com.example.ui.components.tr
import com.example.ui.viewmodel.TerbViewModel

@Composable
fun AuthScreen(viewModel: TerbViewModel) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    var signUp by rememberSaveable { mutableStateOf(true) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") } // never saved to disk
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(user, profile) { if (user != null && profile != null) viewModel.navigateBack() }
    // Signed in but the profile step was interrupted: ask only for what is missing.
    val finishProfile = user != null

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        ScreenHeader(tr(if (finishProfile) "finish_profile" else if (signUp) "sign_up" else "sign_in"), viewModel::navigateBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (viewModel.isDemo && !finishProfile) MutedText(tr("demo_login"))
            if (!finishProfile) {
                TerbField(email, { email = it }, tr("email"), Modifier.testTag("auth_email"), keyboard = KeyboardType.Email)
                TerbField(password, { password = it }, tr("password"), Modifier.testTag("auth_password"), keyboard = KeyboardType.Password, password = true)
            }
            if (signUp || finishProfile) {
                TerbField(name, { name = it }, tr("full_name"), Modifier.testTag("auth_name"))
                TerbField(phone, { phone = it }, tr("phone"), Modifier.testTag("auth_phone"), keyboard = KeyboardType.Phone, placeholder = "09…")
                MutedText(tr("phone_why"))
            }
            TerbButton(
                tr(if (finishProfile) "save" else if (signUp) "sign_up" else "sign_in"),
                { if (finishProfile) viewModel.saveProfile(name, phone) else if (signUp) viewModel.signUp(email, password, name, phone) else viewModel.signIn(email, password) },
                Modifier.fillMaxWidth().testTag("auth_submit"), enabled = !busy
            )
            if (!finishProfile) {
                TextButton(onClick = { signUp = !signUp }, modifier = Modifier.fillMaxWidth().testTag("auth_switch")) {
                    Text(tr(if (signUp) "have_account" else "need_account"), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
                if (!signUp) TextButton(onClick = { viewModel.resetPassword(email) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("forgot_password"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

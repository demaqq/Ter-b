package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.DeliveryVehicleType
import com.example.model.GeoCoordinate
import com.example.model.Language
import com.example.model.MapLandmark
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderLine
import com.example.model.Store
import com.example.model.TerbStrings
import com.example.ui.theme.TerbInk
import com.example.ui.theme.TerbRed
import com.example.ui.theme.TerbYellow

val LocalLanguage = compositionLocalOf { Language.AMHARIC }

/** Translated text. `{0}`, `{1}` are replaced by [args]. */
@Composable
fun tr(key: String, vararg args: Any): String = TerbStrings.get(key, LocalLanguage.current, *args)

@Composable
fun etb(amount: Int): String = "%,d %s".format(java.util.Locale.US, amount, tr("etb"))

private val Language.usesFidel get() = this == Language.AMHARIC || this == Language.TIGRINYA
fun Store.displayName(l: Language) = if (l.usesFidel && amharicName.isNotBlank()) amharicName else name
fun MenuItem.displayName(l: Language) = if (l.usesFidel && amharicName.isNotBlank()) amharicName else name
fun OrderLine.displayName(l: Language) = if (l.usesFidel && amharicName.isNotBlank()) amharicName else name
fun DeliveryVehicleType.displayName(l: Language) = if (l.usesFidel) labelAm else labelEn
fun MapLandmark.displayName(l: Language) = if (l.usesFidel) amharicName else name

@Composable
fun Order.title(): String = if (isParcel) tr("parcel_title", tr(parcelType?.key ?: "pkg_box")) else storeName

@Composable
fun Order.summary(): String {
    val l = LocalLanguage.current
    return if (isParcel) "$originAddress → $destinationAddress"
    else lines.joinToString(", ") { "${it.quantity}× ${it.displayName(l)}" }
}

@Composable
fun TerbCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    border: Color = MaterialTheme.colorScheme.outline,
    color: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(shape = shape, color = color, border = BorderStroke(1.dp, border), modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = (if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(14.dp),
            content = content
        )
    }
}

@Composable
fun TerbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    container: Color = TerbYellow,
    contentColor: Color = TerbInk
) {
    Button(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = contentColor),
        modifier = modifier.heightIn(min = 50.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun TerbField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    singleLine: Boolean = true,
    placeholder: String? = null
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = singleLine,
        placeholder = placeholder?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = TerbYellow, unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedLabelColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun TerbChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) TerbYellow else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) TerbYellow else MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
        ) {
            val fg = if (selected) TerbInk else MaterialTheme.colorScheme.onSurface
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) = Text(
    text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.onBackground, modifier = modifier.padding(top = 18.dp, bottom = 8.dp)
)

@Composable
fun MutedText(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) = Text(
    text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = modifier
)

@Composable
fun BoldText(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) = Text(
    text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.onSurface, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = modifier
)

@Composable
fun AmountRow(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label, fontSize = if (strong) 15.sp else 13.sp, fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal,
            color = if (strong) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, fontSize = if (strong) 17.sp else 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = if (onBack != null) 4.dp else 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("back"), tint = MaterialTheme.colorScheme.onSurface)
                }
            }
            Text(
                title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1,
                overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f)
            )
            actions()
        }
    }
}

/** Photo when the shop added one, otherwise its emoji. */
@Composable
fun ItemImage(emoji: String, imageUrl: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.defaultMinSize(size, size).height(size).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = (size.value * 0.46f).sp)
        if (imageUrl.startsWith("https://")) {
            AsyncImage(model = imageUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        }
    }
}

@Composable
fun QuantityStepper(quantity: Int, onChange: (Int) -> Unit, tag: String) {
    Row(
        Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { onChange(-1) }, modifier = Modifier.testTag("dec_$tag")) {
            Icon(
                if (quantity == 1) Icons.Default.Delete else Icons.Default.Remove,
                contentDescription = tr(if (quantity == 1) "remove" else "decrease"),
                tint = if (quantity == 1) TerbRed else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp)
            )
        }
        Text("$quantity", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        IconButton(onClick = { onChange(1) }, modifier = Modifier.testTag("inc_$tag")) {
            Icon(Icons.Default.Add, contentDescription = tr("increase"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun EmptyState(emoji: String, title: String, text: String, action: (@Composable () -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 48.sp)
        Spacer(Modifier.height(10.dp))
        BoldText(title)
        Spacer(Modifier.height(4.dp))
        Text(
            text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (action != null) { Spacer(Modifier.height(16.dp)); action() }
    }
}

@Composable
fun ConfirmDialog(
    title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit,
    confirmEnabled: Boolean = true, extra: @Composable () -> Unit = {}
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Column { Text(text); extra() } },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = confirmEnabled, modifier = Modifier.testTag("dialog_confirm")) {
                Text(confirm, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (confirmEnabled) 1f else 0.38f))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("back"), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

fun Context.dial(phone: String) = open(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
fun Context.openDirections(to: GeoCoordinate) =
    open(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${to.lat},${to.lng}")))
fun Context.openWeb(url: String) = open(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

/** Tablets may have no dialler or browser; do nothing instead of crashing. */
private fun Context.open(intent: Intent) { runCatching { startActivity(intent) } }

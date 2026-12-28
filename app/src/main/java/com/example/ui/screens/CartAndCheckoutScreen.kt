package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeliveryPaymentMethod
import com.example.model.Language
import com.example.model.TerbStrings
import com.example.ui.theme.CbePurple
import com.example.ui.theme.ChapaGreen
import com.example.ui.theme.TelebirrBlue
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbRed
import com.example.ui.theme.TerbYellow
import com.example.ui.theme.TerbYellowDark
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.TerbViewModel

@Composable
fun CartAndCheckoutScreen(
    viewModel: TerbViewModel
) {
    val language by viewModel.selectedLanguage.collectAsState()
    val cartItems by viewModel.cartItems.collectAsState()
    val tipEtb by viewModel.courierTipEtb.collectAsState()
    val selectedPayment by viewModel.selectedPaymentMethod.collectAsState()
    val currentAddress by viewModel.currentAddress.collectAsState()
    val walletBalance by viewModel.walletBalance.collectAsState()
    val customerVehicle by viewModel.customerVehicleType.collectAsState()

    val subtotal = cartItems.sumOf { it.menuItem.priceEtb * it.quantity }
    val deliveryFee = if (subtotal > 0) customerVehicle.baseFeeEtb else 0.0
    val totalAmount = subtotal + deliveryFee + if (subtotal > 0) tipEtb else 0.0
    val insufficientWallet = selectedPayment == DeliveryPaymentMethod.WALLET && walletBalance < totalAmount

    BackHandler {
        viewModel.navigateBack(AppScreen.HOME)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top App Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.navigateBack(AppScreen.HOME) },
                        modifier = Modifier.testTag("cart_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = TerbStrings.get("cart_title", language),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            }
        }

        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(text = "🛒", fontSize = 54.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (language == Language.AMHARIC) "የእርስዎ ቅርጫት ባዶ ነው" else "Your cart is empty",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (language == Language.AMHARIC) "ምግብ ወይም እቃ ከመደብሮች ይጨምሩ" else "Add meals or essentials from nearby Addis stores.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.navigateTo(AppScreen.HOME) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TerbYellow, contentColor = Color(0xFF0F172A)),
                        modifier = Modifier.testTag("cart_empty_order_button")
                    ) {
                        Text(text = TerbStrings.get("order_now", language), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Delivery Address & Vehicle Speed Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.navigateTo(AppScreen.PROFILE) }
                            .testTag("cart_address_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = "Delivery Address",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = TerbStrings.get("delivery_to", language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TerbEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = currentAddress,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${customerVehicle.emoji} ${if (language == Language.AMHARIC) customerVehicle.labelAm else customerVehicle.labelEn} • ${customerVehicle.baseFeeEtb.toInt()} ETB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 2. Cart Items
                items(cartItems, key = { it.menuItem.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cart_item_${item.menuItem.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = item.menuItem.imageEmoji, fontSize = 24.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val name = if (language == Language.AMHARIC || language == Language.TIGRINYA) {
                                    item.menuItem.amharicName
                                } else {
                                    item.menuItem.name
                                }
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(item.menuItem.priceEtb * item.quantity).toInt()} ${TerbStrings.get("etb", language)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                            ) {
                                IconButton(
                                    onClick = { viewModel.updateCartQuantity(item.menuItem.id, -1) },
                                    modifier = Modifier.testTag("cart_dec_${item.menuItem.id}")
                                ) {
                                    Icon(
                                        if (item.quantity == 1) Icons.Default.Delete else Icons.Default.Remove,
                                        contentDescription = if (item.quantity == 1) "Remove Item" else "Decrease Quantity",
                                        modifier = Modifier.size(18.dp),
                                        tint = if (item.quantity == 1) TerbRed else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "${item.quantity}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = { viewModel.updateCartQuantity(item.menuItem.id, 1) },
                                    modifier = Modifier.testTag("cart_inc_${item.menuItem.id}")
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = "Increase Quantity",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Courier Tip
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = TerbStrings.get("courier_tip", language),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.0, 20.0, 50.0, 100.0).forEach { tip ->
                            val isSelected = tipEtb == tip
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) TerbYellow else MaterialTheme.colorScheme.surface,
                                border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.setCourierTip(tip) }
                                    .testTag("cart_tip_${tip.toInt()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                ) {
                                    Text(
                                        text = if (tip == 0.0) "0" else "+${tip.toInt()}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color(0xFF0F172A) else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Payment Method Selector
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = TerbStrings.get("payment_method", language),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    DeliveryPaymentMethod.values().forEach { method ->
                        val isSelected = selectedPayment == method
                        val (brandName, brandColor, emoji) = when (method) {
                            DeliveryPaymentMethod.TELEBIRR -> Triple(TerbStrings.get("telebirr", language), TelebirrBlue, "📱")
                            DeliveryPaymentMethod.CBE_BIRR -> Triple(TerbStrings.get("cbe_birr", language), CbePurple, "🏦")
                            DeliveryPaymentMethod.CHAPA -> Triple(TerbStrings.get("chapa", language), ChapaGreen, "💳")
                            DeliveryPaymentMethod.WALLET -> Triple("${TerbStrings.get("wallet_pay", language)} (${walletBalance.toInt()} ETB)", TerbYellowDark, "⚡")
                            DeliveryPaymentMethod.CASH -> Triple(TerbStrings.get("cash_on_delivery", language), TerbEmerald, "💵")
                        }

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) brandColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) brandColor else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { viewModel.setPaymentMethod(method) }
                                .testTag("cart_payment_${method.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = emoji, fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = brandName,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = brandColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (insufficientWallet) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TerbRed.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, TerbRed.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = TerbRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (language == Language.AMHARIC) "በቂ የዋሌት ቀሪ ሂሳብ የለም" else "Insufficient wallet balance for this order.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TerbRed,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { viewModel.navigateTo(AppScreen.WALLET) },
                                    modifier = Modifier.testTag("cart_topup_shortcut")
                                ) {
                                    Text(
                                        text = if (language == Language.AMHARIC) "ብር ሙላ" else "Top Up",
                                        fontWeight = FontWeight.Bold,
                                        color = TerbRed
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Bill Summary Breakdown
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = TerbStrings.get("order_summary", language),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            SummaryRow(
                                label = TerbStrings.get("subtotal", language),
                                value = "${subtotal.toInt()} ${TerbStrings.get("etb", language)}"
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            SummaryRow(
                                label = "${TerbStrings.get("delivery_fee", language)} (${customerVehicle.emoji})",
                                value = "${deliveryFee.toInt()} ${TerbStrings.get("etb", language)}"
                            )
                            if (tipEtb > 0) {
                                Spacer(modifier = Modifier.height(6.dp))
                                SummaryRow(
                                    label = TerbStrings.get("courier_tip", language),
                                    value = "+${tipEtb.toInt()} ${TerbStrings.get("etb", language)}"
                                )
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outline
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = TerbStrings.get("total", language),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${totalAmount.toInt()} ${TerbStrings.get("etb", language)}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Bottom Place Order Action Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = TerbStrings.get("total", language),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${totalAmount.toInt()} ${TerbStrings.get("etb", language)}",
                            fontWeight = FontWeight.Black,
                            fontSize = 19.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Button(
                        onClick = { viewModel.placeOrder() },
                        enabled = !insufficientWallet,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TerbYellow,
                            contentColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("cart_checkout_button")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = TerbStrings.get("checkout", language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        Text(text = value, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

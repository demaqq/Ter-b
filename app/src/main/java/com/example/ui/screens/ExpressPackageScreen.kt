package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CatalogRepository
import com.example.model.DeliveryPaymentMethod
import com.example.model.DeliveryVehicleType
import com.example.model.GeoCoordinate
import com.example.model.Language
import com.example.model.PackageType
import com.example.model.TerbStrings
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbRed
import com.example.ui.theme.TerbYellow
import com.example.ui.theme.TerbYellowDark
import com.example.ui.viewmodel.TerbViewModel

@Composable
fun ExpressPackageScreen(
    viewModel: TerbViewModel
) {
    val language by viewModel.selectedLanguage.collectAsState()
    val walletBalance by viewModel.walletBalance.collectAsState()
    val defaultPayment by viewModel.selectedPaymentMethod.collectAsState()

    var pickupAddress by remember { mutableStateOf("Megenagna Hub, Addis Ababa") }
    var pickupCoord by remember { mutableStateOf<GeoCoordinate?>(GeoCoordinate(9.0220, 38.8020)) }
    var dropoffAddress by remember { mutableStateOf("Bole Medhanialem, Addis Ababa") }
    var dropoffCoord by remember { mutableStateOf<GeoCoordinate?>(GeoCoordinate(8.9952, 38.7884)) }
    var senderPhone by remember { mutableStateOf("+251 91 123 4567") }
    var receiverPhone by remember { mutableStateOf("+251 92 987 6543") }
    var selectedPkgType by remember { mutableStateOf(PackageType.DOCUMENT) }
    var selectedVehicle by remember { mutableStateOf(DeliveryVehicleType.MOTORBIKE) }
    var selectedPayment by remember { mutableStateOf(defaultPayment) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val basePrice = selectedPkgType.basePrice
    val vehicleFee = selectedVehicle.baseFeeEtb
    val totalPackageCost = basePrice + vehicleFee
    val insufficientWallet = selectedPayment == DeliveryPaymentMethod.WALLET && walletBalance < totalPackageCost

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp)
    ) {
        // Title Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = TerbYellow,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.ElectricBolt, contentDescription = null, tint = Color(0xFF0F172A), modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = TerbStrings.get("express_pkg", language),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (language == Language.AMHARIC) "በብስክሌት፣ በስኩተር፣ በሞተር ወይም በመኪና በፍጥነት መላኪያ" else "Send documents & parcels across Addis Ababa",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // 1. Pickup & Dropoff Card with Addis Landmark Quick-Chips
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = TerbStrings.get("pkg_pickup", language),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CatalogRepository.addisLandmarks.take(6)) { landmark ->
                            val selected = pickupAddress.contains(landmark.name, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (selected) BorderStroke(1.dp, TerbYellow) else null,
                                modifier = Modifier
                                    .clickable {
                                        pickupAddress = "${landmark.name}, Addis Ababa"
                                        pickupCoord = landmark.coordinate
                                        validationError = null
                                    }
                                    .testTag("express_pickup_${landmark.id}")
                            ) {
                                Text(
                                    text = "${landmark.iconEmoji} ${landmark.name}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pickupAddress,
                        onValueChange = {
                            pickupAddress = it
                            pickupCoord = null
                            validationError = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = TerbYellowDark) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TerbYellow,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("express_pickup_input"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = senderPhone,
                        onValueChange = {
                            senderPhone = it
                            validationError = null
                        },
                        label = { Text(TerbStrings.get("sender_phone", language)) },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("express_sender_phone"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = TerbStrings.get("pkg_dropoff", language),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = TerbEmerald
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CatalogRepository.addisLandmarks.take(6)) { landmark ->
                            val selected = dropoffAddress.contains(landmark.name, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (selected) BorderStroke(1.dp, TerbEmerald) else null,
                                modifier = Modifier
                                    .clickable {
                                        dropoffAddress = "${landmark.name}, Addis Ababa"
                                        dropoffCoord = landmark.coordinate
                                        validationError = null
                                    }
                                    .testTag("express_dropoff_${landmark.id}")
                            ) {
                                Text(
                                    text = "${landmark.iconEmoji} ${landmark.name}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = dropoffAddress,
                        onValueChange = {
                            dropoffAddress = it
                            dropoffCoord = null
                            validationError = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = TerbEmerald) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TerbEmerald,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("express_dropoff_input"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = receiverPhone,
                        onValueChange = {
                            receiverPhone = it
                            validationError = null
                        },
                        label = { Text(TerbStrings.get("receiver_phone", language)) },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("express_receiver_phone"),
                        singleLine = true
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // 2. Deliverer Vehicle Options
        item {
            Text(
                text = TerbStrings.get("select_vehicle", language),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    DeliveryVehicleType.values().forEach { vType ->
                        val isSelected = selectedVehicle == vType
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedVehicle = vType }
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                                .testTag("express_vehicle_${vType.key}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedVehicle = vType },
                                colors = RadioButtonDefaults.colors(selectedColor = TerbYellowDark)
                            )
                            Text(text = vType.emoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val vName = if (language == Language.AMHARIC || language == Language.TIGRINYA) vType.labelAm else vType.labelEn
                                Text(
                                    text = vName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${vType.description} • ${vType.capacityKg}kg",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "+${vType.baseFeeEtb.toInt()} ETB",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // 3. Package Category Selector
        item {
            Text(
                text = TerbStrings.get("pkg_type", language),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PackageType.values().forEach { type ->
                    val isSelected = type == selectedPkgType
                    val emoji = when (type) {
                        PackageType.DOCUMENT -> "📄"
                        PackageType.BOX -> "📦"
                        PackageType.FOOD -> "🍱"
                        PackageType.FRAGILE -> "💎"
                    }
                    val label = TerbStrings.get(type.key, language)

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) TerbYellow else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedPkgType = type }
                            .testTag("express_pkg_${type.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = emoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${type.basePrice.toInt()} ${TerbStrings.get("etb", language)}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // 4. Payment Method Selector
        item {
            Text(
                text = TerbStrings.get("payment_method", language),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DeliveryPaymentMethod.values()) { method ->
                    val isSelected = selectedPayment == method
                    val label = when (method) {
                        DeliveryPaymentMethod.TELEBIRR -> "Telebirr"
                        DeliveryPaymentMethod.CBE_BIRR -> "CBE Birr"
                        DeliveryPaymentMethod.CHAPA -> "Chapa"
                        DeliveryPaymentMethod.WALLET -> "Wallet (${walletBalance.toInt()})"
                        DeliveryPaymentMethod.CASH -> "Cash"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) TerbYellow else MaterialTheme.colorScheme.surface,
                        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clickable {
                                selectedPayment = method
                                validationError = null
                            }
                            .testTag("express_pay_${method.name.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) Color(0xFF0F172A) else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // 5. Validation Error & Dispatch Action Card
        item {
            validationError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TerbRed.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, TerbRed.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = TerbRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = err, style = MaterialTheme.typography.bodySmall, color = TerbRed)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = TerbStrings.get("total", language),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${totalPackageCost.toInt()} ${TerbStrings.get("etb", language)}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            when {
                                pickupAddress.isBlank() || dropoffAddress.isBlank() -> {
                                    validationError = if (language == Language.AMHARIC) "እባክዎ መነሻ እና መድረሻ አድራሻ ያስገቡ" else "Please enter both pickup and dropoff addresses."
                                }
                                senderPhone.isBlank() || receiverPhone.isBlank() -> {
                                    validationError = if (language == Language.AMHARIC) "እባክዎ የላኪ እና የተቀባይ ስልክ ቁጥር ያስገቡ" else "Please enter sender and receiver phone numbers."
                                }
                                insufficientWallet -> {
                                    validationError = if (language == Language.AMHARIC) "በቂ የዋሌት ቀሪ ሂሳብ የለም" else "Insufficient wallet balance. Choose another method or top up."
                                }
                                else -> {
                                    val booked = viewModel.bookExpressPackage(
                                        pickupAddr = pickupAddress,
                                        dropoffAddr = dropoffAddress,
                                        senderPhone = senderPhone,
                                        receiverPhone = receiverPhone,
                                        pkgType = selectedPkgType,
                                        vehicleType = selectedVehicle,
                                        totalPrice = totalPackageCost,
                                        originCoord = pickupCoord,
                                        destCoord = dropoffCoord,
                                        paymentMethod = selectedPayment
                                    )
                                    if (!booked) {
                                        validationError = "Could not place booking. Please check balance and addresses."
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TerbYellow, contentColor = Color(0xFF0F172A)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("express_book_button")
                    ) {
                        Text(text = selectedVehicle.emoji, fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = TerbStrings.get("book_courier", language),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

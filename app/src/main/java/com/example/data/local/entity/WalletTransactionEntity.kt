package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey
    val transactionId: String,
    val title: String,
    val amountEtb: Double,
    val isCredit: Boolean, // true for topup/refund, false for payment
    val method: String,
    val timestamp: Long,
    val referenceCode: String
)

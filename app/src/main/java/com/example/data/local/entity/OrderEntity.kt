package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey
    val orderId: String,
    val storeOrSenderName: String,
    val itemsSummary: String,
    val totalAmountEtb: Double,
    val deliveryFeeEtb: Double,
    val paymentMethod: String,
    val orderStatus: String,
    val originLat: Double,
    val originLng: Double,
    val destinationLat: Double,
    val destinationLng: Double,
    val originAddress: String,
    val destinationAddress: String,
    val courierName: String,
    val courierPhone: String,
    val courierPlate: String,
    val createdAtTimestamp: Long,
    val isExpressPackage: Boolean = false,
    val currentProgress: Float = 0.0f
)

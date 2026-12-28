package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_addresses")
data class SavedAddressEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val fullAddress: String,
    val latitude: Double,
    val longitude: Double,
    val iconType: String = "home", // home, work, star
    val isDefault: Boolean = false
)

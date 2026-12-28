package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.AddressDao
import com.example.data.local.dao.OrderDao
import com.example.data.local.dao.WalletDao
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.SavedAddressEntity
import com.example.data.local.entity.WalletTransactionEntity

@Database(
    entities = [
        OrderEntity::class,
        SavedAddressEntity::class,
        WalletTransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TerbDatabase : RoomDatabase() {
    abstract fun orderDao(): OrderDao
    abstract fun addressDao(): AddressDao
    abstract fun walletDao(): WalletDao

    companion object {
        @Volatile
        private var INSTANCE: TerbDatabase? = null

        fun getDatabase(context: Context): TerbDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TerbDatabase::class.java,
                    "terb_delivery_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

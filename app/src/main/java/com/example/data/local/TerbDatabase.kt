package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AddressDao
import com.example.data.local.entity.SavedAddressEntity

/** Only saved addresses live on the phone. Orders come from the backend. */
@Database(entities = [SavedAddressEntity::class], version = 2, exportSchema = true)
abstract class TerbDatabase : RoomDatabase() {
    abstract fun addressDao(): AddressDao

    companion object {
        @Volatile private var instance: TerbDatabase? = null

        /** Version 1 filled the phone with example orders, wallet entries and addresses. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS orders")
                db.execSQL("DROP TABLE IF EXISTS wallet_transactions")
                db.execSQL("DELETE FROM saved_addresses WHERE id IN ('addr_home', 'addr_work', 'addr_family')")
            }
        }

        fun getDatabase(context: Context): TerbDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, TerbDatabase::class.java, "terb_delivery_database")
                .addMigrations(MIGRATION_1_2)
                .build()
                .also { instance = it }
        }
    }
}

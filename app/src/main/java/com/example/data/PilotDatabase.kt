package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BusinessProfile::class,
        ProductEntity::class,
        CustomerEntity::class,
        SupplierEntity::class,
        SupplierPriceEntity::class,
        SaleInvoiceEntity::class,
        SaleItemEntity::class,
        TransactionEntity::class,
        ChatMessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PilotDatabase : RoomDatabase() {
    abstract fun pilotDao(): PilotDao

    companion object {
        @Volatile
        private var INSTANCE: PilotDatabase? = null

        fun getInstance(context: Context): PilotDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PilotDatabase::class.java,
                    "pilotlight_business.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}

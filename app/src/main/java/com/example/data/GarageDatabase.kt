package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.security.MessageDigest

@Database(
    entities = [
        BikeJobEntity::class,
        WorkerEntity::class,
        FamilyMemberEntity::class,
        ExpenseEntity::class,
        ServiceCatalogEntity::class,
        GarageSettingsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class GarageDatabase : RoomDatabase() {
    abstract fun garageDao(): GarageDao

    companion object {
        @Volatile
        private var INSTANCE: GarageDatabase? = null

        fun getInstance(context: Context): GarageDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GarageDatabase::class.java,
                    "durga_bike_garage.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object CredentialHasher {
    fun sha256(value: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$value".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

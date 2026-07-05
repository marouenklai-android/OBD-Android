package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [DiagnosticLog::class, FaultCode::class], version = 1, exportSchema = false)
abstract class OBDDatabase : RoomDatabase() {
    abstract fun obdDao(): OBDDao

    companion object {
        @Volatile
        private var INSTANCE: OBDDatabase? = null

        fun getDatabase(context: Context): OBDDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    OBDDatabase::class.java,
                    "obd_database"
                )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

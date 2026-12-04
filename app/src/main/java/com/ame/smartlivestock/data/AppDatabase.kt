package com.ame.smartlivestock.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Animal::class, Breed::class, MatingRecord::class, HealthObservation::class,
        Alert::class, AlertLog::class, FinanceTx::class, SpeciesConfig::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun animalDao(): AnimalDao
    abstract fun breedDao(): BreedDao
    abstract fun matingDao(): MatingDao
    abstract fun observationDao(): ObservationDao
    abstract fun alertDao(): AlertDao
    abstract fun financeDao(): FinanceDao
    abstract fun configDao(): ConfigDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "ame_livestock.db")
                .build().also { instance = it }
        }
    }
}

package com.ame.smartlivestock.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AnimalDao {
    @Query("SELECT * FROM animals WHERE species = :s ORDER BY tagNumber")
    fun observeBySpecies(s: Species): Flow<List<Animal>>

    @Query("SELECT * FROM animals WHERE species = :s")
    suspend fun getBySpecies(s: Species): List<Animal>

    @Query("SELECT * FROM animals WHERE id = :id")
    fun observe(id: Long): Flow<Animal?>

    @Query("SELECT * FROM animals WHERE id = :id")
    suspend fun get(id: Long): Animal?

    @Query("SELECT COUNT(*) FROM animals WHERE species = :s AND tagNumber = :tag AND id != :exceptId")
    suspend fun countTag(s: Species, tag: String, exceptId: Long): Int

    @Insert suspend fun insert(a: Animal): Long
    @Update suspend fun update(a: Animal)
    @Delete suspend fun delete(a: Animal)
}

@Dao
interface BreedDao {
    @Query("SELECT * FROM breeds WHERE species = :s ORDER BY custom, nameAr")
    fun observeBySpecies(s: Species): Flow<List<Breed>>

    @Query("SELECT COUNT(*) FROM breeds")
    suspend fun count(): Int

    @Insert suspend fun insertAll(list: List<Breed>)
    @Insert suspend fun insert(b: Breed): Long
    @Update suspend fun update(b: Breed)
    @Delete suspend fun delete(b: Breed)
}

@Dao
interface MatingDao {
    @Query("SELECT * FROM matings WHERE femaleId = :id ORDER BY date DESC")
    fun observeForFemale(id: Long): Flow<List<MatingRecord>>

    @Query("SELECT m.* FROM matings m INNER JOIN animals a ON a.id = m.femaleId WHERE a.species = :s ORDER BY m.date DESC")
    fun observeBySpecies(s: Species): Flow<List<MatingRecord>>

    @Query("SELECT COUNT(*) FROM matings WHERE femaleId = :id AND pregnancyResult = 'NEGATIVE' AND date > :sinceEpochDay")
    suspend fun failedSince(id: Long, sinceEpochDay: Long): Int

    @Query("DELETE FROM matings WHERE femaleId = :id")
    suspend fun deleteForFemale(id: Long)

    @Insert suspend fun insert(m: MatingRecord): Long
    @Update suspend fun update(m: MatingRecord)
    @Delete suspend fun delete(m: MatingRecord)
}

@Dao
interface ObservationDao {
    @Query("SELECT * FROM observations WHERE animalId = :id ORDER BY time DESC")
    fun observeForAnimal(id: Long): Flow<List<HealthObservation>>

    @Query("DELETE FROM observations WHERE animalId = :id")
    suspend fun deleteForAnimal(id: Long)

    @Insert suspend fun insert(o: HealthObservation): Long
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM alerts WHERE species = :s ORDER BY updatedAt DESC") // severity ordering done in Kotlin (enum ordinal)
    fun observeBySpecies(s: Species): Flow<List<Alert>>

    @Query("SELECT * FROM alerts WHERE animalId = :animalId AND state != 'RESOLVED'")
    suspend fun unresolvedForAnimal(animalId: Long): List<Alert>

    @Query("SELECT * FROM alert_logs WHERE alertId = :alertId ORDER BY time")
    fun observeLogs(alertId: Long): Flow<List<AlertLog>>

    @Query("DELETE FROM alerts WHERE animalId = :id")
    suspend fun deleteForAnimal(id: Long)

    @Insert suspend fun insert(a: Alert): Long
    @Update suspend fun update(a: Alert)
    @Insert suspend fun insertLog(l: AlertLog)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM transactions WHERE species = :s ORDER BY date DESC, id DESC")
    fun observeBySpecies(s: Species): Flow<List<FinanceTx>>

    @Insert suspend fun insert(t: FinanceTx)
    @Delete suspend fun delete(t: FinanceTx)
}

@Dao
interface ConfigDao {
    @Query("SELECT * FROM species_config")
    fun observeAll(): Flow<List<SpeciesConfig>>

    @Query("SELECT * FROM species_config WHERE species = :s")
    suspend fun get(s: Species): SpeciesConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(c: SpeciesConfig)
}

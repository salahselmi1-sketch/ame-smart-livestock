package com.ame.smartlivestock.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Species { SHEEP, GOAT, CATTLE, CAMEL }
enum class Sex { MALE, FEMALE }
enum class AnimalStatus { PRESENT, ISOLATED, SICK, SOLD, DEAD }
enum class ReproStatus { NONE, OPEN, MATED, PREGNANT, LACTATING, DRY }
enum class Purpose { GENERAL, BREEDING, DAIRY, FATTENING }
enum class MatingType { NATURAL, AI }
enum class PregnancyResult { PENDING, POSITIVE, NEGATIVE }
enum class Severity { LOW, MEDIUM, HIGH, CRITICAL }
enum class AlertState { OPEN, CORRECTED_PENDING_RECHECK, RESOLVED }
enum class TxType { INCOME, EXPENSE }

/** Dates stored as epochDay (LocalDate.toEpochDay); timestamps as epoch millis. */
@Entity(tableName = "animals", indices = [Index("species"), Index("tagNumber")])
data class Animal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val species: Species,
    val tagNumber: String,
    val name: String = "",
    val breedId: Long? = null,
    val sex: Sex,
    val birthDate: Long? = null,
    val sireId: Long? = null,
    val damId: Long? = null,
    val weightKg: Double? = null,
    val previousWeightKg: Double? = null,
    val bcs: Double? = null,
    val heightCm: Double? = null,
    val lengthCm: Double? = null,
    val chestGirthCm: Double? = null,
    val status: AnimalStatus = AnimalStatus.PRESENT,
    val reproStatus: ReproStatus = ReproStatus.NONE,
    val purpose: Purpose = Purpose.GENERAL,
    val pen: String = "",
    val rfid: String = "",
    val purchasePrice: Double? = null,
    val estimatedValue: Double? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * A breed or a local type. [isLocalType] marks local names that are not documented
 * as genetically distinct breeds (spec §3: don't treat every local name as a breed).
 * Production figures are intentionally left empty until filled from references.
 */
@Entity(tableName = "breeds", indices = [Index("species")])
data class Breed(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val species: Species,
    val nameAr: String,
    val nameEn: String,
    val originAr: String = "",
    val originEn: String = "",
    val isLocalType: Boolean = false,
    val notes: String = "",
    val references: String = "",
    val custom: Boolean = false,
)

@Entity(tableName = "matings", indices = [Index("femaleId")])
data class MatingRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val femaleId: Long,
    val maleId: Long? = null,
    val type: MatingType = MatingType.NATURAL,
    val date: Long,
    val semenCode: String = "",
    val technician: String = "",
    val kinship: Double? = null,
    val expectedBirth: Long,
    val pregnancyResult: PregnancyResult = PregnancyResult.PENDING,
    val checkDate: Long? = null,
    val checkMethod: String = "",
    val fetusCount: Int? = null,
    val birthDate: Long? = null,
    val liveBorn: Int? = null,
    val stillBorn: Int? = null,
    val dystocia: Boolean = false,
    val notes: String = "",
)

@Entity(tableName = "observations", indices = [Index("animalId")])
data class HealthObservation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val animalId: Long,
    val time: Long = System.currentTimeMillis(),
    val temperatureC: Double? = null,
    val respirationRate: Int? = null,
    val feedIntakeChangePct: Double? = null,
    val milkChangePct: Double? = null,
    val ruminationChangePct: Double? = null,
    val ambientTempC: Double? = null,
    val humidityPct: Double? = null,
    val appetiteLoss: Boolean = false,
    val abnormalStool: Boolean = false,
    val udderSwelling: Boolean = false,
    val lameness: Boolean = false,
    val bloating: Boolean = false,
    val notes: String = "",
)

@Entity(tableName = "alerts", indices = [Index("species"), Index("animalId")])
data class Alert(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val species: Species,
    val animalId: Long?,
    val code: String,
    val severity: Severity,
    val titleAr: String,
    val titleEn: String,
    val detailAr: String,
    val detailEn: String,
    val actionAr: String,
    val actionEn: String,
    val state: AlertState = AlertState.OPEN,
    val continuedCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "alert_logs", indices = [Index("alertId")])
data class AlertLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alertId: Long,
    val time: Long = System.currentTimeMillis(),
    val action: String, // CREATED, REPEATED, CORRECTED, RECHECK_RESOLVED, RECHECK_PERSISTS, CONTINUED
)

@Entity(tableName = "transactions", indices = [Index("species")])
data class FinanceTx(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val species: Species,
    val type: TxType,
    val category: String,
    val amount: Double,
    val currency: String,
    val date: Long,
    val note: String = "",
)

/** Owner-editable initial values per species (spec §5, §34). */
@Entity(tableName = "species_config")
data class SpeciesConfig(
    @PrimaryKey val species: Species,
    val gestationDays: Int,
    val tempUpperC: Double,
    val tempLowerC: Double,
    val respUpper: Int,
)

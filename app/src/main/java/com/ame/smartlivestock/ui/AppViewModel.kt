package com.ame.smartlivestock.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ame.smartlivestock.data.*
import com.ame.smartlivestock.domain.Finding
import com.ame.smartlivestock.domain.Gestation
import com.ame.smartlivestock.domain.InferenceEngine
import com.ame.smartlivestock.domain.PedigreeEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val db = AppDatabase.get(app)
    val prefs = Prefs(app)

    init {
        viewModelScope.launch { Seed.ensure(db) }
    }

    // ---- Observables (cached so Compose keeps the same Flow instance across recompositions)
    private val flowCache = HashMap<String, Flow<*>>()

    @Suppress("UNCHECKED_CAST")
    private fun <T> cached(key: String, make: () -> Flow<T>): Flow<T> = flowCache.getOrPut(key, make) as Flow<T>

    fun animals(s: Species): Flow<List<Animal>> = cached("animals$s") { db.animalDao().observeBySpecies(s) }
    fun animal(id: Long): Flow<Animal?> = cached("animal$id") { db.animalDao().observe(id) }
    fun breeds(s: Species): Flow<List<Breed>> = cached("breeds$s") { db.breedDao().observeBySpecies(s) }
    fun matingsForFemale(id: Long): Flow<List<MatingRecord>> = cached("matF$id") { db.matingDao().observeForFemale(id) }
    fun matings(s: Species): Flow<List<MatingRecord>> = cached("mat$s") { db.matingDao().observeBySpecies(s) }
    fun observations(id: Long): Flow<List<HealthObservation>> = cached("obs$id") { db.observationDao().observeForAnimal(id) }
    fun alerts(s: Species): Flow<List<Alert>> = cached("alerts$s") { db.alertDao().observeBySpecies(s) }
    fun alertLogs(id: Long): Flow<List<AlertLog>> = cached("logs$id") { db.alertDao().observeLogs(id) }
    fun transactions(s: Species): Flow<List<FinanceTx>> = cached("tx$s") { db.financeDao().observeBySpecies(s) }
    val configs: Flow<List<SpeciesConfig>> = db.configDao().observeAll()
    private val noAnimal: Flow<Animal?> = kotlinx.coroutines.flow.flowOf(null)
    fun animalOrNone(id: Long): Flow<Animal?> = if (id > 0) animal(id) else noAnimal

    // ---- Animals
    /** Returns false via [onResult] if the ear tag is already used in this species. */
    fun saveAnimal(a: Animal, onResult: (Long?) -> Unit) = viewModelScope.launch {
        if (db.animalDao().countTag(a.species, a.tagNumber.trim(), a.id) > 0) { onResult(null); return@launch }
        val clean = a.copy(tagNumber = a.tagNumber.trim())
        val id = if (a.id == 0L) db.animalDao().insert(clean) else { db.animalDao().update(clean); a.id }
        onResult(id)
    }

    fun updateAnimal(a: Animal) = viewModelScope.launch { db.animalDao().update(a) }

    fun deleteAnimal(a: Animal, onDone: () -> Unit) = viewModelScope.launch {
        db.matingDao().deleteForFemale(a.id)
        db.observationDao().deleteForAnimal(a.id)
        db.alertDao().deleteForAnimal(a.id)
        db.animalDao().delete(a)
        onDone()
    }

    suspend fun pedigree(s: Species): PedigreeEngine =
        PedigreeEngine(db.animalDao().getBySpecies(s).associateBy { it.id })

    // ---- Breeds
    fun addBreed(b: Breed) = viewModelScope.launch { db.breedDao().insert(b) }
    fun deleteBreed(b: Breed) = viewModelScope.launch { db.breedDao().delete(b) }

    // ---- Reproduction
    fun saveMating(female: Animal, m: MatingRecord, onDone: () -> Unit) = viewModelScope.launch {
        val cfg = db.configDao().get(female.species) ?: Seed.defaultConfigs.first { it.species == female.species }
        val kin = m.maleId?.let { pedigree(female.species).kinship(it, female.id) }
        db.matingDao().insert(m.copy(expectedBirth = Gestation.expectedBirth(m.date, cfg.gestationDays), kinship = kin))
        db.animalDao().update(female.copy(reproStatus = ReproStatus.MATED))
        onDone()
    }

    fun recordPregnancyCheck(female: Animal, m: MatingRecord, result: PregnancyResult, method: String, fetuses: Int?) =
        viewModelScope.launch {
            db.matingDao().update(
                m.copy(pregnancyResult = result, checkDate = LocalDate.now().toEpochDay(), checkMethod = method, fetusCount = fetuses),
            )
            val rs = when (result) {
                PregnancyResult.POSITIVE -> ReproStatus.PREGNANT
                PregnancyResult.NEGATIVE -> ReproStatus.OPEN
                PregnancyResult.PENDING -> female.reproStatus
            }
            db.animalDao().update(female.copy(reproStatus = rs))
        }

    fun recordBirth(female: Animal, m: MatingRecord, date: Long, live: Int, still: Int, dystocia: Boolean) =
        viewModelScope.launch {
            db.matingDao().update(
                m.copy(
                    birthDate = date, liveBorn = live, stillBorn = still, dystocia = dystocia,
                    pregnancyResult = PregnancyResult.POSITIVE,
                ),
            )
            db.animalDao().update(female.copy(reproStatus = ReproStatus.LACTATING))
        }

    fun deleteMating(m: MatingRecord) = viewModelScope.launch { db.matingDao().delete(m) }

    // ---- Observations → inference → alerts (spec §23)
    fun saveObservation(animal: Animal, o: HealthObservation, onDone: (List<Finding>) -> Unit) = viewModelScope.launch {
        db.observationDao().insert(o)
        val cfg = db.configDao().get(animal.species) ?: Seed.defaultConfigs.first { it.species == animal.species }
        val failed = db.matingDao().failedSince(animal.id, LocalDate.now().minusYears(1).toEpochDay())
        val findings = InferenceEngine.evaluate(animal.species, animal.sex, cfg, o, failed)
        val codes = findings.map { it.code }.toSet()
        val existing = db.alertDao().unresolvedForAnimal(animal.id)
        val now = System.currentTimeMillis()

        // Alerts awaiting recheck are verified by this new observation.
        existing.filter { it.state == AlertState.CORRECTED_PENDING_RECHECK }.forEach { a ->
            if (a.code in codes) {
                db.alertDao().update(a.copy(state = AlertState.OPEN, updatedAt = now))
                db.alertDao().insertLog(AlertLog(alertId = a.id, action = "RECHECK_PERSISTS"))
            } else {
                db.alertDao().update(a.copy(state = AlertState.RESOLVED, updatedAt = now))
                db.alertDao().insertLog(AlertLog(alertId = a.id, action = "RECHECK_RESOLVED"))
            }
        }
        findings.forEach { f ->
            val prev = existing.firstOrNull { it.code == f.code }
            val d = f.detail()
            if (prev == null) {
                val id = db.alertDao().insert(
                    Alert(
                        species = animal.species, animalId = animal.id, code = f.code, severity = f.severity,
                        titleAr = f.title.ar, titleEn = f.title.en, detailAr = d.ar, detailEn = d.en,
                        actionAr = f.action.ar, actionEn = f.action.en,
                    ),
                )
                db.alertDao().insertLog(AlertLog(alertId = id, action = "CREATED"))
            } else if (prev.state == AlertState.OPEN) {
                db.alertDao().update(
                    prev.copy(severity = maxOf(prev.severity, f.severity), detailAr = d.ar, detailEn = d.en, updatedAt = now),
                )
                db.alertDao().insertLog(AlertLog(alertId = prev.id, action = "REPEATED"))
            }
        }
        if (findings.any { it.severity >= Severity.HIGH } && animal.status == AnimalStatus.PRESENT) {
            // Flag only; the user decides on isolation.
            db.animalDao().update(animal.copy(status = AnimalStatus.SICK))
        }
        onDone(findings)
    }

    fun markCorrected(a: Alert) = viewModelScope.launch {
        db.alertDao().update(a.copy(state = AlertState.CORRECTED_PENDING_RECHECK, updatedAt = System.currentTimeMillis()))
        db.alertDao().insertLog(AlertLog(alertId = a.id, action = "CORRECTED"))
    }

    /** "Continue": work goes on, the problem stays open and visible (spec §23). */
    fun markContinued(a: Alert) = viewModelScope.launch {
        db.alertDao().update(a.copy(continuedCount = a.continuedCount + 1, updatedAt = System.currentTimeMillis()))
        db.alertDao().insertLog(AlertLog(alertId = a.id, action = "CONTINUED"))
    }

    // ---- Finance
    fun addTx(t: FinanceTx) = viewModelScope.launch { db.financeDao().insert(t) }
    fun deleteTx(t: FinanceTx) = viewModelScope.launch { db.financeDao().delete(t) }

    // ---- Settings
    fun saveConfig(c: SpeciesConfig) = viewModelScope.launch { db.configDao().upsert(c) }
}

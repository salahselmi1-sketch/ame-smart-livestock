package com.ame.smartlivestock.domain

import com.ame.smartlivestock.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnginesTest {
    private fun a(id: Long, sex: Sex, sire: Long? = null, dam: Long? = null) =
        Animal(id = id, species = Species.SHEEP, tagNumber = "$id", sex = sex, sireId = sire, damId = dam)

    @Test fun fullSiblingMatingGives25Percent() {
        val m = listOf(
            a(1, Sex.MALE), a(2, Sex.FEMALE),
            a(3, Sex.MALE, 1, 2), a(4, Sex.FEMALE, 1, 2),
        ).associateBy { it.id }
        assertEquals(0.25, PedigreeEngine(m).kinship(3, 4), 1e-9)
    }

    @Test fun halfSiblingMatingGives12_5Percent() {
        val m = listOf(
            a(1, Sex.MALE), a(2, Sex.FEMALE), a(5, Sex.FEMALE),
            a(3, Sex.MALE, 1, 2), a(4, Sex.FEMALE, 1, 5),
        ).associateBy { it.id }
        assertEquals(0.125, PedigreeEngine(m).kinship(3, 4), 1e-9)
    }

    @Test fun parentOffspringGives25Percent() {
        val m = listOf(a(1, Sex.MALE), a(2, Sex.FEMALE), a(4, Sex.FEMALE, 1, 2)).associateBy { it.id }
        assertEquals(0.25, PedigreeEngine(m).kinship(1, 4), 1e-9)
    }

    @Test fun unrelatedIsZero() {
        val m = listOf(a(1, Sex.MALE), a(2, Sex.FEMALE)).associateBy { it.id }
        assertEquals(0.0, PedigreeEngine(m).kinship(1, 2), 1e-9)
    }

    @Test fun gestationSheep() {
        assertEquals(147L, Gestation.expectedBirth(0, 147))
    }

    @Test fun heatStressRule() {
        val cfg = Seed.defaultConfigs.first { it.species == Species.CATTLE }
        val o = HealthObservation(animalId = 1, temperatureC = 40.0, respirationRate = 80, milkChangePct = -20.0)
        val f = InferenceEngine.evaluate(Species.CATTLE, Sex.FEMALE, cfg, o, 0)
        assertTrue(f.any { it.code == "HEAT_STRESS" })
    }

    @Test fun mastitisRule() {
        val cfg = Seed.defaultConfigs.first { it.species == Species.GOAT }
        val o = HealthObservation(animalId = 1, udderSwelling = true, milkChangePct = -30.0)
        val f = InferenceEngine.evaluate(Species.GOAT, Sex.FEMALE, cfg, o, 0)
        assertTrue(f.any { it.code == "MASTITIS" })
    }

    @Test fun normalObservationGivesNoFindings() {
        val cfg = Seed.defaultConfigs.first { it.species == Species.SHEEP }
        val o = HealthObservation(animalId = 1, temperatureC = 39.0, respirationRate = 25)
        assertTrue(InferenceEngine.evaluate(Species.SHEEP, Sex.FEMALE, cfg, o, 0).isEmpty())
    }
}

package com.ame.smartlivestock.domain

import com.ame.smartlivestock.data.Species

/**
 * Expected birth date from mating date. The result is an estimate with an uncertainty
 * window, never a confirmed date (spec §5).
 */
object Gestation {
    fun expectedBirth(matingEpochDay: Long, gestationDays: Int): Long = matingEpochDay + gestationDays

    /** ± days shown around the estimate. Rough, deliberately conservative. */
    fun windowDays(s: Species): Int = when (s) {
        Species.SHEEP, Species.GOAT -> 5
        Species.CATTLE -> 10
        Species.CAMEL -> 15
    }

    /** Approximate age (days) below which an animal is counted as a newborn/pre-weaning. */
    fun newbornAgeDays(s: Species): Int = when (s) {
        Species.SHEEP, Species.GOAT -> 90
        Species.CATTLE -> 180
        Species.CAMEL -> 365
    }
}

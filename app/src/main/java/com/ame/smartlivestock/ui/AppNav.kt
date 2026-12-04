package com.ame.smartlivestock.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ame.smartlivestock.data.Species
import com.ame.smartlivestock.ui.screens.*

object Routes {
    const val HOME = "home"
    fun dashboard(s: Species) = "dashboard/${s.name}"
    fun animals(s: Species) = "animals/${s.name}"
    fun animal(id: Long) = "animal/$id"
    fun animalForm(s: Species, id: Long = -1, dam: Long = -1, sire: Long = -1) = "animalForm/${s.name}?id=$id&dam=$dam&sire=$sire"
    fun mating(femaleId: Long) = "mating/$femaleId"
    fun observe(animalId: Long) = "observe/$animalId"
    fun alerts(s: Species) = "alerts/${s.name}"
    fun finance(s: Species) = "finance/${s.name}"
    fun breeds(s: Species) = "breeds/${s.name}"
    fun births(s: Species) = "births/${s.name}"
    const val SETTINGS = "settings"
}

@Composable
fun AppNav(vm: AppViewModel) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    val sp = navArgument("sp") { type = NavType.StringType }
    val longArg = { name: String -> navArgument(name) { type = NavType.LongType; defaultValue = -1L } }

    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(onSpecies = { nav.navigate(Routes.dashboard(it)) }, onSettings = { nav.navigate(Routes.SETTINGS) })
        }
        composable("dashboard/{sp}", listOf(sp)) { e ->
            val s = Species.valueOf(e.arguments!!.getString("sp")!!)
            DashboardScreen(vm, s, nav, back)
        }
        composable("animals/{sp}", listOf(sp)) { e ->
            val s = Species.valueOf(e.arguments!!.getString("sp")!!)
            AnimalListScreen(vm, s, onOpen = { nav.navigate(Routes.animal(it)) }, onAdd = { nav.navigate(Routes.animalForm(s)) }, onBack = back)
        }
        composable("animal/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
            AnimalDetailScreen(vm, e.arguments!!.getLong("id"), nav, back)
        }
        composable(
            "animalForm/{sp}?id={id}&dam={dam}&sire={sire}",
            listOf(sp, longArg("id"), longArg("dam"), longArg("sire")),
        ) { e ->
            val a = e.arguments!!
            val editing = a.getLong("id") > 0
            AnimalFormScreen(
                vm, Species.valueOf(a.getString("sp")!!), a.getLong("id"), a.getLong("dam"), a.getLong("sire"),
                onSaved = { id -> nav.popBackStack(); if (!editing) nav.navigate(Routes.animal(id)) },
                onBack = back,
            )
        }
        composable("mating/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
            MatingFormScreen(vm, e.arguments!!.getLong("id"), onDone = back, onBack = back)
        }
        composable("observe/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
            ObservationScreen(vm, e.arguments!!.getLong("id"), onDone = back, onBack = back)
        }
        composable("alerts/{sp}", listOf(sp)) { e ->
            val s = Species.valueOf(e.arguments!!.getString("sp")!!)
            AlertsScreen(vm, s, onRecheck = { nav.navigate(Routes.observe(it)) }, onAnimal = { nav.navigate(Routes.animal(it)) }, onBack = back)
        }
        composable("finance/{sp}", listOf(sp)) { e ->
            FinanceScreen(vm, Species.valueOf(e.arguments!!.getString("sp")!!), back)
        }
        composable("breeds/{sp}", listOf(sp)) { e ->
            BreedsScreen(vm, Species.valueOf(e.arguments!!.getString("sp")!!), back)
        }
        composable("births/{sp}", listOf(sp)) { e ->
            ExpectedBirthsScreen(vm, Species.valueOf(e.arguments!!.getString("sp")!!), onAnimal = { nav.navigate(Routes.animal(it)) }, onBack = back)
        }
        composable(Routes.SETTINGS) { SettingsScreen(vm, back) }
    }
}

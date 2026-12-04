package com.ame.smartlivestock.data

import android.content.Context
import com.ame.smartlivestock.ui.Lang
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("ame_prefs", Context.MODE_PRIVATE)

    private val _lang = MutableStateFlow(runCatching { Lang.valueOf(sp.getString("lang", "AR")!!) }.getOrDefault(Lang.AR))
    val lang: StateFlow<Lang> = _lang

    private val _theme = MutableStateFlow(runCatching { ThemeMode.valueOf(sp.getString("theme", "SYSTEM")!!) }.getOrDefault(ThemeMode.SYSTEM))
    val theme: StateFlow<ThemeMode> = _theme

    /** Inbreeding warning threshold (coefficient of the planned offspring). 0.0625 = 6.25 %. */
    private val _inbreedingLimit = MutableStateFlow(sp.getFloat("inbreeding_limit", 0.0625f).toDouble())
    val inbreedingLimit: StateFlow<Double> = _inbreedingLimit

    fun setLang(l: Lang) { _lang.value = l; sp.edit().putString("lang", l.name).apply() }
    fun setTheme(t: ThemeMode) { _theme.value = t; sp.edit().putString("theme", t.name).apply() }
    fun setInbreedingLimit(v: Double) { _inbreedingLimit.value = v; sp.edit().putFloat("inbreeding_limit", v.toFloat()).apply() }
}

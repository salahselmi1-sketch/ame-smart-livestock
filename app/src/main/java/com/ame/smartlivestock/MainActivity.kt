package com.ame.smartlivestock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ame.smartlivestock.data.ThemeMode
import com.ame.smartlivestock.ui.AppNav
import com.ame.smartlivestock.ui.AppViewModel
import com.ame.smartlivestock.ui.Lang
import com.ame.smartlivestock.ui.LocalLang
import com.ame.smartlivestock.ui.theme.AmeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AppViewModel = viewModel()
            val lang by vm.prefs.lang.collectAsState()
            val theme by vm.prefs.theme.collectAsState()
            val dark = when (theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            CompositionLocalProvider(
                LocalLang provides lang,
                LocalLayoutDirection provides if (lang == Lang.AR) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                AmeTheme(dark) { AppNav(vm) }
            }
        }
    }
}

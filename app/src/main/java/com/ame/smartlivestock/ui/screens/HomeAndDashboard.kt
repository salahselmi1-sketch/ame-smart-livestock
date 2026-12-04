@file:OptIn(ExperimentalMaterial3Api::class)

package com.ame.smartlivestock.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.ame.smartlivestock.data.*
import com.ame.smartlivestock.domain.Gestation
import com.ame.smartlivestock.ui.*

@Composable
fun HomeScreen(onSpecies: (Species) -> Unit, onSettings: () -> Unit) {
    Scaffold(topBar = {
        AppTopBar("AME Smart Livestock", actions = {
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, tr("الإعدادات", "Settings")) }
        })
    }) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                tr("نظام ذكي لإدارة وتربية وإنتاج الثروة الحيوانية", "Smart system for livestock management, breeding and production"),
                style = MaterialTheme.typography.bodyLarge,
            )
            Species.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { s ->
                        ElevatedCard(onClick = { onSpecies(s) }, modifier = Modifier.weight(1f).height(150.dp)) {
                            Column(
                                Modifier.fillMaxSize().padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(s.emoji(), fontSize = 44.sp)
                                Text(tr(s.label()), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(s.brand(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            Text(
                tr(
                    "تنبيه: التوصيات الصحية والتناسلية إرشادية ولا تغني عن الطبيب البيطري.",
                    "Note: health and reproduction guidance is advisory and does not replace a veterinarian.",
                ),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun DashboardScreen(vm: AppViewModel, s: Species, nav: NavController, onBack: () -> Unit) {
    val animals by vm.animals(s).collectAsState(initial = emptyList())
    val matings by vm.matings(s).collectAsState(initial = emptyList())
    val alerts by vm.alerts(s).collectAsState(initial = emptyList())
    val txs by vm.transactions(s).collectAsState(initial = emptyList())
    val today = todayEpoch()

    val active = animals.filter { it.status != AnimalStatus.SOLD && it.status != AnimalStatus.DEAD }
    val activeIds = active.map { it.id }.toSet()
    val expected30 = matings.count {
        it.birthDate == null && it.pregnancyResult != PregnancyResult.NEGATIVE &&
            it.femaleId in activeIds && it.expectedBirth in today..(today + 30)
    }
    val newborn = active.count { a -> a.birthDate?.let { today - it <= Gestation.newbornAgeDays(s) } == true }
    val openAlerts = alerts.count { it.state != AlertState.RESOLVED }
    val net = txs.groupBy { it.currency }.mapValues { (_, l) -> l.sumOf { if (it.type == TxType.INCOME) it.amount else -it.amount } }

    Scaffold(topBar = { AppTopBar("${s.emoji()} ${s.brand()}", onBack) }) { pad ->
        Column(
            Modifier.padding(pad).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val stats = listOf(
                Triple(tr("إجمالي الحيوانات", "Total animals"), active.size.toString(), false),
                Triple(tr("الذكور", "Males"), active.count { it.sex == Sex.MALE }.toString(), false),
                Triple(tr("الإناث", "Females"), active.count { it.sex == Sex.FEMALE }.toString(), false),
                Triple(tr("الحوامل", "Pregnant"), active.count { it.reproStatus == ReproStatus.PREGNANT }.toString(), false),
                Triple(tr("المرضعات", "Lactating"), active.count { it.reproStatus == ReproStatus.LACTATING }.toString(), false),
                Triple(tr("المواليد (قبل الفطام تقريباً)", "Young (approx. pre-weaning)"), newborn.toString(), false),
                Triple(tr("حالات التسمين", "Fattening"), active.count { it.purpose == Purpose.FATTENING }.toString(), false),
                Triple(tr("الحالات المرضية", "Sick"), active.count { it.status == AnimalStatus.SICK }.toString(), active.any { it.status == AnimalStatus.SICK }),
                Triple(tr("المعزولة", "Isolated"), active.count { it.status == AnimalStatus.ISOLATED }.toString(), false),
            )
            stats.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (l, v, h) -> StatCard(l, v, Modifier.weight(1f), highlight = h) }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard(tr("ولادات متوقعة خلال 30 يوماً", "Expected births in 30 days"), expected30.toString(), Modifier.weight(1f)) {
                    nav.navigate(Routes.births(s))
                }
                StatCard(tr("تنبيهات مفتوحة", "Open alerts"), openAlerts.toString(), Modifier.weight(1f), highlight = openAlerts > 0) {
                    nav.navigate(Routes.alerts(s))
                }
            }
            SectionCard(tr("الأرباح والخسائر (صافي مسجل)", "Profit & loss (recorded net)")) {
                if (net.isEmpty()) Text(tr("لا توجد حركات مالية بعد", "No transactions yet"))
                net.forEach { (cur, v) -> InfoRow(cur, v.str()) }
            }

            Text(tr("الوحدات", "Modules"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            ModuleButton(tr("سجل الحيوانات والهوية الرقمية", "Animal registry & digital ID")) { nav.navigate(Routes.animals(s)) }
            ModuleButton(tr("التنبيهات والإرشاد الذكي", "Alerts & smart guidance")) { nav.navigate(Routes.alerts(s)) }
            ModuleButton(tr("الولادات المتوقعة", "Expected births")) { nav.navigate(Routes.births(s)) }
            ModuleButton(tr("الإدارة المالية", "Finance")) { nav.navigate(Routes.finance(s)) }
            ModuleButton(tr("قاعدة بيانات السلالات", "Breed database")) { nav.navigate(Routes.breeds(s)) }

            Text(tr("وحدات المراحل القادمة", "Upcoming modules"), style = MaterialTheme.typography.titleSmall)
            listOf(
                T("التغذية وتركيب العلائق (البرمجة الخطية)", "Nutrition & least-cost rations (LP)"),
                T("إنتاج الحليب", "Milk production"), T("التسمين واللحوم", "Fattening & meat"),
                T("التحصينات والأدوية وفترات السحب", "Vaccines, drugs & withdrawal"),
                T("المراقبة بالكاميرا", "Camera monitoring"), T("تحليل الأصوات", "Audio analysis"),
                T("المراعي والبيئة والحساسات", "Pasture, environment & sensors"), T("المساعد الذكي", "AI assistant"),
            ).forEach { t ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Text("⏳ " + tr(t), Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ModuleButton(text: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(text) }
}

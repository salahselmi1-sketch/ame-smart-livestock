@file:OptIn(ExperimentalMaterial3Api::class)

package com.ame.smartlivestock.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ame.smartlivestock.data.*
import com.ame.smartlivestock.domain.Finding
import com.ame.smartlivestock.domain.Gestation
import com.ame.smartlivestock.ui.*
import com.ame.smartlivestock.ui.theme.severityColor
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

// ======================= Mating form (§5, §6, §7)

@Composable
fun MatingFormScreen(vm: AppViewModel, femaleId: Long, onDone: () -> Unit, onBack: () -> Unit) {
    val female by vm.animal(femaleId).collectAsState(initial = null)
    val f = female ?: return
    val animals by vm.animals(f.species).collectAsState(initial = emptyList())
    val configs by vm.configs.collectAsState(initial = emptyList())
    val limit by vm.prefs.inbreedingLimit.collectAsState()
    val gestation = configs.firstOrNull { it.species == f.species }?.gestationDays
        ?: Seed.defaultConfigs.first { it.species == f.species }.gestationDays

    var type by remember { mutableStateOf(MatingType.NATURAL) }
    var maleId by remember { mutableStateOf<Long?>(null) }
    var date by remember { mutableStateOf(todayEpoch().fmtDate()) }
    var semen by remember { mutableStateOf("") }
    var tech by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var kinship by remember { mutableStateOf<Double?>(null) }

    val males: List<Animal?> = listOf<Animal?>(null) + animals.filter {
        it.sex == Sex.MALE && (it.status == AnimalStatus.PRESENT || it.status == AnimalStatus.ISOLATED)
    }
    LaunchedEffect(maleId, animals) {
        kinship = maleId?.let { vm.pedigree(f.species).kinship(it, f.id) }
    }
    val d = parseDate(date)

    Scaffold(topBar = { AppTopBar("${tr("تسجيل تلقيح", "Record mating")} — #${f.tagNumber}", onBack) }) { pad ->
        Column(
            Modifier.padding(pad).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Dropdown(tr("نوع التلقيح", "Mating type"), MatingType.entries, type, { tr(it.label()) }, { type = it })
            Dropdown(
                tr("الذكر", "Sire"), males, animals.firstOrNull { it.id == maleId },
                { a -> a?.let { "#${it.tagNumber} ${it.name}" } ?: tr("غير محدد / من بنك السائل المنوي", "Not set / semen bank") },
                { maleId = it?.id },
            )
            if (type == MatingType.AI) {
                Field(tr("رمز القصبة / الثور المانح", "Straw / donor code"), semen, { semen = it })
                Field(tr("الفني المنفذ", "Technician"), tech, { tech = it })
            }
            DateField(tr("تاريخ التلقيح", "Mating date"), date, { date = it })
            Field(tr("ملاحظات (علامات الشبق...)", "Notes (heat signs…)"), notes, { notes = it }, singleLine = false)

            kinship?.let { k ->
                val warn = k >= limit
                Card(colors = CardDefaults.cardColors(containerColor = if (warn) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            tr("معامل زواج الأقارب المتوقع للمولود: ", "Expected offspring inbreeding: ") + String.format(Locale.US, "%.2f%%", k * 100),
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            if (warn) tr("⚠️ قرابة مرتفعة — يُنصح باختيار ذكر آخر.", "⚠️ High relationship — consider another sire.")
                            else tr("ضمن الحد المسموح (${String.format(Locale.US, "%.2f", limit * 100)}%).", "Within limit (${String.format(Locale.US, "%.2f", limit * 100)}%)."),
                        )
                        Text(tr("يعتمد على السجل المتوفر فقط.", "Based on recorded pedigree only."), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            d?.let {
                SectionCard {
                    Text(tr("مدة الحمل المعتمدة: $gestation يوماً", "Gestation used: $gestation days"))
                    Text(
                        tr("موعد الولادة التقديري: ", "Estimated due date: ") + Gestation.expectedBirth(it, gestation).fmtDate() +
                            " (±${Gestation.windowDays(f.species)})",
                        fontWeight = FontWeight.Bold,
                    )
                    Text(tr("تقدير فقط؛ يختلف حسب الفرد والسلالة.", "Estimate only; varies by individual and breed."), style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(
                onClick = {
                    val day = d ?: return@Button
                    vm.saveMating(
                        f,
                        MatingRecord(femaleId = f.id, maleId = maleId, type = type, date = day, semenCode = semen, technician = tech, expectedBirth = day, notes = notes),
                        onDone,
                    )
                },
                enabled = d != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(tr("حفظ", "Save")) }
        }
    }
}

// ======================= Health observation → inference (§13, §14, §23, §33)

@Composable
fun ObservationScreen(vm: AppViewModel, animalId: Long, onDone: () -> Unit, onBack: () -> Unit) {
    val animal by vm.animal(animalId).collectAsState(initial = null)
    val a = animal ?: return
    var temp by remember { mutableStateOf("") }
    var resp by remember { mutableStateOf("") }
    var feed by remember { mutableStateOf("") }
    var milk by remember { mutableStateOf("") }
    var rum by remember { mutableStateOf("") }
    var amb by remember { mutableStateOf("") }
    var hum by remember { mutableStateOf("") }
    var appetite by remember { mutableStateOf(false) }
    var stool by remember { mutableStateOf(false) }
    var udder by remember { mutableStateOf(false) }
    var lame by remember { mutableStateOf(false) }
    var bloat by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Finding>?>(null) }
    var saving by remember { mutableStateOf(false) }

    Scaffold(topBar = { AppTopBar("${tr("فحص صحي", "Health check")} — #${a.tagNumber}", onBack) }) { pad ->
        Column(
            Modifier.padding(pad).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionCard(tr("القياسات", "Measurements")) {
                NumField(tr("حرارة الجسم (°م)", "Body temperature (°C)"), temp, { temp = it })
                NumField(tr("معدل التنفس (نفس/دقيقة)", "Respiration (breaths/min)"), resp, { resp = it }, integer = true)
                NumField(tr("تغير استهلاك العلف % (مثال: ‎-20)", "Feed intake change % (e.g. -20)"), feed, { feed = it })
                if (a.sex == Sex.FEMALE) NumField(tr("تغير إنتاج الحليب %", "Milk yield change %"), milk, { milk = it })
                NumField(tr("تغير الاجترار %", "Rumination change %"), rum, { rum = it })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NumField(tr("حرارة الجو °م", "Ambient °C"), amb, { amb = it }, Modifier.weight(1f))
                    NumField(tr("الرطوبة %", "Humidity %"), hum, { hum = it }, Modifier.weight(1f))
                }
            }
            SectionCard(tr("العلامات الظاهرة", "Visible signs")) {
                CheckRow(tr("فقدان الشهية", "Loss of appetite"), appetite) { appetite = it }
                CheckRow(tr("تغير شكل أو قوام البراز", "Abnormal stool"), stool) { stool = it }
                if (a.sex == Sex.FEMALE) CheckRow(tr("تورم الضرع", "Udder swelling"), udder) { udder = it }
                CheckRow(tr("عرج", "Lameness"), lame) { lame = it }
                CheckRow(tr("انتفاخ", "Bloating"), bloat) { bloat = it }
                Field(tr("ملاحظات", "Notes"), notes, { notes = it }, singleLine = false)
            }
            Button(
                enabled = !saving,
                onClick = {
                    saving = true
                    vm.saveObservation(
                        a,
                        HealthObservation(
                            animalId = a.id, temperatureC = temp.toDoubleOrNullN(), respirationRate = resp.toIntOrNullN(),
                            feedIntakeChangePct = feed.toDoubleOrNullN(), milkChangePct = milk.toDoubleOrNullN(),
                            ruminationChangePct = rum.toDoubleOrNullN(), ambientTempC = amb.toDoubleOrNullN(), humidityPct = hum.toDoubleOrNullN(),
                            appetiteLoss = appetite, abnormalStool = stool, udderSwelling = udder, lameness = lame, bloating = bloat, notes = notes,
                        ),
                    ) { results = it; saving = false }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(tr("حفظ وتحليل", "Save & analyse")) }
        }
    }

    results?.let { list ->
        AlertDialog(
            onDismissRequest = { results = null; onDone() },
            title = { Text(if (list.isEmpty()) tr("لا توجد مؤشرات خطر", "No risk signs found") else tr("نتائج التحليل", "Analysis results")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (list.isEmpty()) Text(tr("حسب البيانات المدخلة فقط. استمر في المراقبة.", "Based on entered data only. Keep monitoring."))
                    list.forEach { FindingView(it) }
                    if (list.isNotEmpty()) Text(
                        tr("أُضيفت التنبيهات إلى قسم التنبيهات. هذا ليس تشخيصاً؛ راجع الطبيب البيطري.",
                            "Alerts were added. This is not a diagnosis; consult a veterinarian."),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { results = null; onDone() }) { Text(tr("حسناً", "OK")) } },
        )
    }
}

@Composable
private fun FindingView(f: Finding) {
    val lang = LocalLang.current
    Column {
        Text("● ${tr(f.title)} — ${tr(f.severity.label())}", color = severityColor(f.severity), fontWeight = FontWeight.Bold)
        Text(tr("الأدلة: ", "Evidence: ") + f.evidence.joinToString(tr("، ", ", ")) { it.get(lang) }, style = MaterialTheme.typography.bodySmall)
        if (f.alternatives.isNotEmpty())
            Text(tr("احتمالات بديلة: ", "Alternatives: ") + f.alternatives.joinToString(tr("، ", ", ")) { it.get(lang) }, style = MaterialTheme.typography.bodySmall)
        Text(tr("الإجراء المقترح: ", "Suggested action: ") + tr(f.action), style = MaterialTheme.typography.bodyMedium)
    }
}

// ======================= Alerts workflow (§23)

@Composable
fun AlertsScreen(vm: AppViewModel, s: Species, onRecheck: (Long) -> Unit, onAnimal: (Long) -> Unit, onBack: () -> Unit) {
    val alerts by vm.alerts(s).collectAsState(initial = emptyList())
    val animals by vm.animals(s).collectAsState(initial = emptyList())
    val lang = LocalLang.current
    var tab by remember { mutableIntStateOf(0) }
    val states = listOf(AlertState.OPEN, AlertState.CORRECTED_PENDING_RECHECK, AlertState.RESOLVED)
    val shown = alerts.filter { it.state == states[tab] }.sortedWith(compareByDescending<Alert> { it.severity }.thenByDescending { it.updatedAt })

    Scaffold(topBar = { AppTopBar("${tr("التنبيهات", "Alerts")} — ${tr(s.label())}", onBack) }) { pad ->
        Column(Modifier.padding(pad)) {
            TabRow(selectedTabIndex = tab) {
                states.forEachIndexed { i, st ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = {
                        Text("${tr(when (st) {
                            AlertState.OPEN -> T("مفتوحة", "Open")
                            AlertState.CORRECTED_PENDING_RECHECK -> T("بانتظار الفحص", "Recheck")
                            AlertState.RESOLVED -> T("محلولة", "Resolved")
                        })} (${alerts.count { it.state == st }})")
                    })
                }
            }
            if (shown.isEmpty()) EmptyHint(tr("لا توجد تنبيهات هنا", "Nothing here"))
            LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(shown, key = { it.id }) { al ->
                    val an = animals.firstOrNull { it.id == al.animalId }
                    val logs by vm.alertLogs(al.id).collectAsState(initial = emptyList())
                    var showLog by remember { mutableStateOf(false) }
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.height(IntrinsicSize.Min)) {
                            Box(Modifier.width(6.dp).fillMaxHeight().background(severityColor(al.severity)))
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(if (lang == Lang.AR) al.titleAr else al.titleEn, fontWeight = FontWeight.Bold)
                                Text("${tr("الخطورة", "Severity")}: ${tr(al.severity.label())} · ${tr(al.state.label())}",
                                    color = severityColor(al.severity), style = MaterialTheme.typography.bodySmall)
                                an?.let {
                                    TextButton(onClick = { onAnimal(it.id) }, contentPadding = PaddingValues(0.dp)) { Text("#${it.tagNumber} ${it.name}") }
                                }
                                Text(fmtTime(al.createdAt), style = MaterialTheme.typography.bodySmall)
                                Text(if (lang == Lang.AR) al.detailAr else al.detailEn, style = MaterialTheme.typography.bodySmall)
                                Text(tr("الإجراء المقترح: ", "Suggested action: ") + (if (lang == Lang.AR) al.actionAr else al.actionEn))
                                if (al.continuedCount > 0) Text(
                                    tr("⚠️ تم الاستكمال ${al.continuedCount} مرة والمشكلة ما زالت مفتوحة", "⚠️ Continued ${al.continuedCount}× — still unresolved"),
                                    color = Color(0xFFEF6C00), style = MaterialTheme.typography.bodySmall,
                                )
                                if (al.state != AlertState.RESOLVED) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (al.state == AlertState.OPEN) Button(onClick = { vm.markCorrected(al) }) { Text(tr("تم التصحيح", "Corrected")) }
                                    al.animalId?.let { aid -> OutlinedButton(onClick = { onRecheck(aid) }) { Text(tr("إعادة الفحص", "Recheck")) } }
                                    if (al.state == AlertState.OPEN) OutlinedButton(onClick = { vm.markContinued(al) }) { Text(tr("استكمال", "Continue")) }
                                }
                                TextButton(onClick = { showLog = !showLog }) { Text(tr("سجل الإجراءات (${logs.size})", "Action log (${logs.size})")) }
                                if (showLog) logs.forEach { l ->
                                    Text("• ${fmtTime(l.time)} — ${tr(alertLogLabel(l.action))}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun fmtTime(ms: Long): String =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDateTime().toString().replace('T', ' ').take(16)

// ======================= Expected births (§5)

@Composable
fun ExpectedBirthsScreen(vm: AppViewModel, s: Species, onAnimal: (Long) -> Unit, onBack: () -> Unit) {
    val matings by vm.matings(s).collectAsState(initial = emptyList())
    val animals by vm.animals(s).collectAsState(initial = emptyList())
    val byId = animals.associateBy { it.id }
    val today = todayEpoch()
    val pending = matings.filter {
        it.birthDate == null && it.pregnancyResult != PregnancyResult.NEGATIVE &&
            byId[it.femaleId]?.let { f -> f.status != AnimalStatus.SOLD && f.status != AnimalStatus.DEAD } == true
    }.sortedBy { it.expectedBirth }
    val w = Gestation.windowDays(s).toLong()

    Scaffold(topBar = { AppTopBar("${tr("الولادات المتوقعة", "Expected births")} — ${tr(s.label())}", onBack) }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (pending.isEmpty()) item { EmptyHint(tr("لا توجد ولادات متوقعة", "No expected births")) }
            items(pending, key = { it.id }) { m ->
                val f = byId[m.femaleId]!!
                val left = m.expectedBirth - today
                Card(onClick = { onAnimal(f.id) }, modifier = Modifier.fillMaxWidth(),
                    colors = if (left in -w..w) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer) else CardDefaults.cardColors()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("#${f.tagNumber} ${f.name}", fontWeight = FontWeight.Bold)
                        Text("${tr("التقدير", "Estimate")}: ${m.expectedBirth.fmtDate()} (±$w) · " +
                            if (left >= 0) tr("بعد $left يوم", "in $left days") else tr("تجاوز التقدير بـ ${-left} يوم", "${-left} days past estimate"))
                        Text("${tr("الحمل", "Pregnancy")}: ${tr(m.pregnancyResult.label())}", style = MaterialTheme.typography.bodySmall)
                        if (left in 0L..w) Text(tr("راقب علامات اقتراب الولادة وجهّز مكان الولادة.", "Watch for signs of approaching birth and prepare the birthing area."),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@file:OptIn(ExperimentalMaterial3Api::class)

package com.ame.smartlivestock.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ame.smartlivestock.data.*
import com.ame.smartlivestock.ui.*

// ======================= Finance (§27)

@Composable
fun FinanceScreen(vm: AppViewModel, s: Species, onBack: () -> Unit) {
    val txs by vm.transactions(s).collectAsState(initial = emptyList())
    var adding by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { AppTopBar("${tr("الإدارة المالية", "Finance")} — ${tr(s.label())}", onBack) },
        floatingActionButton = { FloatingActionButton(onClick = { adding = true }) { Icon(Icons.Default.Add, tr("إضافة", "Add")) } },
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                SectionCard(tr("الملخص حسب العملة", "Summary by currency")) {
                    if (txs.isEmpty()) Text(tr("لا توجد حركات", "No transactions"))
                    txs.groupBy { it.currency }.forEach { (cur, l) ->
                        val inc = l.filter { it.type == TxType.INCOME }.sumOf { it.amount }
                        val exp = l.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
                        Text(cur, fontWeight = FontWeight.Bold)
                        InfoRow(tr("الإيرادات", "Income"), inc.str())
                        InfoRow(tr("المصروفات", "Expenses"), exp.str())
                        InfoRow(tr("الصافي", "Net"), (inc - exp).str())
                    }
                }
            }
            item {
                val exp = txs.filter { it.type == TxType.EXPENSE }
                if (exp.isNotEmpty()) SectionCard(tr("المصروفات حسب البند", "Expenses by category")) {
                    exp.groupBy { it.category to it.currency }.entries.sortedByDescending { e -> e.value.sumOf { it.amount } }.forEach { (k, l) ->
                        InfoRow(tr(FinanceCategories.label(k.first)), "${l.sumOf { it.amount }.str()} ${k.second}")
                    }
                }
            }
            items(txs, key = { it.id }) { t ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(tr(FinanceCategories.label(t.category)), fontWeight = FontWeight.Bold)
                            Text("${t.date.fmtDate()}  ${t.note}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            (if (t.type == TxType.INCOME) "+" else "−") + "${t.amount.str()} ${t.currency}",
                            color = if (t.type == TxType.INCOME) Color(0xFF2E7D32) else Color(0xFFC62828), fontWeight = FontWeight.Bold,
                        )
                        IconButton(onClick = { vm.deleteTx(t) }) { Icon(Icons.Default.Delete, tr("حذف", "Delete")) }
                    }
                }
            }
        }
    }

    if (adding) {
        var type by remember { mutableStateOf(TxType.EXPENSE) }
        var cat by remember { mutableStateOf(FinanceCategories.expense.first().first) }
        var amount by remember { mutableStateOf("") }
        var cur by remember { mutableStateOf("ILS") }
        var date by remember { mutableStateOf(todayEpoch().fmtDate()) }
        var note by remember { mutableStateOf("") }
        val cats = if (type == TxType.INCOME) FinanceCategories.income else FinanceCategories.expense
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(tr("حركة مالية جديدة", "New transaction")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Dropdown(tr("النوع", "Type"), TxType.entries, type,
                        { if (it == TxType.INCOME) tr("إيراد", "Income") else tr("مصروف", "Expense") },
                        { type = it; cat = (if (it == TxType.INCOME) FinanceCategories.income else FinanceCategories.expense).first().first })
                    Dropdown(tr("البند", "Category"), cats.map { it.first }, cat, { tr(FinanceCategories.label(it)) }, { cat = it })
                    NumField(tr("المبلغ", "Amount"), amount, { amount = it })
                    Dropdown(tr("العملة", "Currency"), FinanceCategories.currencies, cur, { it }, { cur = it })
                    DateField(tr("التاريخ", "Date"), date, { date = it })
                    Field(tr("ملاحظة", "Note"), note, { note = it })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = amount.toDoubleOrNullN() ?: return@TextButton
                    val d = parseDate(date) ?: return@TextButton
                    if (amt <= 0) return@TextButton
                    vm.addTx(FinanceTx(species = s, type = type, category = cat, amount = amt, currency = cur, date = d, note = note.trim()))
                    adding = false
                }) { Text(tr("حفظ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text(tr("إلغاء", "Cancel")) } },
        )
    }
}

// ======================= Breeds (§3)

@Composable
fun BreedsScreen(vm: AppViewModel, s: Species, onBack: () -> Unit) {
    val breeds by vm.breeds(s).collectAsState(initial = emptyList())
    val lang = LocalLang.current
    var adding by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { AppTopBar("${tr("السلالات", "Breeds")} — ${tr(s.label())}", onBack) },
        floatingActionButton = { FloatingActionButton(onClick = { adding = true }) { Icon(Icons.Default.Add, tr("إضافة سلالة", "Add breed")) } },
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text(
                    tr("بيانات الإنتاج لكل سلالة (الوزن، الحليب، الخصوبة...) تُدخل من مراجع موثقة ولا تُفترض. الأسماء المحلية غير الموثقة وراثياً مُعلَّمة كـ«نمط محلي».",
                        "Production data per breed is entered from documented references, never assumed. Local names not documented as distinct breeds are marked “local type”."),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            items(breeds, key = { it.id }) { b ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (lang == Lang.AR) b.nameAr else b.nameEn, fontWeight = FontWeight.Bold)
                            Text(if (lang == Lang.AR) b.nameEn else b.nameAr, style = MaterialTheme.typography.bodySmall)
                            val origin = if (lang == Lang.AR) b.originAr else b.originEn
                            if (origin.isNotBlank()) Text("${tr("المنشأ", "Origin")}: $origin", style = MaterialTheme.typography.bodySmall)
                            if (b.notes.isNotBlank()) Text(b.notes, style = MaterialTheme.typography.bodySmall)
                            if (b.references.isNotBlank()) Text("${tr("المراجع", "References")}: ${b.references}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (b.isLocalType) AssistChip(onClick = {}, label = { Text(tr("نمط محلي", "Local type")) })
                        if (b.custom) IconButton(onClick = { vm.deleteBreed(b) }) { Icon(Icons.Default.Delete, tr("حذف", "Delete")) }
                    }
                }
            }
        }
    }

    if (adding) {
        var ar by remember { mutableStateOf("") }
        var en by remember { mutableStateOf("") }
        var origin by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var refs by remember { mutableStateOf("") }
        var local by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(tr("سلالة / تصنيف جديد", "New breed / type")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Field(tr("الاسم بالعربية", "Arabic name"), ar, { ar = it })
                    Field(tr("الاسم بالإنجليزية", "English name"), en, { en = it })
                    Field(tr("المنشأ", "Origin"), origin, { origin = it })
                    Field(tr("الخصائص والملاحظات", "Traits & notes"), notes, { notes = it }, singleLine = false)
                    Field(tr("المراجع العلمية", "References"), refs, { refs = it }, singleLine = false)
                    CheckRow(tr("نمط محلي غير موثق كسلالة مستقلة", "Local type, not documented as a distinct breed"), local) { local = it }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (ar.isBlank() && en.isBlank()) return@TextButton
                    vm.addBreed(Breed(species = s, nameAr = ar.ifBlank { en }, nameEn = en.ifBlank { ar }, originAr = origin, originEn = origin,
                        isLocalType = local, notes = notes, references = refs, custom = true))
                    adding = false
                }) { Text(tr("حفظ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text(tr("إلغاء", "Cancel")) } },
        )
    }
}

// ======================= Settings / owner controls (§34, §35)

@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val lang by vm.prefs.lang.collectAsState()
    val theme by vm.prefs.theme.collectAsState()
    val limit by vm.prefs.inbreedingLimit.collectAsState()
    val configs by vm.configs.collectAsState(initial = emptyList())
    var limitText by remember(limit) { mutableStateOf((limit * 100).str()) }

    Scaffold(topBar = { AppTopBar(tr("الإعدادات ولوحة المالك", "Settings & owner panel"), onBack) }) { pad ->
        Column(
            Modifier.padding(pad).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionCard(tr("اللغة", "Language")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(lang == Lang.AR, { vm.prefs.setLang(Lang.AR) }, { Text("العربية") })
                    FilterChip(lang == Lang.EN, { vm.prefs.setLang(Lang.EN) }, { Text("English") })
                }
            }
            SectionCard(tr("المظهر", "Appearance")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { m -> FilterChip(theme == m, { vm.prefs.setTheme(m) }, { Text(tr(m.label())) }) }
                }
            }
            SectionCard(tr("حد التحذير من زواج الأقارب", "Inbreeding warning limit")) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("%", limitText, { limitText = it }, Modifier.weight(1f))
                    Button(onClick = { limitText.toDoubleOrNullN()?.takeIf { it in 0.0..50.0 }?.let { vm.prefs.setInbreedingLimit(it / 100) } }) {
                        Text(tr("حفظ", "Save"))
                    }
                }
            }
            Text(tr("القيم الأولية لكل نوع (قابلة للتعديل)", "Initial values per species (editable)"), style = MaterialTheme.typography.titleMedium)
            Text(
                tr("حدود الحرارة والتنفس قيم بدئية لإطلاق التنبيهات فقط، ويجب مراجعتها مع طبيب بيطري وفق السلالة والمنطقة.",
                    "Temperature and respiration limits are starting points for alerts only; review them with a vet for your breed and region."),
                style = MaterialTheme.typography.bodySmall,
            )
            configs.sortedBy { it.species.ordinal }.forEach { c -> ConfigCard(c) { vm.saveConfig(it) } }
            SectionCard(tr("حول", "About")) {
                Text("AME Smart Livestock V1.0.0")
                Text(tr("المرحلة الأولى: السجل، التكاثر، الوراثة، التنبيهات، المالية، السلالات.", "Phase 1: registry, breeding, genetics, alerts, finance, breeds."),
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ConfigCard(c: SpeciesConfig, onSave: (SpeciesConfig) -> Unit) {
    var g by remember(c) { mutableStateOf(c.gestationDays.toString()) }
    var hi by remember(c) { mutableStateOf(c.tempUpperC.str()) }
    var lo by remember(c) { mutableStateOf(c.tempLowerC.str()) }
    var r by remember(c) { mutableStateOf(c.respUpper.toString()) }
    SectionCard("${c.species.emoji()} ${tr(c.species.label())}") {
        NumField(tr("مدة الحمل (يوم)", "Gestation (days)"), g, { g = it }, integer = true)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumField(tr("حد الحرارة الأعلى °م", "Upper temp °C"), hi, { hi = it }, Modifier.weight(1f))
            NumField(tr("حد الحرارة الأدنى °م", "Lower temp °C"), lo, { lo = it }, Modifier.weight(1f))
        }
        NumField(tr("حد التنفس الأعلى /دقيقة", "Upper respiration /min"), r, { r = it }, integer = true)
        Button(onClick = {
            val gi = g.toIntOrNullN(); val h = hi.toDoubleOrNullN(); val l = lo.toDoubleOrNullN(); val ri = r.toIntOrNullN()
            if (gi != null && h != null && l != null && ri != null && gi in 100..450 && l < h)
                onSave(c.copy(gestationDays = gi, tempUpperC = h, tempLowerC = l, respUpper = ri))
        }) { Text(tr("حفظ", "Save")) }
    }
}

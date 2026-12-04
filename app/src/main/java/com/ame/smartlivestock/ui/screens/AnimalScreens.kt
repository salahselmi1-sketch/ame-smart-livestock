@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.ame.smartlivestock.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.ame.smartlivestock.data.*
import com.ame.smartlivestock.domain.Gestation
import com.ame.smartlivestock.ui.*
import java.util.Locale

// ======================= List

@Composable
fun AnimalListScreen(vm: AppViewModel, s: Species, onOpen: (Long) -> Unit, onAdd: () -> Unit, onBack: () -> Unit) {
    val animals by vm.animals(s).collectAsState(initial = emptyList())
    val breeds by vm.breeds(s).collectAsState(initial = emptyList())
    val lang = LocalLang.current
    var q by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<AnimalStatus?>(null) }
    var sexFilter by remember { mutableStateOf<Sex?>(null) }

    val filtered = animals.filter { a ->
        (statusFilter == null || a.status == statusFilter) &&
            (sexFilter == null || a.sex == sexFilter) &&
            (q.isBlank() || a.tagNumber.contains(q, true) || a.name.contains(q, true) || a.pen.contains(q, true) || a.rfid.contains(q, true))
    }

    Scaffold(
        topBar = { AppTopBar("${tr(s.label())} — ${tr("السجل", "Registry")} (${filtered.size})", onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, tr("إضافة حيوان", "Add animal")) }
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 12.dp)) {
            OutlinedTextField(
                q, { q = it }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true,
                label = { Text(tr("بحث برقم الأذن أو الاسم أو الحظيرة أو RFID", "Search tag, name, pen or RFID")) },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(statusFilter == null && sexFilter == null, { statusFilter = null; sexFilter = null }, { Text(tr("الكل", "All")) })
                Sex.entries.forEach { x -> FilterChip(sexFilter == x, { sexFilter = if (sexFilter == x) null else x }, { Text(tr(x.label())) }) }
                AnimalStatus.entries.forEach { x ->
                    FilterChip(statusFilter == x, { statusFilter = if (statusFilter == x) null else x }, { Text(tr(x.label())) })
                }
            }
            if (filtered.isEmpty()) EmptyHint(tr("لا توجد حيوانات. اضغط + للإضافة.", "No animals. Tap + to add."))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(filtered, key = { it.id }) { a ->
                    val breed = breeds.firstOrNull { it.id == a.breedId }
                    Card(onClick = { onOpen(a.id) }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (a.sex == Sex.MALE) "♂" else "♀", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("#${a.tagNumber}  ${a.name}", fontWeight = FontWeight.Bold)
                                Text(
                                    listOfNotNull(
                                        breed?.let { if (lang == Lang.AR) it.nameAr else it.nameEn },
                                        a.weightKg?.let { "${it.str()} kg" },
                                        a.pen.ifBlank { null },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            AssistChip(onClick = {}, label = { Text(a.status.label().get(lang)) })
                        }
                    }
                }
            }
        }
    }
}

// ======================= Form

@Composable
fun AnimalFormScreen(
    vm: AppViewModel, s: Species, id: Long, damId: Long, sireId: Long,
    onSaved: (Long) -> Unit, onBack: () -> Unit,
) {
    val existing by vm.animalOrNone(id).collectAsState(initial = null)
    val animals by vm.animals(s).collectAsState(initial = emptyList())
    val breeds by vm.breeds(s).collectAsState(initial = emptyList())
    val lang = LocalLang.current

    var loaded by remember { mutableStateOf(id <= 0) }
    var tag by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf(Sex.FEMALE) }
    var breedId by remember { mutableStateOf<Long?>(null) }
    var birth by remember { mutableStateOf(if (damId > 0) todayEpoch().fmtDate() else "") }
    var sire by remember { mutableStateOf<Long?>(sireId.takeIf { it > 0 }) }
    var dam by remember { mutableStateOf<Long?>(damId.takeIf { it > 0 }) }
    var weight by remember { mutableStateOf("") }
    var bcs by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var length by remember { mutableStateOf("") }
    var girth by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(AnimalStatus.PRESENT) }
    var repro by remember { mutableStateOf(ReproStatus.NONE) }
    var purpose by remember { mutableStateOf(Purpose.GENERAL) }
    var pen by remember { mutableStateOf("") }
    var rfid by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existing) {
        val e = existing
        if (e != null && !loaded) {
            tag = e.tagNumber; name = e.name; sex = e.sex; breedId = e.breedId; birth = e.birthDate?.fmtDate() ?: ""
            sire = e.sireId; dam = e.damId; weight = e.weightKg.str(); bcs = e.bcs.str(); height = e.heightCm.str()
            length = e.lengthCm.str(); girth = e.chestGirthCm.str(); status = e.status; repro = e.reproStatus
            purpose = e.purpose; pen = e.pen; rfid = e.rfid; price = e.purchasePrice.str(); value = e.estimatedValue.str(); notes = e.notes
            loaded = true
        }
    }
    // Inherit breed from dam for newborns.
    LaunchedEffect(animals) {
        if (id <= 0 && breedId == null && dam != null) breedId = animals.firstOrNull { it.id == dam }?.breedId
    }

    val msgTagUsed = tr("رقم الأذن مستخدم مسبقاً لهذا النوع", "Ear tag already used for this species")
    val msgTagReq = tr("رقم الأذن مطلوب", "Ear tag is required")
    val msgBcs = tr("درجة حالة الجسم بين 1 و 5", "BCS must be 1–5")
    val msgDate = tr("صيغة التاريخ غير صحيحة", "Invalid date format")

    val others = animals.filter { it.id != id }
    val males: List<Animal?> = listOf<Animal?>(null) + others.filter { it.sex == Sex.MALE }
    val females: List<Animal?> = listOf<Animal?>(null) + others.filter { it.sex == Sex.FEMALE }
    val unknown = tr("غير معروف", "Unknown")

    Scaffold(topBar = { AppTopBar(if (id > 0) tr("تعديل حيوان", "Edit animal") else tr("إضافة حيوان", "Add animal"), onBack) }) { pad ->
        Column(
            Modifier.padding(pad).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionCard(tr("الهوية", "Identity")) {
                Field(tr("رقم الأذن *", "Ear tag *"), tag, { tag = it })
                Field(tr("الاسم (اختياري)", "Name (optional)"), name, { name = it })
                Field("RFID", rfid, { rfid = it })
                Dropdown(tr("الجنس", "Sex"), Sex.entries, sex, { tr(it.label()) }, { sex = it })
                Dropdown<Breed?>(
                    tr("السلالة", "Breed"), listOf<Breed?>(null) + breeds, breeds.firstOrNull { it.id == breedId },
                    { b -> b?.let { if (lang == Lang.AR) it.nameAr else it.nameEn } ?: tr("غير محددة", "Not set") },
                    { breedId = it?.id },
                )
                DateField(tr("تاريخ الميلاد", "Birth date"), birth, { birth = it })
                Dropdown(tr("الأب", "Sire"), males, others.firstOrNull { it.id == sire }, { a -> a?.let { "#${it.tagNumber} ${it.name}" } ?: unknown }, { sire = it?.id })
                Dropdown(tr("الأم", "Dam"), females, others.firstOrNull { it.id == dam }, { a -> a?.let { "#${it.tagNumber} ${it.name}" } ?: unknown }, { dam = it?.id })
            }
            SectionCard(tr("القياسات", "Measurements")) {
                NumField(tr("الوزن الحالي (كغ)", "Current weight (kg)"), weight, { weight = it })
                NumField(tr("درجة حالة الجسم BCS (1-5)", "Body condition score (1–5)"), bcs, { bcs = it })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NumField(tr("الارتفاع سم", "Height cm"), height, { height = it }, Modifier.weight(1f))
                    NumField(tr("الطول سم", "Length cm"), length, { length = it }, Modifier.weight(1f))
                    NumField(tr("محيط الصدر سم", "Girth cm"), girth, { girth = it }, Modifier.weight(1f))
                }
            }
            SectionCard(tr("الحالة والإدارة", "Status & management")) {
                Dropdown(tr("حالة الحيوان", "Animal status"), AnimalStatus.entries, status, { tr(it.label()) }, { status = it })
                if (sex == Sex.FEMALE) Dropdown(tr("الحالة التناسلية", "Reproductive status"), ReproStatus.entries, repro, { tr(it.label()) }, { repro = it })
                Dropdown(tr("الغرض الإنتاجي", "Purpose"), Purpose.entries, purpose, { tr(it.label()) }, { purpose = it })
                Field(tr("الحظيرة / مكان الإيواء", "Pen / housing"), pen, { pen = it })
                NumField(tr("سعر الشراء", "Purchase price"), price, { price = it })
                NumField(tr("القيمة التقديرية", "Estimated value"), value, { value = it })
                Field(tr("ملاحظات", "Notes"), notes, { notes = it }, singleLine = false)
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    val b = bcs.toDoubleOrNullN()
                    val bd = if (birth.isBlank()) null else parseDate(birth)
                    error = when {
                        tag.isBlank() -> msgTagReq
                        b != null && (b < 1 || b > 5) -> msgBcs
                        birth.isNotBlank() && bd == null -> msgDate
                        else -> null
                    }
                    if (error != null) return@Button
                    val prev = existing
                    val newWeight = weight.toDoubleOrNullN()
                    val a = Animal(
                        id = if (id > 0) id else 0, species = s, tagNumber = tag, name = name.trim(), breedId = breedId, sex = sex,
                        birthDate = bd, sireId = sire, damId = dam, weightKg = newWeight,
                        previousWeightKg = if (prev != null && prev.weightKg != newWeight) prev.weightKg else prev?.previousWeightKg,
                        bcs = b, heightCm = height.toDoubleOrNullN(), lengthCm = length.toDoubleOrNullN(), chestGirthCm = girth.toDoubleOrNullN(),
                        status = status, reproStatus = if (sex == Sex.FEMALE) repro else ReproStatus.NONE, purpose = purpose,
                        pen = pen.trim(), rfid = rfid.trim(), purchasePrice = price.toDoubleOrNullN(), estimatedValue = value.toDoubleOrNullN(),
                        notes = notes, createdAt = prev?.createdAt ?: System.currentTimeMillis(),
                    )
                    vm.saveAnimal(a) { newId -> if (newId == null) error = msgTagUsed else onSaved(newId) }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(tr("حفظ", "Save")) }
        }
    }
}

// ======================= Detail

@Composable
fun AnimalDetailScreen(vm: AppViewModel, id: Long, nav: NavController, onBack: () -> Unit) {
    val animal by vm.animal(id).collectAsState(initial = null)
    val a = animal ?: run {
        Scaffold(topBar = { AppTopBar("", onBack) }) { p -> Box(Modifier.padding(p)) { EmptyHint("…") } }
        return
    }
    val animals by vm.animals(a.species).collectAsState(initial = emptyList())
    val breeds by vm.breeds(a.species).collectAsState(initial = emptyList())
    val matings by vm.matingsForFemale(id).collectAsState(initial = emptyList())
    val observations by vm.observations(id).collectAsState(initial = emptyList())
    val lang = LocalLang.current
    val byId = animals.associateBy { it.id }
    val today = todayEpoch()

    var inbreeding by remember { mutableStateOf<Double?>(null) }
    var knownAnc by remember { mutableStateOf(0) }
    LaunchedEffect(animals) {
        val p = vm.pedigree(a.species)
        inbreeding = p.inbreeding(id); knownAnc = p.knownAncestors(id)
    }
    var confirmDelete by remember { mutableStateOf(false) }
    var checkFor by remember { mutableStateOf<MatingRecord?>(null) }
    var birthFor by remember { mutableStateOf<MatingRecord?>(null) }

    fun tagOf(x: Long?) = x?.let { byId[it] }?.let { "#${it.tagNumber} ${it.name}".trim() } ?: "—"

    Scaffold(topBar = {
        AppTopBar("#${a.tagNumber} ${a.name}", onBack, actions = {
            IconButton(onClick = { nav.navigate(Routes.animalForm(a.species, id = a.id)) }) { Icon(Icons.Default.Edit, tr("تعديل", "Edit")) }
            IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, tr("حذف", "Delete")) }
        })
    }) { pad ->
        Column(
            Modifier.padding(pad).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionCard(tr("الهوية الرقمية", "Digital identity")) {
                Row {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        InfoRow(tr("النوع", "Species"), tr(a.species.label()))
                        InfoRow(tr("السلالة", "Breed"), breeds.firstOrNull { it.id == a.breedId }?.let { if (lang == Lang.AR) it.nameAr else it.nameEn } ?: "—")
                        InfoRow(tr("الجنس", "Sex"), tr(a.sex.label()))
                        InfoRow(tr("تاريخ الميلاد", "Born"), a.birthDate?.fmtDate() ?: "—")
                        InfoRow(tr("العمر", "Age"), a.birthDate?.let { ageText(today - it, lang) } ?: "—")
                        InfoRow("RFID", a.rfid)
                        InfoRow(tr("الحظيرة", "Pen"), a.pen)
                    }
                    val qr = remember(a.id, a.tagNumber) { qrBitmap("AME-LS|${a.species}|${a.id}|${a.tagNumber}") }
                    Image(qr, contentDescription = "QR", modifier = Modifier.size(110.dp))
                }
            }
            SectionCard(tr("الحالة", "Status")) {
                Dropdown(tr("حالة الحيوان", "Animal status"), AnimalStatus.entries, a.status, { tr(it.label()) }, { vm.updateAnimal(a.copy(status = it)) })
                if (a.sex == Sex.FEMALE) InfoRow(tr("الحالة التناسلية", "Reproductive"), tr(a.reproStatus.label()))
                InfoRow(tr("الغرض", "Purpose"), tr(a.purpose.label()))
            }
            SectionCard(tr("القياسات", "Measurements")) {
                InfoRow(tr("الوزن الحالي", "Weight"), a.weightKg?.let { "${it.str()} kg" } ?: "—")
                InfoRow(tr("الوزن السابق", "Previous weight"), a.previousWeightKg?.let { "${it.str()} kg" } ?: "")
                InfoRow("BCS", a.bcs.str())
                InfoRow(tr("الارتفاع / الطول / محيط الصدر", "Height / length / girth"),
                    listOf(a.heightCm, a.lengthCm, a.chestGirthCm).joinToString(" / ") { it?.str() ?: "—" })
            }
            SectionCard(tr("النسب والوراثة", "Pedigree & genetics")) {
                val sire = a.sireId?.let { byId[it] }
                val dam = a.damId?.let { byId[it] }
                InfoRow(tr("الأب", "Sire"), tagOf(a.sireId))
                InfoRow(tr("  جد من الأب / جدة من الأب", "  Paternal GS / GD"), "${tagOf(sire?.sireId)} / ${tagOf(sire?.damId)}")
                InfoRow(tr("الأم", "Dam"), tagOf(a.damId))
                InfoRow(tr("  جد من الأم / جدة من الأم", "  Maternal GS / GD"), "${tagOf(dam?.sireId)} / ${tagOf(dam?.damId)}")
                InfoRow(tr("معامل زواج الأقارب F", "Inbreeding coefficient F"), inbreeding?.let { String.format(Locale.US, "%.2f%%", it * 100) } ?: "…")
                Text(
                    tr("الأسلاف المعروفون في 3 أجيال: $knownAnc من 14. النتيجة حد أدنى عند نقص السجل.",
                        "Known ancestors in 3 generations: $knownAnc of 14. Result is a lower bound when pedigree is incomplete."),
                    style = MaterialTheme.typography.bodySmall,
                )
                val kids = animals.filter { it.sireId == a.id || it.damId == a.id }
                InfoRow(tr("عدد النسل المسجل", "Recorded offspring"), kids.size.toString())
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { nav.navigate(Routes.observe(a.id)) }, Modifier.weight(1f)) { Text(tr("فحص / ملاحظة صحية", "Health check")) }
                if (a.sex == Sex.FEMALE) Button(onClick = { nav.navigate(Routes.mating(a.id)) }, Modifier.weight(1f)) { Text(tr("تسجيل تلقيح", "Record mating")) }
            }

            if (a.sex == Sex.FEMALE) {
                SectionCard(tr("سجل التلقيح والولادات", "Mating & birth record")) {
                    if (matings.isEmpty()) Text(tr("لا يوجد سجل", "No records"))
                    matings.forEach { m ->
                        HorizontalDivider()
                        Text("${m.date.fmtDate()} · ${tr(m.type.label())}", fontWeight = FontWeight.Bold)
                        InfoRow(tr("الذكر / القصبة", "Male / straw"), if (m.type == MatingType.AI) m.semenCode.ifBlank { "—" } else tagOf(m.maleId))
                        m.kinship?.let { InfoRow(tr("F المتوقع للمولود", "Expected offspring F"), String.format(Locale.US, "%.2f%%", it * 100)) }
                        InfoRow(tr("نتيجة الحمل", "Pregnancy"), tr(m.pregnancyResult.label()) + (m.checkMethod.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""))
                        if (m.birthDate == null && m.pregnancyResult != PregnancyResult.NEGATIVE) {
                            val w = Gestation.windowDays(a.species)
                            InfoRow(
                                tr("موعد الولادة التقديري", "Estimated due date"),
                                "${m.expectedBirth.fmtDate()} (±$w) · ${tr("بعد", "in")} ${m.expectedBirth - today} ${tr("يوم", "days")}",
                            )
                            Text(tr("تقدير فقط وليس موعداً مؤكداً", "Estimate only, not a confirmed date"), style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { checkFor = m }) { Text(tr("فحص الحمل", "Pregnancy check")) }
                                OutlinedButton(onClick = { birthFor = m }) { Text(tr("تسجيل ولادة", "Record birth")) }
                            }
                        }
                        m.birthDate?.let { bd ->
                            InfoRow(tr("الولادة", "Birth"), "${bd.fmtDate()} · ${tr("أحياء", "live")} ${m.liveBorn ?: 0} · ${tr("نافقة", "dead")} ${m.stillBorn ?: 0}" +
                                if (m.dystocia) " · ${tr("متعسرة", "dystocia")}" else "")
                            OutlinedButton(onClick = { nav.navigate(Routes.animalForm(a.species, dam = a.id, sire = m.maleId ?: -1)) }) {
                                Text(tr("إضافة مولود لهذه الولادة", "Add newborn from this birth"))
                            }
                        }
                    }
                }
            }

            SectionCard(tr("آخر الفحوص الصحية", "Recent health checks")) {
                if (observations.isEmpty()) Text(tr("لا يوجد", "None"))
                observations.take(5).forEach { o ->
                    val parts = listOfNotNull(
                        o.temperatureC?.let { "${it.str()}°C" },
                        o.respirationRate?.let { "${tr("تنفس", "resp")} $it" },
                        o.feedIntakeChangePct?.let { "${tr("علف", "feed")} ${it.str()}%" },
                        o.milkChangePct?.let { "${tr("حليب", "milk")} ${it.str()}%" },
                    )
                    Text("${java.time.Instant.ofEpochMilli(o.time).atZone(java.time.ZoneId.systemDefault()).toLocalDate()} · ${parts.joinToString(" · ")}")
                }
            }
            if (a.notes.isNotBlank()) SectionCard(tr("ملاحظات", "Notes")) { Text(a.notes) }
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(tr("حذف الحيوان؟", "Delete animal?")) },
        text = { Text(tr("سيُحذف الحيوان وسجلاته الصحية والتناسلية. للحيوانات المباعة أو النافقة يُفضّل تغيير الحالة بدل الحذف.",
            "The animal and its records will be deleted. For sold or dead animals, change the status instead.")) },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.deleteAnimal(a) { onBack() } }) { Text(tr("حذف", "Delete")) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(tr("إلغاء", "Cancel")) } },
    )

    checkFor?.let { m ->
        var result by remember { mutableStateOf(PregnancyResult.POSITIVE) }
        var method by remember { mutableStateOf("") }
        var fetuses by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { checkFor = null },
            title = { Text(tr("نتيجة فحص الحمل", "Pregnancy check result")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Dropdown(tr("النتيجة", "Result"), listOf(PregnancyResult.POSITIVE, PregnancyResult.NEGATIVE), result, { tr(it.label()) }, { result = it })
                    Field(tr("طريقة الفحص (سونار، جس، مخبري)", "Method (ultrasound, palpation, lab)"), method, { method = it })
                    NumField(tr("عدد الأجنة إن عُرف", "Fetus count if known"), fetuses, { fetuses = it }, integer = true)
                }
            },
            confirmButton = { TextButton(onClick = { vm.recordPregnancyCheck(a, m, result, method, fetuses.toIntOrNullN()); checkFor = null }) { Text(tr("حفظ", "Save")) } },
            dismissButton = { TextButton(onClick = { checkFor = null }) { Text(tr("إلغاء", "Cancel")) } },
        )
    }

    birthFor?.let { m ->
        var date by remember { mutableStateOf(todayEpoch().fmtDate()) }
        var live by remember { mutableStateOf("1") }
        var still by remember { mutableStateOf("0") }
        var dyst by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { birthFor = null },
            title = { Text(tr("تسجيل ولادة", "Record birth")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DateField(tr("تاريخ الولادة", "Birth date"), date, { date = it })
                    NumField(tr("مواليد أحياء", "Live born"), live, { live = it }, integer = true)
                    NumField(tr("مواليد نافقة", "Stillborn"), still, { still = it }, integer = true)
                    CheckRow(tr("ولادة متعسرة", "Difficult birth (dystocia)"), dyst) { dyst = it }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val d = parseDate(date) ?: return@TextButton
                    vm.recordBirth(a, m, d, live.toIntOrNullN() ?: 0, still.toIntOrNullN() ?: 0, dyst); birthFor = null
                }) { Text(tr("حفظ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { birthFor = null }) { Text(tr("إلغاء", "Cancel")) } },
        )
    }
}

fun ageText(days: Long, lang: Lang): String {
    val y = days / 365; val mo = (days % 365) / 30
    return if (lang == Lang.AR) when {
        y > 0 -> "$y سنة و $mo شهر"
        mo > 0 -> "$mo شهر"
        else -> "$days يوم"
    } else when {
        y > 0 -> "${y}y ${mo}m"
        mo > 0 -> "${mo} months"
        else -> "$days days"
    }
}

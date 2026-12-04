package com.ame.smartlivestock.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.ame.smartlivestock.data.*

enum class Lang { AR, EN }

/** Bilingual text. Used by UI and by engines so findings can be shown in either language. */
data class T(val ar: String, val en: String) {
    fun get(lang: Lang) = if (lang == Lang.AR) ar else en
}

val LocalLang = staticCompositionLocalOf { Lang.AR }

@Composable fun tr(t: T): String = t.get(LocalLang.current)
@Composable fun tr(ar: String, en: String): String = if (LocalLang.current == Lang.AR) ar else en

fun Species.label() = when (this) {
    Species.SHEEP -> T("الأغنام", "Sheep")
    Species.GOAT -> T("الماعز", "Goats")
    Species.CATTLE -> T("الأبقار", "Cattle")
    Species.CAMEL -> T("الجمال", "Camels")
}
fun Species.brand() = when (this) {
    Species.SHEEP -> "AME Sheep"; Species.GOAT -> "AME Goat"
    Species.CATTLE -> "AME Cattle"; Species.CAMEL -> "AME Camel"
}
fun Species.emoji() = when (this) {
    Species.SHEEP -> "🐑"; Species.GOAT -> "🐐"; Species.CATTLE -> "🐄"; Species.CAMEL -> "🐪"
}
fun Sex.label() = when (this) { Sex.MALE -> T("ذكر", "Male"); Sex.FEMALE -> T("أنثى", "Female") }
fun AnimalStatus.label() = when (this) {
    AnimalStatus.PRESENT -> T("موجود", "Present")
    AnimalStatus.ISOLATED -> T("معزول", "Isolated")
    AnimalStatus.SICK -> T("مريض", "Sick")
    AnimalStatus.SOLD -> T("مباع", "Sold")
    AnimalStatus.DEAD -> T("نافق", "Dead")
}
fun ReproStatus.label() = when (this) {
    ReproStatus.NONE -> T("غير محدد", "Not set")
    ReproStatus.OPEN -> T("فارغة", "Open")
    ReproStatus.MATED -> T("ملقحة", "Mated")
    ReproStatus.PREGNANT -> T("حامل", "Pregnant")
    ReproStatus.LACTATING -> T("مرضعة / حلوب", "Lactating")
    ReproStatus.DRY -> T("جافة", "Dry")
}
fun Purpose.label() = when (this) {
    Purpose.GENERAL -> T("عام", "General")
    Purpose.BREEDING -> T("تربية", "Breeding")
    Purpose.DAIRY -> T("حليب", "Dairy")
    Purpose.FATTENING -> T("تسمين", "Fattening")
}
fun MatingType.label() = when (this) {
    MatingType.NATURAL -> T("تزاوج طبيعي", "Natural mating")
    MatingType.AI -> T("تلقيح اصطناعي", "Artificial insemination")
}
fun PregnancyResult.label() = when (this) {
    PregnancyResult.PENDING -> T("بانتظار الفحص", "Pending check")
    PregnancyResult.POSITIVE -> T("حامل", "Pregnant")
    PregnancyResult.NEGATIVE -> T("غير حامل", "Not pregnant")
}
fun Severity.label() = when (this) {
    Severity.LOW -> T("منخفضة", "Low")
    Severity.MEDIUM -> T("متوسطة", "Medium")
    Severity.HIGH -> T("عالية", "High")
    Severity.CRITICAL -> T("حرجة", "Critical")
}
fun AlertState.label() = when (this) {
    AlertState.OPEN -> T("مفتوحة", "Open")
    AlertState.CORRECTED_PENDING_RECHECK -> T("صُححت - بانتظار إعادة الفحص", "Corrected – awaiting recheck")
    AlertState.RESOLVED -> T("محلولة بعد التحقق", "Resolved after verification")
}
fun ThemeMode.label() = when (this) {
    ThemeMode.SYSTEM -> T("حسب النظام", "System")
    ThemeMode.LIGHT -> T("نهاري", "Light")
    ThemeMode.DARK -> T("ليلي", "Dark")
}
fun alertLogLabel(code: String) = when (code) {
    "CREATED" -> T("أُنشئ التنبيه", "Alert created")
    "REPEATED" -> T("تكررت المشكلة في فحص جديد", "Problem seen again in a new check")
    "CORRECTED" -> T("ضغط المستخدم «تم التصحيح»", "User pressed “Corrected”")
    "RECHECK_RESOLVED" -> T("إعادة الفحص: لم تعد العلامات ظاهرة", "Recheck: signs no longer present")
    "RECHECK_PERSISTS" -> T("إعادة الفحص: المشكلة مستمرة", "Recheck: problem persists")
    "CONTINUED" -> T("استكمال العمل مع بقاء المشكلة مفتوحة", "Continued; problem left open")
    else -> T(code, code)
}

object FinanceCategories {
    val expense = listOf(
        "ANIMAL_PURCHASE" to T("شراء حيوانات", "Animal purchase"),
        "FEED" to T("أعلاف", "Feed"),
        "MEDICINE" to T("أدوية", "Medicine"),
        "VACCINE" to T("تحصينات", "Vaccines"),
        "LABOR" to T("عمالة", "Labor"),
        "ELECTRICITY" to T("كهرباء", "Electricity"),
        "WATER" to T("مياه", "Water"),
        "TRANSPORT" to T("نقل", "Transport"),
        "INSEMINATION" to T("تلقيح", "Insemination"),
        "EQUIPMENT" to T("معدات", "Equipment"),
        "MAINTENANCE" to T("صيانة", "Maintenance"),
        "OTHER_EXP" to T("مصاريف أخرى", "Other expense"),
    )
    val income = listOf(
        "ANIMAL_SALE" to T("بيع حيوانات", "Animal sales"),
        "MILK" to T("حليب ومنتجاته", "Milk & dairy"),
        "MEAT" to T("لحوم", "Meat"),
        "FIBER" to T("صوف / شعر / وبر", "Wool / hair / fiber"),
        "MANURE" to T("سماد عضوي", "Manure / compost"),
        "OTHER_INC" to T("إيرادات أخرى", "Other income"),
    )
    fun label(code: String) = (expense + income).firstOrNull { it.first == code }?.second ?: T(code, code)
    val currencies = listOf("ILS", "USD", "JOD", "EUR", "SAR", "AED", "EGP")
}

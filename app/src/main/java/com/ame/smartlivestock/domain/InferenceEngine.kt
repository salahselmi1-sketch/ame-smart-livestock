package com.ame.smartlivestock.domain

import com.ame.smartlivestock.data.*
import com.ame.smartlivestock.ui.T
import java.util.Locale

/**
 * Rule-based expert system (spec §23, §33). Every finding carries the evidence used,
 * alternative explanations, severity and a suggested, safe first action. It never
 * diagnoses, and never prescribes drugs or doses.
 */
data class Finding(
    val code: String,
    val severity: Severity,
    val title: T,
    val evidence: List<T>,
    val alternatives: List<T>,
    val action: T,
) {
    fun detail(): T = T(
        ar = "الأدلة: " + evidence.joinToString("، ") { it.ar } +
            (if (alternatives.isNotEmpty()) "\nاحتمالات بديلة: " + alternatives.joinToString("، ") { it.ar } else ""),
        en = "Evidence: " + evidence.joinToString(", ") { it.en } +
            (if (alternatives.isNotEmpty()) "\nAlternatives: " + alternatives.joinToString(", ") { it.en } else ""),
    )
}

object InferenceEngine {

    private fun f1(v: Double) = String.format(Locale.US, "%.1f", v)

    fun evaluate(
        species: Species,
        sex: Sex,
        cfg: SpeciesConfig,
        o: HealthObservation,
        failedMatingsLastYear: Int,
    ): List<Finding> {
        val out = mutableListOf<Finding>()
        val temp = o.temperatureC
        val resp = o.respirationRate
        val feed = o.feedIntakeChangePct
        val milk = o.milkChangePct
        val rum = o.ruminationChangePct

        val highTemp = temp != null && temp > cfg.tempUpperC
        val fastResp = resp != null && resp > cfg.respUpper
        val feedDrop = feed != null && feed <= -10
        val milkDrop = milk != null && milk <= -10
        val hotEnv = o.ambientTempC != null && o.ambientTempC >= 30

        // 1) Heat stress: high temp + fast breathing + drop in feed or milk.
        if (highTemp && fastResp && (feedDrop || milkDrop)) {
            val ev = mutableListOf(
                T("حرارة الجسم ${f1(temp!!)}°م > ${f1(cfg.tempUpperC)}", "Body temp ${f1(temp)}°C > ${f1(cfg.tempUpperC)}"),
                T("التنفس $resp/دقيقة > ${cfg.respUpper}", "Respiration $resp/min > ${cfg.respUpper}"),
            )
            if (feedDrop) ev += T("انخفاض العلف ${f1(feed!!)}%", "Feed intake ${f1(feed)}%")
            if (milkDrop) ev += T("انخفاض الحليب ${f1(milk!!)}%", "Milk ${f1(milk)}%")
            if (hotEnv) ev += T("حرارة الجو ${f1(o.ambientTempC!!)}°م", "Ambient ${f1(o.ambientTempC)}°C")
            out += Finding(
                "HEAT_STRESS",
                if (temp > cfg.tempUpperC + 1.0) Severity.CRITICAL else Severity.HIGH,
                T("احتمال إجهاد حراري", "Possible heat stress"),
                ev,
                listOf(T("حمى بسبب عدوى", "Infection-related fever"), T("ألم أو إجهاد آخر", "Pain or other stress")),
                T(
                    "انقل الحيوان إلى الظل، وفّر ماءً بارداً نظيفاً، حسّن التهوية، وتجنب نقله أو إجهاده. إذا لم تنخفض الحرارة أو ظهر خمول شديد اطلب الطبيب البيطري فوراً.",
                    "Move to shade, give clean cool water, improve ventilation, avoid handling. If temperature does not fall or the animal is very dull, call a vet immediately.",
                ),
            )
        } else if (highTemp) {
            // 2) Fever without the heat-stress pattern.
            out += Finding(
                "FEVER",
                if (temp!! > cfg.tempUpperC + 1.0) Severity.HIGH else Severity.MEDIUM,
                T("ارتفاع حرارة الجسم", "Raised body temperature"),
                listOf(T("الحرارة ${f1(temp)}°م > ${f1(cfg.tempUpperC)}", "Temp ${f1(temp)}°C > ${f1(cfg.tempUpperC)}")),
                listOf(T("عدوى", "Infection"), T("إجهاد حراري مبكر", "Early heat stress"), T("خطأ في القياس", "Measurement error")),
                T(
                    "أعد القياس بعد الراحة، اعزل الحيوان مؤقتاً، وراقب الشهية والتنفس. استشر الطبيب البيطري قبل أي علاج.",
                    "Re-measure after rest, isolate temporarily, watch appetite and breathing. Consult a vet before any treatment.",
                ),
            )
        }

        // 3) Low temperature.
        if (temp != null && temp < cfg.tempLowerC) {
            out += Finding(
                "LOW_TEMP",
                Severity.HIGH,
                T("انخفاض حرارة الجسم", "Low body temperature"),
                listOf(T("الحرارة ${f1(temp)}°م < ${f1(cfg.tempLowerC)}", "Temp ${f1(temp)}°C < ${f1(cfg.tempLowerC)}")),
                listOf(T("صدمة أو جفاف", "Shock or dehydration"), T("نقص كالسيوم", "Hypocalcaemia"), T("خطأ في القياس", "Measurement error")),
                T("أعد القياس فوراً، وفّر الدفء، واطلب الطبيب البيطري بصورة عاجلة.", "Re-measure now, keep warm, and call a vet urgently."),
            )
        }

        // 4) Bloat — urgent.
        if (o.bloating) {
            out += Finding(
                "BLOAT",
                Severity.CRITICAL,
                T("انتفاخ ظاهر", "Visible bloat"),
                listOf(T("سجّل المستخدم انتفاخاً", "User recorded bloating")),
                listOf(T("انتفاخ رغوي أو غازي", "Frothy or free-gas bloat"), T("انسداد المريء", "Choke")),
                T(
                    "أوقف العلف فوراً، أبقِ الحيوان واقفاً ومتحركاً، واطلب الطبيب البيطري بصورة عاجلة؛ الانتفاخ قد يكون قاتلاً خلال وقت قصير.",
                    "Stop feed now, keep the animal standing and walking, and call a vet urgently — bloat can kill quickly.",
                ),
            )
        }

        // 5) Digestive disturbance.
        val rumDrop = rum != null && rum <= -20
        val digestiveSigns = listOf(rumDrop, o.appetiteLoss, o.abnormalStool).count { it }
        if (digestiveSigns >= 2 && (rumDrop || o.appetiteLoss)) {
            val ev = mutableListOf<T>()
            if (rumDrop) ev += T("انخفاض الاجترار ${f1(rum!!)}%", "Rumination ${f1(rum)}%")
            if (o.appetiteLoss) ev += T("فقدان الشهية", "Appetite loss")
            if (o.abnormalStool) ev += T("تغير البراز", "Abnormal stool")
            out += Finding(
                "DIGESTIVE",
                if (digestiveSigns == 3) Severity.HIGH else Severity.MEDIUM,
                T("احتمال اضطراب هضمي", "Possible digestive disorder"),
                ev,
                listOf(
                    T("حموضة الكرش", "Rumen acidosis"), T("نقص الألياف", "Low fibre"),
                    T("تغيير مفاجئ في العليقة", "Sudden ration change"), T("تسمم غذائي", "Feed toxicity"),
                    T("طفيليات", "Parasites"),
                ),
                T(
                    "راجع آخر تغيير في العليقة، تأكد من توفر العلف الخشن والماء، وقلل المركزات مؤقتاً. استشر الطبيب البيطري إذا استمرت العلامات أكثر من 24 ساعة أو ظهر انتفاخ.",
                    "Review recent ration changes, ensure roughage and water, cut concentrates temporarily. See a vet if signs last >24 h or bloat appears.",
                ),
            )
        }

        // 6) Mastitis suspicion.
        if (sex == Sex.FEMALE && o.udderSwelling && milk != null && milk <= -15) {
            out += Finding(
                "MASTITIS",
                Severity.HIGH,
                T("يستدعي تقييم احتمال التهاب الضرع", "Needs assessment for possible mastitis"),
                listOf(T("تورم الضرع", "Udder swelling"), T("انخفاض الحليب ${f1(milk)}%", "Milk ${f1(milk)}%")),
                listOf(T("وذمة الضرع بعد الولادة", "Post-partum udder oedema"), T("إصابة أو كدمة", "Injury")),
                T(
                    "افحص الحليب (اختبار CMT إن توفر)، احلب هذا الربع منفصلاً ولا تخلط حليبه، اطلب الطبيب البيطري لأخذ عينة وتحديد العلاج.",
                    "Check milk (CMT if available), milk the quarter separately and don't mix its milk; ask a vet to sample and decide treatment.",
                ),
            )
        }

        // 7) Lameness.
        if (o.lameness) {
            out += Finding(
                "LAMENESS",
                Severity.MEDIUM,
                T("عرج", "Lameness"),
                listOf(T("سجّل المستخدم عرجاً", "User recorded lameness")),
                listOf(T("أمراض الحوافر", "Hoof disease"), T("إصابة", "Injury"), T("التهاب مفاصل", "Joint infection")),
                T("افحص الحافر ونظّف المكان، وافصل الحيوان على أرضية جافة. استشر البيطري إذا استمر العرج.", "Inspect and clean the hoof, keep on dry ground. See a vet if lameness persists."),
            )
        }

        // 8) Repeat breeder.
        if (sex == Sex.FEMALE && failedMatingsLastYear >= 3) {
            out += Finding(
                "REPEAT_BREEDER",
                Severity.MEDIUM,
                T("تكرار فشل التلقيح", "Repeated failed matings"),
                listOf(T("$failedMatingsLastYear نتائج سلبية خلال سنة", "$failedMatingsLastYear negative results in a year")),
                listOf(
                    T("سوء التغذية أو حالة الجسم", "Nutrition / body condition"), T("توقيت التلقيح", "Insemination timing"),
                    T("خصوبة الذكر أو جودة السائل المنوي", "Male fertility / semen quality"), T("التهاب رحم أو مشكلة تناسلية", "Uterine or reproductive problem"),
                ),
                T("راجع التغذية وحالة الجسم وتوقيت التلقيح وخصوبة الذكر، واطلب فحصاً تناسلياً بيطرياً.", "Review nutrition, BCS, timing and male fertility; request a veterinary reproductive exam."),
            )
        }
        return out
    }
}

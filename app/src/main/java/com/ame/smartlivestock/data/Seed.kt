package com.ame.smartlivestock.data

/**
 * Initial reference data. Only names, broad origin and the "local type" flag are seeded;
 * weights, milk yields etc. are left for the owner to enter from documented references,
 * so the app never ships invented scientific figures.
 */
object Seed {

    /** Initial gestation lengths from the spec (§5), owner-editable. Temperature/respiration
     *  limits are rough starting points for alerts only and must be reviewed by a vet. */
    val defaultConfigs = listOf(
        SpeciesConfig(Species.SHEEP, gestationDays = 147, tempUpperC = 39.9, tempLowerC = 38.0, respUpper = 40),
        SpeciesConfig(Species.GOAT, gestationDays = 150, tempUpperC = 40.0, tempLowerC = 38.0, respUpper = 40),
        SpeciesConfig(Species.CATTLE, gestationDays = 283, tempUpperC = 39.3, tempLowerC = 37.8, respUpper = 60),
        // Camels show wide daily body-temperature swings (adaptive heterothermy), hence the wide band.
        SpeciesConfig(Species.CAMEL, gestationDays = 390, tempUpperC = 40.0, tempLowerC = 34.5, respUpper = 20),
    )

    private fun b(s: Species, ar: String, en: String, oAr: String = "", oEn: String = "", local: Boolean = false) =
        Breed(species = s, nameAr = ar, nameEn = en, originAr = oAr, originEn = oEn, isLocalType = local)

    val breeds: List<Breed> = listOf(
        // Sheep
        b(Species.SHEEP, "العواسي", "Awassi", "الشرق الأوسط", "Middle East"),
        b(Species.SHEEP, "النعيمي", "Naemi", "شبه الجزيرة العربية", "Arabian Peninsula"),
        b(Species.SHEEP, "النجدي", "Najdi", "نجد - السعودية", "Najd, Saudi Arabia"),
        b(Species.SHEEP, "الحري", "Harri", "السعودية", "Saudi Arabia"),
        b(Species.SHEEP, "السواكني", "Sawakni", "السودان", "Sudan"),
        b(Species.SHEEP, "البرقي", "Barki", "مصر وليبيا", "Egypt / Libya"),
        b(Species.SHEEP, "الرحماني", "Rahmani", "مصر", "Egypt"),
        b(Species.SHEEP, "الأوسيمي", "Ossimi", "مصر", "Egypt"),
        b(Species.SHEEP, "العساف", "Assaf", "سلالة مركبة (عواسي × فريزيان الشرقي)", "Composite (Awassi × East Friesian)"),
        b(Species.SHEEP, "الميرينو", "Merino", "إسبانيا", "Spain"),
        b(Species.SHEEP, "الدوربر", "Dorper", "جنوب أفريقيا", "South Africa"),
        b(Species.SHEEP, "السافولك", "Suffolk", "إنجلترا", "England"),
        b(Species.SHEEP, "التكسيلي", "Texel", "هولندا", "Netherlands"),
        b(Species.SHEEP, "بلدي / هجين", "Local / crossbred", local = true),
        // Goats
        b(Species.GOAT, "الشامي (الدمشقي)", "Shami (Damascus)", "سوريا ولبنان", "Syria / Lebanon"),
        b(Species.GOAT, "البور", "Boer", "جنوب أفريقيا", "South Africa"),
        b(Species.GOAT, "السانين", "Saanen", "سويسرا", "Switzerland"),
        b(Species.GOAT, "الألبين", "Alpine", "جبال الألب - فرنسا", "French Alps"),
        b(Species.GOAT, "التوجنبرج", "Toggenburg", "سويسرا", "Switzerland"),
        b(Species.GOAT, "النوبي", "Nubian", "شمال شرق أفريقيا", "North-East Africa"),
        b(Species.GOAT, "الأنجلونوبي", "Anglo-Nubian", "إنجلترا", "England"),
        b(Species.GOAT, "الأنغورا", "Angora", "تركيا", "Turkey"),
        b(Species.GOAT, "الماعز الجبلي", "Mountain goat (local)", local = true),
        b(Species.GOAT, "بلدي / هجين", "Local / crossbred", local = true),
        // Cattle
        b(Species.CATTLE, "الهولشتاين", "Holstein", "هولندا وألمانيا", "Netherlands / Germany"),
        b(Species.CATTLE, "الفريزيان", "Friesian", "هولندا", "Netherlands"),
        b(Species.CATTLE, "الجيرسي", "Jersey", "جزيرة جيرسي", "Jersey (Channel Islands)"),
        b(Species.CATTLE, "السويسري البني", "Brown Swiss", "سويسرا", "Switzerland"),
        b(Species.CATTLE, "السيمنتال", "Simmental", "سويسرا", "Switzerland"),
        b(Species.CATTLE, "المونتبليارد", "Montbéliarde", "فرنسا", "France"),
        b(Species.CATTLE, "الأنجوس", "Angus", "اسكتلندا", "Scotland"),
        b(Species.CATTLE, "الهيرفورد", "Hereford", "إنجلترا", "England"),
        b(Species.CATTLE, "الشاروليه", "Charolais", "فرنسا", "France"),
        b(Species.CATTLE, "الليموزين", "Limousin", "فرنسا", "France"),
        b(Species.CATTLE, "البراهمان", "Brahman", "الولايات المتحدة (أصول زيبو)", "USA (zebu origin)"),
        b(Species.CATTLE, "بلدي / هجين", "Local / crossbred", local = true),
        // Camels — Arabian names are mostly colour/ecotype groups, flagged as local types.
        b(Species.CAMEL, "المجاهيم", "Majaheem", "شبه الجزيرة العربية", "Arabian Peninsula", local = true),
        b(Species.CAMEL, "المغاتير", "Maghateer", "شبه الجزيرة العربية", "Arabian Peninsula", local = true),
        b(Species.CAMEL, "الوضح", "Wadah", "شبه الجزيرة العربية", "Arabian Peninsula", local = true),
        b(Species.CAMEL, "الشعل", "Shoal", "شبه الجزيرة العربية", "Arabian Peninsula", local = true),
        b(Species.CAMEL, "الصفر", "Sofor", "شبه الجزيرة العربية", "Arabian Peninsula", local = true),
        b(Species.CAMEL, "الحمر", "Homor", "شبه الجزيرة العربية", "Arabian Peninsula", local = true),
        b(Species.CAMEL, "جمل عربي وحيد السنام", "Dromedary (one-humped)", "الشرق الأوسط وأفريقيا", "Middle East / Africa"),
        b(Species.CAMEL, "جمل ثنائي السنام", "Bactrian (two-humped)", "آسيا الوسطى", "Central Asia"),
        b(Species.CAMEL, "أنماط محلية أخرى", "Other local types", local = true),
    )

    suspend fun ensure(db: AppDatabase) {
        if (db.breedDao().count() == 0) db.breedDao().insertAll(breeds)
        defaultConfigs.forEach { if (db.configDao().get(it.species) == null) db.configDao().upsert(it) }
    }
}

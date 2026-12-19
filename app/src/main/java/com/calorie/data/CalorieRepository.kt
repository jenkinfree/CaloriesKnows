package com.calorie.data

import android.content.Context
import com.calorie.widget.CalorieWidgetProvider
import org.json.JSONArray
import org.json.JSONObject

/**
 * 基于 SharedPreferences + JSON 的本地存储：用户资料、饮食记录与自定义食物。
 */
class CalorieRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ---------------- 用户资料 ----------------

    fun loadProfile(): UserProfile {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return UserProfile()
        return runCatching { parseProfile(JSONObject(raw)) }.getOrDefault(UserProfile())
    }

    fun saveProfile(profile: UserProfile) {
        val json = JSONObject().apply {
            put("gender", profile.gender.name)
            put("age", profile.age)
            put("heightCm", profile.heightCm)
            put("weightKg", profile.weightKg.toDouble())
            profile.targetWeightKg?.let { put("targetWeightKg", it.toDouble()) }
            put("activityLevel", profile.activityLevel.name)
            put("goal", profile.goal.name)
            profile.customTargetKcal?.let { put("customTargetKcal", it) }
            put("macroPreset", profile.macroPreset.name)
            put("customProteinPct", profile.customProteinPct)
            put("customCarbsPct", profile.customCarbsPct)
            put("customFatPct", profile.customFatPct)
        }
        prefs.edit().putString(KEY_PROFILE, json.toString()).apply()
        CalorieWidgetProvider.refresh(appContext)
    }

    private fun parseProfile(json: JSONObject): UserProfile {
        val gender = runCatching { Gender.valueOf(json.optString("gender", Gender.MALE.name)) }
            .getOrDefault(Gender.MALE)
        val activity = runCatching {
            ActivityLevel.valueOf(json.optString("activityLevel", ActivityLevel.LIGHT.name))
        }.getOrDefault(ActivityLevel.LIGHT)
        val goal = runCatching { Goal.valueOf(json.optString("goal", Goal.KEEP.name)) }
            .getOrDefault(Goal.KEEP)
        val macroPreset = runCatching {
            MacroPreset.valueOf(json.optString("macroPreset", MacroPreset.BALANCED.name))
        }.getOrDefault(MacroPreset.BALANCED)
        val customProtein = json.optInt("customProteinPct", 25).coerceIn(5, 80)
        val customCarbs = json.optInt("customCarbsPct", 50).coerceIn(5, 80)
        val customFat = json.optInt("customFatPct", 25).coerceIn(5, 80)
        // 自定义比例之和必须为 100，否则回落为默认的 25 / 50 / 25
        val customValid = customProtein + customCarbs + customFat == 100
        return UserProfile(
            gender = gender,
            age = json.optInt("age", 28).coerceIn(10, 120),
            heightCm = json.optInt("heightCm", 172).coerceIn(100, 250),
            weightKg = json.optDouble("weightKg", 65.0).toFloat().coerceIn(25f, 300f),
            targetWeightKg = if (json.has("targetWeightKg")) {
                json.optDouble("targetWeightKg", 0.0).toFloat().coerceIn(25f, 300f)
            } else {
                null
            },
            activityLevel = activity,
            goal = goal,
            customTargetKcal = if (json.has("customTargetKcal")) {
                json.optInt("customTargetKcal").coerceIn(800, 6000)
            } else {
                null
            },
            macroPreset = macroPreset,
            customProteinPct = if (customValid) customProtein else 25,
            customCarbsPct = if (customValid) customCarbs else 50,
            customFatPct = if (customValid) customFat else 25
        )
    }

    // ---------------- 首次使用引导 ----------------

    /** 尚无已保存的个人资料且未关闭引导时，在今日页提示完善资料 */
    fun shouldShowProfileOnboarding(): Boolean =
        !prefs.getBoolean(KEY_ONBOARDING_DISMISSED, false) && !prefs.contains(KEY_PROFILE)

    fun dismissProfileOnboarding() {
        prefs.edit().putBoolean(KEY_ONBOARDING_DISMISSED, true).apply()
    }

    // ---------------- 饮食记录 ----------------

    fun loadEntries(): List<FoodEntry> {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        return runCatching { parseEntries(raw).take(MAX_ENTRIES) }.getOrDefault(emptyList())
    }

    fun saveEntries(entries: List<FoodEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("date", entry.date)
                    put("meal", entry.meal.name)
                    put("foodName", entry.foodName)
                    put("emoji", entry.emoji)
                    put("grams", entry.grams.toDouble())
                    put("kcal", entry.kcal)
                    put("protein", entry.protein.toDouble())
                    put("carbs", entry.carbs.toDouble())
                    put("fat", entry.fat.toDouble())
                    put("timestamp", entry.timestamp)
                }
            )
        }
        prefs.edit().putString(KEY_ENTRIES, array.toString()).apply()
        CalorieWidgetProvider.refresh(appContext)
    }

    private fun parseEntries(raw: String): List<FoodEntry> {
        val array = JSONArray(raw)
        val result = mutableListOf<FoodEntry>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val meal = runCatching { MealType.valueOf(obj.optString("meal", MealType.SNACK.name)) }
                .getOrDefault(MealType.SNACK)
            result += FoodEntry(
                id = obj.optString("id"),
                date = obj.optString("date"),
                meal = meal,
                foodName = obj.optString("foodName"),
                emoji = obj.optString("emoji", "🍽️"),
                grams = obj.optDouble("grams", 100.0).toFloat(),
                kcal = obj.optInt("kcal"),
                protein = obj.optDouble("protein", 0.0).toFloat(),
                carbs = obj.optDouble("carbs", 0.0).toFloat(),
                fat = obj.optDouble("fat", 0.0).toFloat(),
                timestamp = obj.optLong("timestamp")
            )
        }
        return result
    }

    // ---------------- 自定义食物 ----------------

    fun loadCustomFoods(): List<FoodItem> {
        val raw = prefs.getString(KEY_CUSTOM_FOODS, null) ?: return emptyList()
        return runCatching { parseCustomFoods(raw) }.getOrDefault(emptyList())
    }

    fun saveCustomFoods(foods: List<FoodItem>) {
        val array = JSONArray()
        foods.forEach { food ->
            array.put(
                JSONObject().apply {
                    put("id", food.id)
                    put("name", food.name)
                    put("category", food.category)
                    put("emoji", food.emoji)
                    put("kcalPer100g", food.kcalPer100g)
                    put("proteinPer100g", food.proteinPer100g.toDouble())
                    put("carbsPer100g", food.carbsPer100g.toDouble())
                    put("fatPer100g", food.fatPer100g.toDouble())
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_FOODS, array.toString()).apply()
    }

    private fun parseCustomFoods(raw: String): List<FoodItem> {
        val array = JSONArray(raw)
        val result = mutableListOf<FoodItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            result += FoodItem(
                id = obj.optString("id"),
                name = obj.optString("name"),
                category = FoodDatabase.CATEGORY_CUSTOM,
                emoji = obj.optString("emoji", "🍽️"),
                kcalPer100g = obj.optInt("kcalPer100g"),
                proteinPer100g = obj.optDouble("proteinPer100g", 0.0).toFloat(),
                carbsPer100g = obj.optDouble("carbsPer100g", 0.0).toFloat(),
                fatPer100g = obj.optDouble("fatPer100g", 0.0).toFloat(),
                isCustom = true
            )
        }
        return result
    }

    // ---------------- 饮水记录 ----------------

    fun loadWater(): Map<String, Int> {
        val raw = prefs.getString(KEY_WATER, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Int>()
            obj.keys().forEach { key ->
                val value = obj.optInt(key)
                if (value > 0) result[key] = value
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveWater(water: Map<String, Int>) {
        val obj = JSONObject()
        water.forEach { (date, ml) -> if (ml > 0) obj.put(date, ml) }
        prefs.edit().putString(KEY_WATER, obj.toString()).apply()
    }

    // ---------------- 体重记录 ----------------

    fun loadWeights(): List<WeightRecord> {
        val raw = prefs.getString(KEY_WEIGHTS, null) ?: return emptyList()
        return runCatching { parseWeights(raw) }.getOrDefault(emptyList())
    }

    fun saveWeights(records: List<WeightRecord>) {
        val array = JSONArray()
        records.forEach { record ->
            array.put(
                JSONObject().apply {
                    put("date", record.date)
                    put("weightKg", record.weightKg.toDouble())
                }
            )
        }
        prefs.edit().putString(KEY_WEIGHTS, array.toString()).apply()
    }

    private fun parseWeights(raw: String): List<WeightRecord> {
        val array = JSONArray(raw)
        val result = mutableListOf<WeightRecord>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val date = obj.optString("date")
            if (date.isBlank()) continue
            result += WeightRecord(
                date = date,
                weightKg = obj.optDouble("weightKg", 0.0).toFloat()
            )
        }
        return result.sortedBy { it.date }
    }

    // ---------------- 收藏食物 ----------------

    fun loadFavorites(): List<String> {
        val raw = prefs.getString(KEY_FAVORITES, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                array.optString(index).takeIf { it.isNotBlank() }
            }.distinct()
        }.getOrDefault(emptyList())
    }

    fun saveFavorites(ids: List<String>) {
        prefs.edit().putString(KEY_FAVORITES, JSONArray(ids).toString()).apply()
    }

    // ---------------- 组合食物 ----------------

    fun loadCombos(): List<FoodCombo> {
        val raw = prefs.getString(KEY_COMBOS, null) ?: return emptyList()
        return runCatching { parseCombos(raw) }.getOrDefault(emptyList())
    }

    fun saveCombos(combos: List<FoodCombo>) {
        val array = JSONArray()
        combos.forEach { combo ->
            val items = JSONArray()
            combo.items.forEach { item ->
                items.put(
                    JSONObject().apply {
                        put("foodName", item.foodName)
                        put("emoji", item.emoji)
                        put("grams", item.grams.toDouble())
                        put("kcalPer100g", item.kcalPer100g)
                        put("proteinPer100g", item.proteinPer100g.toDouble())
                        put("carbsPer100g", item.carbsPer100g.toDouble())
                        put("fatPer100g", item.fatPer100g.toDouble())
                    }
                )
            }
            array.put(
                JSONObject().apply {
                    put("id", combo.id)
                    put("name", combo.name)
                    put("emoji", combo.emoji)
                    put("items", items)
                }
            )
        }
        prefs.edit().putString(KEY_COMBOS, array.toString()).apply()
    }

    private fun parseCombos(raw: String): List<FoodCombo> {
        val array = JSONArray(raw)
        val result = mutableListOf<FoodCombo>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            val name = obj.optString("name")
            if (id.isBlank() || name.isBlank()) continue
            val itemsArray = obj.optJSONArray("items") ?: JSONArray()
            val items = mutableListOf<ComboItem>()
            for (j in 0 until itemsArray.length()) {
                val itemObj = itemsArray.optJSONObject(j) ?: continue
                val foodName = itemObj.optString("foodName")
                if (foodName.isBlank()) continue
                items += ComboItem(
                    foodName = foodName,
                    emoji = itemObj.optString("emoji", "🍽️"),
                    grams = itemObj.optDouble("grams", 100.0).toFloat().coerceAtLeast(1f),
                    kcalPer100g = itemObj.optInt("kcalPer100g"),
                    proteinPer100g = itemObj.optDouble("proteinPer100g", 0.0).toFloat(),
                    carbsPer100g = itemObj.optDouble("carbsPer100g", 0.0).toFloat(),
                    fatPer100g = itemObj.optDouble("fatPer100g", 0.0).toFloat()
                )
            }
            if (items.isEmpty()) continue
            result += FoodCombo(
                id = id,
                name = name,
                emoji = obj.optString("emoji", "🍱"),
                items = items
            )
        }
        return result
    }

    // ---------------- 运动记录 ----------------

    fun loadExercises(): List<ExerciseEntry> {
        val raw = prefs.getString(KEY_EXERCISES, null) ?: return emptyList()
        return runCatching { parseExercises(raw) }.getOrDefault(emptyList())
    }

    fun saveExercises(entries: List<ExerciseEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("date", entry.date)
                    put("name", entry.name)
                    put("emoji", entry.emoji)
                    put("minutes", entry.minutes)
                    put("kcal", entry.kcal)
                    put("timestamp", entry.timestamp)
                }
            )
        }
        prefs.edit().putString(KEY_EXERCISES, array.toString()).apply()
        CalorieWidgetProvider.refresh(appContext)
    }

    private fun parseExercises(raw: String): List<ExerciseEntry> {
        val array = JSONArray(raw)
        val result = mutableListOf<ExerciseEntry>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val date = obj.optString("date")
            val name = obj.optString("name")
            if (date.isBlank() || name.isBlank()) continue
            result += ExerciseEntry(
                id = obj.optString("id").ifBlank { "ex-$i" },
                date = date,
                name = name,
                emoji = obj.optString("emoji", "🏃"),
                minutes = obj.optInt("minutes", 1).coerceAtLeast(1),
                kcal = obj.optInt("kcal").coerceAtLeast(0),
                timestamp = obj.optLong("timestamp")
            )
        }
        return result.sortedByDescending { it.timestamp }
    }

    // ---------------- 自定义运动项目 ----------------

    fun loadCustomExercises(): List<ExerciseItem> {
        val raw = prefs.getString(KEY_CUSTOM_EXERCISES, null) ?: return emptyList()
        return runCatching { parseCustomExercises(raw) }.getOrDefault(emptyList())
    }

    fun saveCustomExercises(items: List<ExerciseItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("emoji", item.emoji)
                    put("met", item.met.toDouble())
                    put("category", item.category)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_EXERCISES, array.toString()).apply()
    }

    private fun parseCustomExercises(raw: String): List<ExerciseItem> {
        val array = JSONArray(raw)
        val result = mutableListOf<ExerciseItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.optString("name")
            if (name.isBlank()) continue
            result += ExerciseItem(
                id = obj.optString("id").ifBlank { "ex-custom-$i" },
                name = name,
                emoji = obj.optString("emoji", "💪"),
                met = obj.optDouble("met", 6.0).toFloat().coerceIn(1f, 20f),
                isCustom = true,
                category = obj.optString("category", "自定义").ifBlank { "自定义" }
            )
        }
        return result
    }

    // ---------------- 提醒设置 ----------------

    fun loadReminderSettings(): ReminderSettings {
        val raw = prefs.getString(KEY_REMINDERS, null) ?: return ReminderSettings()
        return runCatching {
            val obj = JSONObject(raw)
            ReminderSettings(
                mealEnabled = obj.optBoolean("mealEnabled", false),
                breakfastTime = obj.optString("breakfastTime", "08:00"),
                lunchTime = obj.optString("lunchTime", "12:00"),
                dinnerTime = obj.optString("dinnerTime", "18:30"),
                waterEnabled = obj.optBoolean("waterEnabled", false),
                waterStartTime = obj.optString("waterStartTime", "09:00"),
                waterIntervalHours = obj.optInt("waterIntervalHours", 2).coerceIn(1, 3)
            )
        }.getOrDefault(ReminderSettings())
    }

    fun saveReminderSettings(settings: ReminderSettings) {
        val json = JSONObject().apply {
            put("mealEnabled", settings.mealEnabled)
            put("breakfastTime", settings.breakfastTime)
            put("lunchTime", settings.lunchTime)
            put("dinnerTime", settings.dinnerTime)
            put("waterEnabled", settings.waterEnabled)
            put("waterStartTime", settings.waterStartTime)
            put("waterIntervalHours", settings.waterIntervalHours)
        }
        prefs.edit().putString(KEY_REMINDERS, json.toString()).apply()
    }

    // ---------------- 轻断食 ----------------

    fun loadFasting(): FastingState {
        val raw = prefs.getString(KEY_FASTING, null) ?: return FastingState()
        return runCatching {
            val obj = JSONObject(raw)
            val historyArray = obj.optJSONArray("history") ?: JSONArray()
            val history = mutableListOf<FastingRecord>()
            for (i in 0 until historyArray.length()) {
                val item = historyArray.optJSONObject(i) ?: continue
                val plan = normalizeFastingPlanHours(item.optInt("planHours", 16))
                val startAt = item.optLong("startAt", 0L)
                val endAt = item.optLong("endAt", 0L)
                if (startAt <= 0L || endAt <= startAt) continue
                history += FastingRecord(plan, startAt, endAt)
            }
            FastingState(
                planHours = normalizeFastingPlanHours(obj.optInt("planHours", 16)),
                activeStartAt = obj.optLong("activeStartAt", 0L).takeIf { it > 0L },
                history = history.sortedByDescending { it.startAt }
            )
        }.getOrDefault(FastingState())
    }

    fun saveFasting(state: FastingState) {
        val historyArray = JSONArray()
        state.history.forEach { record ->
            historyArray.put(
                JSONObject().apply {
                    put("planHours", record.planHours)
                    put("startAt", record.startAt)
                    put("endAt", record.endAt)
                }
            )
        }
        val json = JSONObject().apply {
            put("planHours", state.planHours)
            state.activeStartAt?.let { put("activeStartAt", it) }
            put("history", historyArray)
        }
        prefs.edit().putString(KEY_FASTING, json.toString()).apply()
    }

    // ---------------- 身体围度与体脂 ----------------

    fun loadBodyRecords(): List<BodyRecord> {
        val raw = prefs.getString(KEY_BODY_RECORDS, null) ?: return emptyList()
        return runCatching { parseBodyRecords(raw) }.getOrDefault(emptyList())
    }

    fun saveBodyRecords(records: List<BodyRecord>) {
        val array = JSONArray()
        records.forEach { record ->
            array.put(
                JSONObject().apply {
                    put("date", record.date)
                    record.bodyFatPct?.let { put("bodyFatPct", it.toDouble()) }
                    record.waistCm?.let { put("waistCm", it.toDouble()) }
                    record.hipCm?.let { put("hipCm", it.toDouble()) }
                    record.chestCm?.let { put("chestCm", it.toDouble()) }
                }
            )
        }
        prefs.edit().putString(KEY_BODY_RECORDS, array.toString()).apply()
    }

    private fun parseBodyRecords(raw: String): List<BodyRecord> {
        val array = JSONArray(raw)
        val result = mutableListOf<BodyRecord>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val date = obj.optString("date")
            if (date.isBlank()) continue
            result += BodyRecord(
                date = date,
                bodyFatPct = obj.optFloatValue("bodyFatPct", 3f, 70f),
                waistCm = obj.optFloatValue("waistCm", 30f, 200f),
                hipCm = obj.optFloatValue("hipCm", 30f, 200f),
                chestCm = obj.optFloatValue("chestCm", 30f, 200f)
            )
        }
        return result.sortedBy { it.date }
    }

    private fun JSONObject.optFloatValue(key: String, min: Float, max: Float): Float? {
        if (!has(key) || isNull(key)) return null
        val value = optDouble(key, Double.NaN)
        if (value.isNaN()) return null
        return value.toFloat().coerceIn(min, max)
    }

    // ---------------- 备份与恢复 ----------------

    /** 导出全部本地数据为 JSON 文本 */
    fun exportBackup(): String {
        val data = JSONObject()
        prefs.all.forEach { (key, value) ->
            if (value is String) {
                runCatching {
                    val trimmed = value.trimStart()
                    data.put(
                        key,
                        if (trimmed.startsWith("[")) JSONArray(value) else JSONObject(value)
                    )
                }
            }
        }
        return JSONObject().apply {
            put("app", BACKUP_APP)
            put("version", BACKUP_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("data", data)
        }.toString(2)
    }

    /** 用备份文本覆盖本地全部数据，格式不合法时返回 false */
    fun restoreBackup(json: String): Boolean {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return false
        if (root.optString("app") != BACKUP_APP) return false
        val obj = root.optJSONObject("data") ?: return false
        val data = mutableMapOf<String, String>()
        obj.keys().forEach { key ->
            when (val value = obj.opt(key)) {
                is JSONObject -> data[key] = value.toString()
                is JSONArray -> data[key] = value.toString()
            }
        }
        if (data.isEmpty()) return false
        val editor = prefs.edit().clear()
        data.forEach { (key, value) -> editor.putString(key, value) }
        val ok = editor.commit()
        if (ok) CalorieWidgetProvider.refresh(appContext)
        return ok
    }

    companion object {
        private const val PREFS_NAME = "calorie_prefs"
        private const val KEY_PROFILE = "profile_json"
        private const val KEY_ENTRIES = "entries_json"
        private const val KEY_CUSTOM_FOODS = "custom_foods_json"
        private const val KEY_WATER = "water_json"
        private const val KEY_WEIGHTS = "weights_json"
        private const val KEY_EXERCISES = "exercises_json"
        private const val KEY_CUSTOM_EXERCISES = "custom_exercises_json"
        private const val KEY_FAVORITES = "favorites_json"
        private const val KEY_COMBOS = "combos_json"
        private const val KEY_REMINDERS = "reminders_json"
        private const val KEY_FASTING = "fasting_json"
        private const val KEY_BODY_RECORDS = "body_records_json"
        private const val KEY_ONBOARDING_DISMISSED = "profile_onboarding_dismissed"
        private const val BACKUP_APP = "calorie_diary"
        private const val BACKUP_VERSION = 1
    }
}

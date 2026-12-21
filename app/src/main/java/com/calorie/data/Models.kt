package com.calorie.data

/** 餐次 */
enum class MealType(val label: String, val emoji: String) {
    BREAKFAST("早餐", "🌅"),
    LUNCH("午餐", "☀️"),
    DINNER("晚餐", "🌙"),
    SNACK("加餐", "🍎")
}

enum class Gender(val label: String) {
    MALE("男"),
    FEMALE("女")
}

/** 活动水平系数（用于计算 TDEE） */
enum class ActivityLevel(val label: String, val factor: Float, val desc: String) {
    SEDENTARY("久坐少动", 1.2f, "办公室工作，几乎不运动"),
    LIGHT("轻度活动", 1.375f, "每周运动 1–3 次"),
    MODERATE("中度活动", 1.55f, "每周运动 3–5 次"),
    ACTIVE("高度活动", 1.725f, "每周运动 6–7 次或体力劳动")
}

/** 热量目标方向 */
enum class Goal(val label: String, val deltaKcal: Int, val desc: String) {
    LOSE("减脂", -400, "每日热量缺口约 400 千卡"),
    KEEP("保持", 0, "维持当前体重"),
    GAIN("增肌", 300, "每日热量盈余约 300 千卡")
}

/** 营养素供能比预设（蛋白质 / 碳水 / 脂肪百分比之和为 100） */
enum class MacroPreset(val label: String, val proteinPct: Int, val carbsPct: Int, val fatPct: Int) {
    BALANCED("均衡", 25, 50, 25),
    HIGH_PROTEIN("高蛋白", 35, 40, 25),
    LOW_CARB("低碳水", 30, 30, 40),
    CUSTOM("自定义", 25, 50, 25)
}

/** 用户身体数据与目标设置 */
data class UserProfile(
    val gender: Gender = Gender.MALE,
    val age: Int = 28,
    val heightCm: Int = 172,
    val weightKg: Float = 65f,
    /** 目标体重，为空表示未设置 */
    val targetWeightKg: Float? = null,
    val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
    val goal: Goal = Goal.KEEP,
    /** 自定义每日热量目标，为空时使用系统推荐值 */
    val customTargetKcal: Int? = null,
    /** 营养素供能比预设 */
    val macroPreset: MacroPreset = MacroPreset.BALANCED,
    /** 自定义供能比（仅 macroPreset 为 CUSTOM 时生效） */
    val customProteinPct: Int = 25,
    val customCarbsPct: Int = 50,
    val customFatPct: Int = 25
) {
    val proteinPct: Int
        get() = if (macroPreset == MacroPreset.CUSTOM) customProteinPct else macroPreset.proteinPct
    val carbsPct: Int
        get() = if (macroPreset == MacroPreset.CUSTOM) customCarbsPct else macroPreset.carbsPct
    val fatPct: Int
        get() = if (macroPreset == MacroPreset.CUSTOM) customFatPct else macroPreset.fatPct
}

/** 食物库条目（热量与营养素均为每 100 克含量） */
data class FoodItem(
    val id: String,
    val name: String,
    val category: String,
    val emoji: String,
    val kcalPer100g: Int,
    val proteinPer100g: Float,
    val carbsPer100g: Float,
    val fatPer100g: Float,
    val isCustom: Boolean = false
)

/** 一条饮食记录 */
data class FoodEntry(
    val id: String,
    /** 记录日期，格式 yyyy-MM-dd */
    val date: String,
    val meal: MealType,
    val foodName: String,
    val emoji: String,
    val grams: Float,
    val kcal: Int,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val timestamp: Long
)

/** 一条体重记录（同一天只保留一条） */
data class WeightRecord(
    /** 日期，格式 yyyy-MM-dd */
    val date: String,
    val weightKg: Float
)

/** 组合食物中的一项，保存每 100 克营养快照与本次份量 */
data class ComboItem(
    val foodName: String,
    val emoji: String,
    val grams: Float,
    val kcalPer100g: Int,
    val proteinPer100g: Float,
    val carbsPer100g: Float,
    val fatPer100g: Float
)

/** 组合食物：把常吃的一整套食物保存下来，一键记入某餐次 */
data class FoodCombo(
    val id: String,
    val name: String,
    val emoji: String,
    val items: List<ComboItem>
)

/** 用餐与喝水提醒设置，时间格式为 HH:mm */
data class ReminderSettings(
    val mealEnabled: Boolean = false,
    val breakfastTime: String = "08:00",
    val lunchTime: String = "12:00",
    val dinnerTime: String = "18:30",
    val waterEnabled: Boolean = false,
    val waterStartTime: String = "09:00",
    /** 喝水提醒间隔（小时），1–3 */
    val waterIntervalHours: Int = 2
)

/** 运动项目，消耗按 MET（代谢当量）× 体重 × 时长估算 */
data class ExerciseItem(
    val id: String,
    val name: String,
    val emoji: String,
    /** 代谢当量 MET，1 MET 约为静息状态耗能 */
    val met: Float,
    /** 是否为用户自定义运动项目 */
    val isCustom: Boolean = false,
    /** 所属分类：有氧 / 球类 / 力量 / 身心 / 日常 / 其他 / 自定义 */
    val category: String = "有氧"
)

/** 一条运动记录 */
data class ExerciseEntry(
    val id: String,
    /** 记录日期，格式 yyyy-MM-dd */
    val date: String,
    val name: String,
    val emoji: String,
    val minutes: Int,
    val kcal: Int,
    val timestamp: Long
)

/** 身体围度与体脂记录（同一天只保留一条，各项指标可为空表示未填写） */
data class BodyRecord(
    /** 日期，格式 yyyy-MM-dd */
    val date: String,
    /** 体脂率（%） */
    val bodyFatPct: Float? = null,
    /** 腰围（cm） */
    val waistCm: Float? = null,
    /** 臀围（cm） */
    val hipCm: Float? = null,
    /** 胸围（cm） */
    val chestCm: Float? = null
)

/** 一次已结束的轻断食记录 */
data class FastingRecord(
    /** 方案断食时长（小时） */
    val planHours: Int,
    val startAt: Long,
    val endAt: Long
)

/** 轻断食状态：当前方案、进行中的断食起始时间与历史记录 */
data class FastingState(
    /** 计划断食小时数，如 16 表示 16:8 */
    val planHours: Int = 16,
    /** 进行中时开始断食的时间戳，为空表示未在进行 */
    val activeStartAt: Long? = null,
    /** 历史记录，按开始时间倒序，最多保留 30 条 */
    val history: List<FastingRecord> = emptyList()
)

/** 可选的轻断食方案（断食小时数），如 16 表示 16:8 */
val FASTING_PLAN_HOURS = listOf(14, 16, 18, 20)

/** 将断食小时数归一到最接近的可选方案，避免历史 / 备份中的异常值导致界面无选中项 */
fun normalizeFastingPlanHours(hours: Int): Int =
    FASTING_PLAN_HOURS.minByOrNull { kotlin.math.abs(it - hours) } ?: 16

/** 本地最多保留的记录条数（超出后移除最早的记录并在界面提示） */
const val MAX_ENTRIES = 5000

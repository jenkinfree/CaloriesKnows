package com.calorie.util

import com.calorie.data.Gender
import com.calorie.data.MealType
import com.calorie.data.UserProfile
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

/** 每日三大营养素目标（克） */
data class MacroTargets(
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int
)

/**
 * 热量计算工具：采用 Mifflin-St Jeor 公式估算基础代谢（BMR）与每日总消耗（TDEE）。
 */
object CalorieCalculator {

    /** 基础代谢率（千卡/天） */
    fun bmr(profile: UserProfile): Int {
        val base = 10f * profile.weightKg + 6.25f * profile.heightCm - 5f * profile.age
        val value = if (profile.gender == Gender.MALE) base + 5f else base - 161f
        return value.roundToInt().coerceAtLeast(800)
    }

    /** 每日总消耗（千卡/天） */
    fun tdee(profile: UserProfile): Int = (bmr(profile) * profile.activityLevel.factor).roundToInt()

    /** 系统推荐的每日摄入目标（千卡/天），最低不低于 1200 */
    fun recommendedTarget(profile: UserProfile): Int =
        (tdee(profile) + profile.goal.deltaKcal).coerceAtLeast(1200)

    /** 实际生效的每日摄入目标：优先使用自定义目标 */
    fun dailyTarget(profile: UserProfile): Int =
        profile.customTargetKcal ?: recommendedTarget(profile)

    /** 营养素目标（克）：按用户设置的供能比换算（蛋白/碳水 4 千卡/g，脂肪 9 千卡/g） */
    fun macroTargets(targetKcal: Int, profile: UserProfile): MacroTargets = MacroTargets(
        proteinG = (targetKcal * profile.proteinPct / 400f).roundToInt(),
        carbsG = (targetKcal * profile.carbsPct / 400f).roundToInt(),
        fatG = (targetKcal * profile.fatPct / 900f).roundToInt()
    )

    /** 每日饮水目标（毫升）：按体重约 30ml/kg 估算，取整到 100ml，范围 1500–4000 */
    fun waterTarget(profile: UserProfile): Int {
        val rounded = (profile.weightKg * 30f / 100f).roundToInt() * 100
        return rounded.coerceIn(1500, 4000)
    }

    fun bmi(profile: UserProfile): Float {
        val heightM = profile.heightCm / 100f
        return if (heightM <= 0f) 0f else profile.weightKg / (heightM * heightM)
    }

    fun bmiLabel(bmi: Float): String = when {
        bmi < 18.5f -> "偏瘦"
        bmi < 24f -> "正常"
        bmi < 28f -> "超重"
        else -> "肥胖"
    }

    // ---------------- 运动消耗 ----------------

    /** 运动每分钟消耗（千卡）：MET × 3.5 × 体重(kg) / 200 */
    fun exerciseKcalPerMinute(met: Float, weightKg: Float): Float =
        met * 3.5f * weightKg.coerceAtLeast(1f) / 200f

    /** 指定运动强度（MET）、时长与体重的消耗（千卡） */
    fun exerciseKcal(met: Float, minutes: Int, weightKg: Float): Int =
        (exerciseKcalPerMinute(met, weightKg) * minutes.coerceAtLeast(0)).roundToInt().coerceAtLeast(0)

    // ---------------- 目标体重 ----------------

    /**
     * 按当前每日目标与 TDEE 的热量差估算达成目标体重的日期（约 7700 千卡 / kg）。
     * 未设置目标体重、热量差方向与目标相反或差值过小时返回 null。
     */
    fun targetWeightEta(profile: UserProfile, today: LocalDate = LocalDate.now()): LocalDate? {
        val goalWeight = profile.targetWeightKg ?: return null
        val diff = goalWeight - profile.weightKg
        if (abs(diff) < 0.05f) return today
        val tdee = tdee(profile)
        val target = dailyTarget(profile)
        val gap = if (diff < 0f) tdee - target else target - tdee
        if (gap < 50) return null
        val days = (abs(diff) * 7700f / gap).roundToInt().coerceAtLeast(1)
        if (days > 3650) return null
        return today.plusDays(days.toLong())
    }

    // ---------------- 日期相关 ----------------

    private val isoDate = DateTimeFormatter.ISO_LOCAL_DATE
    private val monthDay = DateTimeFormatter.ofPattern("M月d日")
    private val monthDayNumeric = DateTimeFormatter.ofPattern("M/d")

    fun todayDate(): String = LocalDate.now().format(isoDate)

    /** 根据当前时间推测默认餐次 */
    fun defaultMealForNow(): MealType {
        val hour = LocalTime.now().hour
        return when {
            hour < 10 -> MealType.BREAKFAST
            hour < 15 -> MealType.LUNCH
            hour < 21 -> MealType.DINNER
            else -> MealType.SNACK
        }
    }

    private fun parseDate(date: String): LocalDate = runCatching { LocalDate.parse(date, isoDate) }
        .getOrDefault(LocalDate.now())

    private fun weekdayLabel(date: LocalDate): String {
        val names = listOf("一", "二", "三", "四", "五", "六", "日")
        return "周" + names[date.dayOfWeek.value - 1]
    }

    /** 例如：12月17日 · 周四 */
    fun todayTitle(): String = dateTitle(todayDate())

    /** 指定日期的标题，例如：12月17日 · 周四 */
    fun dateTitle(date: String): String {
        val parsed = parseDate(date)
        return "${parsed.format(monthDay)} · ${weekdayLabel(parsed)}"
    }

    /** 日期加减天数，返回 yyyy-MM-dd */
    fun shiftDate(date: String, days: Long): String =
        parseDate(date).plusDays(days).format(isoDate)

    /** 是否为今天 */
    fun isToday(date: String): Boolean = date == todayDate()

    /** 今天 / 昨天 / 12月15日 */
    fun friendlyDate(date: String): String {
        val parsed = parseDate(date)
        val today = LocalDate.now()
        return when (parsed) {
            today -> "今天"
            today.minusDays(1) -> "昨天"
            else -> parsed.format(monthDay)
        }
    }

    /** 图表横轴使用：M/d */
    fun shortDate(date: String): String = parseDate(date).format(monthDayNumeric)
}

package com.calorie.util

import com.calorie.data.ExerciseEntry
import com.calorie.data.FoodEntry
import com.calorie.data.Goal
import com.calorie.data.UserProfile
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

/** 营养评分中的单个分项 */
data class ReportScoreItem(
    val label: String,
    val score: Int,
    val maxScore: Int,
    val detail: String
)

/** 周报 / 月报营养评分结果 */
data class NutritionReport(
    val days: Int,
    val totalScore: Int,
    val grade: String,
    val summary: String,
    val items: List<ReportScoreItem>,
    val suggestions: List<String>,
    val recordedDays: Int,
    val avgNetKcal: Int,
    val distinctFoods: Int
)

/**
 * 本地营养评分（满分 100）：记录规律 25 + 热量控制 25 + 蛋白质 20 + 宏量结构 15 + 食物多样性 15，
 * 并根据偏差给出可执行的改善建议。
 */
object NutritionReportBuilder {

    fun build(
        days: Int,
        entries: List<FoodEntry>,
        exercises: List<ExerciseEntry>,
        profile: UserProfile,
        today: LocalDate = LocalDate.now()
    ): NutritionReport {
        val dates = (days - 1 downTo 0).map { today.minusDays(it.toLong()).toString() }.toSet()
        val periodEntries = entries.filter { it.date in dates }
        val periodExercises = exercises.filter { it.date in dates }
        val recordedDays = periodEntries.map { it.date }.distinct().size
        if (recordedDays == 0) {
            return NutritionReport(
                days = days,
                totalScore = 0,
                grade = "暂无数据",
                summary = "本周期还没有饮食记录，记录饮食后会自动生成评分与建议",
                items = emptyList(),
                suggestions = emptyList(),
                recordedDays = 0,
                avgNetKcal = 0,
                distinctFoods = 0
            )
        }

        val target = CalorieCalculator.dailyTarget(profile)
        val macroTargets = CalorieCalculator.macroTargets(target, profile)

        val intakeByDate = periodEntries.groupBy { it.date }
            .mapValues { group -> group.value.sumOf { it.kcal } }
        val exerciseByDate = periodExercises.groupBy { it.date }
            .mapValues { group -> group.value.sumOf { it.kcal } }
        val netByDate = intakeByDate.mapValues { (date, intake) ->
            (intake - (exerciseByDate[date] ?: 0)).coerceAtLeast(0)
        }
        val avgNet = (netByDate.values.sum() / recordedDays.toFloat()).roundToInt()

        // 1. 记录规律（25 分）
        val regularityScore = (recordedDays * 25f / days).roundToInt().coerceIn(0, 25)

        // 2. 热量控制（25 分）：按已记录日期的净摄入与目标偏差给分
        val dayScores = netByDate.values.map { net ->
            val dev = abs(net - target) / target.toFloat()
            when {
                dev <= 0.10f -> 1f
                dev <= 0.20f -> 0.75f
                dev <= 0.30f -> 0.45f
                else -> 0.15f
            }
        }
        val calorieScore = (dayScores.sum() / recordedDays * 25f).roundToInt().coerceIn(0, 25)

        // 3. 蛋白质（20 分）
        val totalProtein = periodEntries.sumOf { it.protein.toDouble() }.toFloat()
        val totalCarbs = periodEntries.sumOf { it.carbs.toDouble() }.toFloat()
        val totalFat = periodEntries.sumOf { it.fat.toDouble() }.toFloat()
        val avgProtein = totalProtein / recordedDays
        val proteinRatio = if (macroTargets.proteinG <= 0) 1f else avgProtein / macroTargets.proteinG
        val proteinScore = (proteinRatio.coerceIn(0f, 1f) * 20f).roundToInt().coerceIn(0, 20)

        // 4. 宏量结构（15 分）：实际供能比与目标供能比的偏差
        val macroKcal = totalProtein * 4 + totalCarbs * 4 + totalFat * 9
        val pPct = if (macroKcal > 0f) totalProtein * 4 / macroKcal * 100f else 0f
        val cPct = if (macroKcal > 0f) totalCarbs * 4 / macroKcal * 100f else 0f
        val fPct = if (macroKcal > 0f) totalFat * 9 / macroKcal * 100f else 0f
        val pctDeviation = abs(pPct - profile.proteinPct) +
            abs(cPct - profile.carbsPct) + abs(fPct - profile.fatPct)
        val macroScore = ((1f - (pctDeviation / 2f) / 60f).coerceIn(0f, 1f) * 15f).roundToInt()

        // 5. 食物多样性（15 分）
        val distinctFoods = periodEntries.map { it.foodName }.distinct().size
        val distinctTarget = (days * 2).coerceAtLeast(10)
        val varietyScore = (distinctFoods.toFloat() / distinctTarget)
            .coerceIn(0f, 1f)
            .times(15f)
            .roundToInt()

        val total = regularityScore + calorieScore + proteinScore + macroScore + varietyScore
        val grade = when {
            total >= 90 -> "优秀"
            total >= 75 -> "良好"
            total >= 60 -> "及格"
            else -> "待提升"
        }
        val summary = when (grade) {
            "优秀" -> "饮食规律、结构均衡，继续保持当前节奏"
            "良好" -> "整体表现不错，微调个别指标会更理想"
            "及格" -> "基本达标，仍有几处值得优化"
            else -> "饮食管理还有较大提升空间，先从记录与热量控制开始"
        }

        val items = listOf(
            ReportScoreItem(
                label = "记录规律",
                score = regularityScore,
                maxScore = 25,
                detail = "记录 $recordedDays / $days 天"
            ),
            ReportScoreItem(
                label = "热量控制",
                score = calorieScore,
                maxScore = 25,
                detail = "已记录日均净摄入 $avgNet 千卡 / 目标 $target 千卡"
            ),
            ReportScoreItem(
                label = "蛋白质",
                score = proteinScore,
                maxScore = 20,
                detail = "日均 ${avgProtein.roundToInt()}g / 目标 ${macroTargets.proteinG}g"
            ),
            ReportScoreItem(
                label = "宏量结构",
                score = macroScore,
                maxScore = 15,
                detail = "蛋白质 ${pPct.roundToInt()}% · 碳水 ${cPct.roundToInt()}% · 脂肪 ${fPct.roundToInt()}%"
            ),
            ReportScoreItem(
                label = "食物多样性",
                score = varietyScore,
                maxScore = 15,
                detail = "共 $distinctFoods 种食物 / 推荐 $distinctTarget 种"
            )
        )

        val suggestions = mutableListOf<String>()
        if (recordedDays < days * 0.6f) {
            suggestions += "本周期记录了 $recordedDays 天，坚持每天记录更容易发现饮食问题"
        }
        if (avgNet > target * 1.10f) {
            suggestions += "日均净摄入高于目标 ${avgNet - target} 千卡，注意控制高油、高糖食物"
        } else if (avgNet < target * 0.85f) {
            if (profile.goal == Goal.GAIN) {
                suggestions += "摄入低于目标 ${target - avgNet} 千卡，增肌期可适当增加优质碳水与蛋白质"
            } else {
                suggestions += "摄入低于目标 ${target - avgNet} 千卡，长期过低易流失肌肉，建议规律三餐"
            }
        }
        if (proteinRatio < 0.85f) {
            suggestions += "蛋白质日均 ${avgProtein.roundToInt()}g 偏低，可增加鸡胸肉、鱼虾、鸡蛋、豆制品或奶类"
        }
        if (fPct > profile.fatPct + 8) {
            suggestions += "脂肪供能比偏高，减少油炸、肥肉和重油烹调"
        }
        if (cPct > profile.carbsPct + 8) {
            suggestions += "碳水供能比偏高，可用粗粮杂豆替代部分精制主食"
        }
        if (distinctFoods < distinctTarget) {
            suggestions += "食物种类偏少，多吃不同颜色的蔬果与多样化蛋白质来源"
        }
        if (periodExercises.isEmpty()) {
            suggestions += "本周期没有运动记录，每周 3 次中等强度运动更利于达成目标"
        }
        if (suggestions.isEmpty()) {
            suggestions += "本期饮食结构与目标匹配度很高，继续保持"
        }

        return NutritionReport(
            days = days,
            totalScore = total,
            grade = grade,
            summary = summary,
            items = items,
            suggestions = suggestions.take(4),
            recordedDays = recordedDays,
            avgNetKcal = avgNet,
            distinctFoods = distinctFoods
        )
    }
}
